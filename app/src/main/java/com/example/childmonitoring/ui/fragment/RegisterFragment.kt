package com.example.childmonitoring.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.Navigation
import com.example.childmonitoring.databinding.FragmentRegisterBinding
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore

//PARENT
class RegisterFragment : Fragment() {
    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    val db = Firebase.firestore

    private val userEmail: String
        get() = binding.eMailText.text.toString()

    private val userPassword: String
        get() = binding.passwordText.text.toString()

    private val userName: String
        get() = binding.nameEditText.text.toString()

    private val userSurname: String
        get() = binding.surnameEditText.text.toString()

    private val userGender: String
        get() = binding.genderSpinner.selectedItem.toString()

    private val userRole: String
        get() = binding.roleSpinner.selectedItem.toString()

    private val userBirthday: String
        get() = binding.birthdayDateEditText.text.toString()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = Firebase.auth
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        val view = binding.root
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val curUser = auth.currentUser
        if (curUser != null) {
            navigationSignIn(view)
            return
        }

        binding.registerButton.setOnClickListener { register() }
    }

     fun register(){
        if(userPassword.isEmpty() || userEmail.isEmpty() || userPassword.length<8 || userName.isEmpty() || userSurname.isEmpty() || userGender == "Select gender" || userRole == "Select role" || userBirthday.isEmpty()){
            Toast.makeText(context, "Fill in all fields", Toast.LENGTH_LONG).show()
            return
        }

        auth.createUserWithEmailAndPassword(userEmail, userPassword)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: return@addOnCompleteListener
                    val currentUser = userName

                    val userData = mapOf(
                        "name" to userName,
                        "surname" to userSurname,
                        "gender" to userGender,
                        "birthday" to userBirthday,
                        "email" to userEmail,
                        "role" to userRole.lowercase()
                    )

                    db.collection("users").document(uid)
                        .set(userData, SetOptions.merge())
                        .addOnSuccessListener {
                            Toast.makeText(context, "Welcome $currentUser", Toast.LENGTH_LONG).show()
                            navigationSignIn(requireView())
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Firestore error: ${e.message}", Toast.LENGTH_LONG).show()
                            auth.currentUser?.delete()
                        }
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(context, exception.localizedMessage, Toast.LENGTH_LONG).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


    private fun navigationSignIn(view: View) {
        val action = RegisterFragmentDirections.actionRegisterFragmentToFirstScreenFragment()
        Navigation.findNavController(view).navigate(action)
    }




}