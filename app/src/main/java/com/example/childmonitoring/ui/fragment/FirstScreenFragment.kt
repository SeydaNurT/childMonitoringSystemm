package com.example.childmonitoring.ui.fragment

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.Navigation
import com.example.childmonitoring.R
import com.example.childmonitoring.databinding.FragmentFirstScreenBinding
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore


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
            navigationByRole(curUser.uid, view)
            return
        }

        binding.registerButton.setOnClickListener { navigationRegister(view) }

        binding.signInButton.setOnClickListener { signIn() }

        binding.tvForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }
    }

    private fun showForgotPasswordDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_forgot_password, null)
        val etResetEmail = dialogView.findViewById<EditText>(R.id.etResetEmail)
        etResetEmail.setText(userEmail)

        AlertDialog.Builder(requireContext())
            .setTitle("Reset Email")
            .setView(dialogView)
            .setPositiveButton("Send") { _, _ ->
                val email = etResetEmail.text.toString().trim()
                if (email.isEmpty()) {
                    Toast.makeText(context, "Please Enter Your Email Address", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                sendPasswordReset(email)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                Toast.makeText(
                    context,
                    "Please check your e-mail.",
                    Toast.LENGTH_LONG
                ).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, e.localizedMessage ?: "E-mail doesn't send", Toast.LENGTH_LONG).show()
            }
    }

    fun signIn(){
        if(userPassword.isEmpty() || userEmail.isEmpty() || userPassword.length<8){
            if (userPassword.length<8){
                Toast.makeText(context, "Password must be 8 characters or much",Toast.LENGTH_LONG).show()
            }

            Toast.makeText(context, "Fill in all fields",Toast.LENGTH_LONG).show()
            return
        }

        auth.signInWithEmailAndPassword(userEmail,userPassword)
            .addOnCompleteListener { task ->
                if(task.isSuccessful){
                    val uid = auth.currentUser?.uid ?: return@addOnCompleteListener

                    Toast.makeText(context, "Welcome!", Toast.LENGTH_LONG).show()
                    navigationByRole(uid, requireView())
                }
            }.addOnFailureListener { exception ->
                Toast.makeText(context,exception.localizedMessage,Toast.LENGTH_LONG).show()
            }
    }



    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


    private fun navigationByRole(uid: String, view: View) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                when (doc.getString("role")) {
                    "parent" -> handleParentNavigation(uid, view)
                    "child" -> handleChildNavigation(doc, view)
                    else -> {
                        Toast.makeText(context, "Role information not found; please sign in again!", Toast.LENGTH_LONG).show()
                        auth.signOut()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(context, "User information could not be retrieved.: ${it.message}", Toast.LENGTH_LONG).show()
            }
    }

    fun navigationRegister(view : View){
        val action = FirstScreenFragmentDirections.actionFirstScreenFragmentToRegisterFragment()
        Navigation.findNavController(view).navigate(action)
    }

    private fun handleChildNavigation(doc: com.google.firebase.firestore.DocumentSnapshot, view: View) {
        val parentUid = doc.getString("parentUid")
        if (!parentUid.isNullOrEmpty()) {
            // dashboard
            val action =
                FirstScreenFragmentDirections.actionFirstScreenFragmentToFirstChildDashboardFragment()
            Navigation.findNavController(view).navigate(action)
        } else {
            //  QR
            val action =
                FirstScreenFragmentDirections.actionFirstScreenFragmentToChildScanQrScreen()
            Navigation.findNavController(view).navigate(action)
        }
    }
    private fun handleParentNavigation(parentUid: String, view: View) {
        db.collection("users")
            .whereEqualTo("parentUid", parentUid)
            .whereEqualTo("role", "child")
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    // dashboard
                    val childUid = snapshot.documents.first().id
                    val action = FirstScreenFragmentDirections
                        .actionFirstScreenFragmentToParentDashboardFragment(childUid = childUid)
                    Navigation.findNavController(view).navigate(action)
                } else {
                    // QR
                    val action =
                        FirstScreenFragmentDirections.actionFirstScreenFragmentToParentQrScreenFragment()
                    Navigation.findNavController(view).navigate(action)
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    context,
                    "Connection check failed: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}