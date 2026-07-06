package com.example.childmonitoring.ui.fragment

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.navigation.Navigation
import com.example.childmonitoring.R
import androidx.navigation.fragment.findNavController
import com.example.childmonitoring.databinding.FragmentParentQrScreenBinding
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter


class ParentQrScreenFragment : Fragment() {

    private var _binding: FragmentParentQrScreenBinding? = null
    private val binding get() = _binding!!

    private val auth = Firebase.auth
    private val db = Firebase.firestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentParentQrScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)

        val parentUid = auth.currentUser?.uid ?: return

        // 1. Firestore’a familyId
        val familyId = generateFamilyId()

        db.collection("users").document(parentUid)
            .set(
                mapOf(
                    "role" to "parent",
                    "familyId" to familyId,
                    "email" to auth.currentUser?.email,
                ),
                SetOptions.merge()
            )

        // 2. QR kod contex
        val qrContent = "$parentUid|$familyId"

        // 3. QR generate and show
        val qrBitmap = generateQrCode(qrContent)
        binding.imageView.setImageBitmap(qrBitmap)
        binding.imageView.visibility = View.VISIBLE
        binding.uuidForChild.visibility = View.GONE

        listenForChildConnection(parentUid)

        // Menu
        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.main_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {

                    R.id.menu_exit -> {
                        val builder = AlertDialog.Builder(requireContext())
                        builder.setTitle("EXIT")
                        builder.setMessage("Are you sure you want to quit?")
                        builder.setPositiveButton("Yes") { dialog, _ ->
                            auth.signOut()
                            val action = ParentQrScreenFragmentDirections.actionParentQrScreenFragmentToFirstScreenFragment()
                            Navigation.findNavController(view).navigate(action)
                            dialog.dismiss()
                        }
                        builder.setNegativeButton("No") { dialog, _ -> dialog.dismiss() }
                        builder.show()
                        true
                    }

                      R.id.menu_show_map -> {
                        val action = ParentQrScreenFragmentDirections.actionParentQrScreenFragmentToParentDashboardFragment(childUid = parentUid)
                        Navigation.findNavController(view).navigate(action)
                        true
                    }

                    else -> false
                }
            }

        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }
    private fun listenForChildConnection(parentUid: String){
        db.collection("users")
            .whereEqualTo("parentUid" , parentUid)
            .whereEqualTo("role", "child")
            .addSnapshotListener { snapshot, error ->
                if(error != null) return@addSnapshotListener

                if(snapshot !=null && !snapshot.isEmpty) {
                    val childDocument = snapshot.documents.first()
                    val childUid = childDocument.id

                     val action =
                        ParentQrScreenFragmentDirections.actionParentQrScreenFragmentToParentDashboardFragment(childUid = parentUid)
                    findNavController().navigate(action)
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // UUID text gösterimi (isteğe bağlı)
    fun getUuid() {
        val parentUuid = auth.currentUser?.uid ?: "Problem"
        binding.uuidForChild.text = parentUuid
    }

    // QR Kodu oluşturma
    fun generateQrCode(text: String): Bitmap {
        val writer = QRCodeWriter()
        val bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, 512, 512)

        val width = bitMatrix.width
        val height = bitMatrix.height

        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)

        for (x in 0 until width) {
            for (y in 0 until height) {
                bmp.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLUE else Color.WHITE)
            }
        }
        return bmp
    }

    fun generateFamilyId(): String {
        return "FAM_${System.currentTimeMillis()}"
    }
}
