package com.example.childmonitoring.ui.base

import android.app.AlertDialog
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.childmonitoring.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import androidx.lifecycle.Lifecycle

abstract class BaseFragment : Fragment() {

    public lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = Firebase.auth
    }

    public fun setupExitMenu() {
        requireActivity().addMenuProvider(object : MenuProvider {

            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.main_menu, menu)

                // Exit
                menu.findItem(R.id.menu_show_map)?.isVisible = false
            }

            override fun onMenuItemSelected(item: MenuItem): Boolean {

                return when (item.itemId) {

                    R.id.menu_exit -> {

                        AlertDialog.Builder(requireContext())
                            .setTitle("Exit")
                            .setMessage("Are you sure you want to quit?")
                            .setPositiveButton("Yes") { dialog, _ ->

                                auth.signOut()

                                findNavController().navigate(
                                    R.id.FirstScreenFragment
                                )

                                dialog.dismiss()
                            }
                            .setNegativeButton("No", null)
                            .show()

                        true
                    }

                    else -> false
                }
            }

        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }
}