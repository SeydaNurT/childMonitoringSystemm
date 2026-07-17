package com.example.childmonitoring.ui.fragment.parent

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.navArgs
import com.example.childmonitoring.databinding.FragmentSetTimeLimitBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class SetTimeLimitFragment : Fragment() {

    private var _binding: FragmentSetTimeLimitBinding? = null
    private val binding get() = _binding!!

    private val args: SetTimeLimitFragmentArgs by navArgs()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSetTimeLimitBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvAppNameLabel.text = args.appName

        binding.btnSaveLimit.setOnClickListener {
            val minutes = binding.etLimitMinutes.text.toString().toLongOrNull()
            if (minutes == null || minutes <= 0) {
                Toast.makeText(context, "Enter a valid number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val limitData = mapOf(
                "packageName" to args.packageName,
                "appName" to args.appName,
                "dailyLimitMinutes" to minutes,
                "isEnabled" to true
            )

            db.collection("users").document(args.childUid)
                .collection("screenTimeLimits").document(args.packageName)
                .set(limitData, SetOptions.merge())
                .addOnSuccessListener {
                    Toast.makeText(context, "Limit saved!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

