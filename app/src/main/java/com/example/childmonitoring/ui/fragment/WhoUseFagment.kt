package com.example.childmonitoring.ui.fragment

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.navigation.Navigation
import com.example.childmonitoring.R
import com.example.childmonitoring.databinding.FragmentWhoUseFagmentBinding
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

class WhoUseFagment : Fragment() {
    private var _binding: FragmentWhoUseFagmentBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth : FirebaseAuth
    val db= Firebase.firestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = Firebase.auth

    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentWhoUseFagmentBinding.inflate(inflater, container, false)
        val view = binding.root
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val toolbar = view.findViewById<Toolbar>(R.id.mainScreenToolBar)
        toolbar.title = "Child Monitoring System"

        (activity as AppCompatActivity).setSupportActionBar(toolbar)

        binding.childButton.setOnClickListener { child()  }

        binding.parentButton.setOnClickListener { parent() }

    }

    fun parent(){
        userDb("parent")
        val action = WhoUseFagmentDirections.actionwhoUseFagmentToFirstScreenFragment()
        Navigation.findNavController(requireView()).navigate(action)

    }

    fun child(){
        userDb("child")
        val action = WhoUseFagmentDirections.actionwhoUseFagmentToFirstScreenFragment()
        Navigation.findNavController(requireView()).navigate(action)
    }

    fun userDb(role : String){
        val user = auth.currentUser

        if (user != null) {
            val userUid = user.uid
            val userEmail = user.email ?: "unknown"
            val userMap = hashMapOf<String, Any>()
            userMap.put("userUid", userUid)
            userMap.put("userEmail", userEmail)
            userMap.put("role", role)

            db.collection("users").document(userUid)
                .set(userMap, SetOptions.merge())
                .addOnCompleteListener { task ->
                    if(task.isSuccessful) {

                    }
                }.addOnFailureListener { exception ->
                    Toast.makeText(requireContext(),exception.localizedMessage , Toast.LENGTH_LONG).show()
                }
        }

    }

    /* fun saveUserRole(role : String){
         val user = auth.currentUser
         if(user != null){
             val userMap = hashMapOf<String, Any>()
             userMap.put("userUid" , user.uid)
             userMap.put("email", user.email ?: "unknown")
             userMap.put("role" , role)

             db.collection("User").add(userMap)
         }
     }*/

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


}