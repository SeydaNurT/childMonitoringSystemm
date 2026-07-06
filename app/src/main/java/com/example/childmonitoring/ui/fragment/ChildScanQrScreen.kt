package com.example.childmonitoring.ui.fragment

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.Navigation
import androidx.navigation.fragment.findNavController
import com.example.childmonitoring.databinding.FragmentChildScanQrScreenBinding
import com.example.childmonitoring.ui.fragment.ChildScanQrScreenDirections.Companion.actionChildScanQrScreenToChildDashboardFragment
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.zxing.integration.android.IntentIntegrator

class ChildScanQrScreen : Fragment() {

    private var _binding: FragmentChildScanQrScreenBinding? = null
    private val binding get() = _binding!!

    private val auth = Firebase.auth
    private val db = Firebase.firestore

    private lateinit var cameraPermissionLauncher: ActivityResultLauncher<String>
    private lateinit var qrScanLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        cameraPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                startZxingScanner()
            } else {
                Toast.makeText(requireContext(), "Need Camera Permission!", Toast.LENGTH_SHORT).show()
            }
        }

        qrScanLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val intentResult = IntentIntegrator.parseActivityResult(result.resultCode, result.data)
            if (intentResult != null) {
                if (intentResult.contents != null) {
                    handleScannedResult(intentResult.contents)
                } else {
                    Toast.makeText(requireContext(), "QR doesn't scan!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChildScanQrScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val childUid = auth.currentUser?.uid
        if (childUid != null) {
            listenForParentConnection(childUid)
        }

        binding.qrScanButton.setOnClickListener {
            when {
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                    startZxingScanner()
                }
                shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                    Toast.makeText(requireContext(), "Camera Permission Need!", Toast.LENGTH_SHORT).show()
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
                else -> {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        }
    }

    private fun startZxingScanner() {
        val integrator = IntentIntegrator.forSupportFragment(this)
        integrator.setPrompt("Scan QR")
        integrator.setBeepEnabled(true)
        integrator.setOrientationLocked(true)
        val scanIntent = integrator.createScanIntent()
        qrScanLauncher.launch(scanIntent)
    }

    /*private fun handleScannedResult(parentUid: String) {
        val childUid = auth.currentUser?.uid ?: ""

        if (childUid.isEmpty()) {
            Toast.makeText(requireContext(), "Child user not logged in!", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("connections").document(childUid)
            .set(mapOf("parentId" to parentUid))
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Parent ile bağlantı kuruldu!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Bağlantı kurulamadı: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }*/

    private fun handleScannedResult(scannedText: String) {

        val childUid = auth.currentUser?.uid ?: return
        val parts = scannedText.split("|")

        if (parts.size != 2) {
            Toast.makeText(requireContext(), "QR format error!", Toast.LENGTH_SHORT).show()
            return
        }

        val parentUid = parts[0]
        val familyId = parts[1]

        val data = mapOf(
            "role" to "child",
            "familyId" to familyId,
            "parentUid" to parentUid
        )

        db.collection("users").document(childUid)
            .set(data, SetOptions.merge())
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Succes Connections!", Toast.LENGTH_SHORT).show()
                val action = ChildScanQrScreenDirections.actionChildScanQrScreenToChildDashboardFragment(parentUid)
                Navigation.findNavController(requireView()).navigate(action)

            }.addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Connections Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun listenForParentConnection(childUid: String) {

        db.collection("users")
            .document(childUid)
            .addSnapshotListener { snapshot, error ->

                if (error != null) return@addSnapshotListener

                if (snapshot != null && snapshot.exists()) {

                    val parentUid = snapshot.getString("parentUid")

                    if (!parentUid.isNullOrEmpty()) {

                        val action =
                            ChildScanQrScreenDirections
                                .actionChildScanQrScreenToChildDashboardFragment(parentUid)

                        findNavController().navigate(action)
                    }
                }
            }
    }



    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
