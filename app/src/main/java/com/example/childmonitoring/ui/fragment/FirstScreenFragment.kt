package com.example.childmonitoring.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.Navigation
import com.example.childmonitoring.databinding.FragmentFirstScreenBinding
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore

//PARENT
class FirstScreenFragment : Fragment() {
    private var _binding: FragmentFirstScreenBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    val db = Firebase.firestore

    private val userEmail: String
        get() = binding.eMailText.text.toString()

    private val userPassword: String
        get() = binding.passwordText.text.toString()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = Firebase.auth
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentFirstScreenBinding.inflate(inflater, container, false)
        val view = binding.root
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val curUser = auth.currentUser
        if(curUser != null){
            navigation(view)
            return
        }

        binding.registerButton.setOnClickListener { register() }

        binding.signInButton.setOnClickListener { signIn() }


    }
    fun signIn(){
        if(userPassword.isEmpty() || userEmail.isEmpty() || userPassword.length>8){
            if (userPassword.length>8){
                Toast.makeText(context, "Password must be 8 characters or much",Toast.LENGTH_LONG).show()
            }

            Toast.makeText(context, "Fill in all fields",Toast.LENGTH_LONG).show()
            return
        }

        auth.signInWithEmailAndPassword(userEmail,userPassword)
            .addOnCompleteListener { task ->
                if(task.isSuccessful){
                    //sign in succes
                    val currentUser = auth.currentUser?.email?.substringBefore("@") ?: "User"

                    Toast.makeText(context,"Welcome $currentUser",Toast.LENGTH_LONG).show()
                    navigation(requireView())
                }
            }.addOnFailureListener { exception ->
                Toast.makeText(context,exception.localizedMessage,Toast.LENGTH_LONG).show()
            }
    }

    fun register(){
        if(userPassword.isEmpty() || userEmail.isEmpty()){
            Toast.makeText(context , "Fill in all fields" , Toast.LENGTH_LONG).show()
            return
        }
        auth.createUserWithEmailAndPassword(userEmail,userPassword)
            .addOnCompleteListener{ task ->
                if(task.isSuccessful){
                    val currentUser = auth.currentUser?.email?.substringBefore("@") ?: "User"
                    Toast.makeText(context,"Welcome $currentUser",Toast.LENGTH_LONG).show()
                    /* navigation(requireView())   */
                }
            }.addOnFailureListener { exception ->
                //authentication fail
                Toast.makeText(context,exception.localizedMessage,Toast.LENGTH_LONG).show()

            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


    fun navigation(view : View){
        val action = FirstScreenFragmentDirections.actionFirstScreenFragmentToWhoUseFagment()
        Navigation.findNavController(view).navigate(action)
    }




}