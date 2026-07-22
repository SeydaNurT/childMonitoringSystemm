package com.example.childmonitoring.ui.fragment.child

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.childmonitoring.R
import com.example.childmonitoring.data.repository.UserProfile
import com.example.childmonitoring.databinding.FragmentChildProfileBinding
import com.example.childmonitoring.ui.base.BaseFragment
import com.example.childmonitoring.ui.viewmodel.AvatarUpdateResult
import com.example.childmonitoring.ui.viewmodel.ProfileViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.example.childmonitoring.ui.fragment.profile.AvatarPickerBottomSheet
import com.example.childmonitoring.ui.fragment.profile.AvatarProvider

class ChildProfileFragment : BaseFragment() {

    private var _binding: FragmentChildProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChildProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val toolbar = view.findViewById<Toolbar>(R.id.toolbar2)
        toolbar.title = " "
        (requireActivity() as AppCompatActivity).setSupportActionBar(toolbar)

        setupExitMenu()

        val uid = auth.currentUser?.uid ?: return

        binding.btnChangeAvatar.setOnClickListener { openAvatarPicker(uid) }

        observeState()
        viewModel.loadProfile(uid)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.isLoading.collect { loading ->
                        binding.progressProfile.visibility = if (loading) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    viewModel.profile.collect { profile ->
                        profile?.let { bindProfile(it) }
                    }
                }
                launch {
                    viewModel.avatarUpdateResult.collect { result ->
                        when (result) {
                            is AvatarUpdateResult.Success -> {
                                Toast.makeText(context, "Avatar updated!", Toast.LENGTH_SHORT).show()
                                viewModel.resetAvatarUpdateResult()
                            }
                            is AvatarUpdateResult.Error -> {
                                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                                viewModel.resetAvatarUpdateResult()
                            }
                            is AvatarUpdateResult.Idle -> {}
                        }
                    }
                }
            }
        }
    }

    private fun bindProfile(profile: UserProfile) {
        binding.tvProfileName.text = "${profile.name} ${profile.surname}".trim()
        binding.tvProfileEmail.text = profile.email
        binding.tvProfileRole.text = "Child"
        binding.tvProfileUid.text = profile.uid

        if (profile.createdAt > 0) {
            val format = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            binding.tvProfileCreatedAt.text = "Member since ${format.format(Date(profile.createdAt))}"
            binding.tvProfileCreatedAt.visibility = View.VISIBLE
        } else {
            binding.tvProfileCreatedAt.visibility = View.GONE
        }

        loadAvatarImage(profile)
    }

    private fun loadAvatarImage(profile: UserProfile) {
        val avatarId = profile.avatarId
        val resId = if (!avatarId.isNullOrEmpty()) {
            AvatarProvider.resourceIdFor(avatarId)
        } else {
            R.drawable.avatar_girl_1
        }
        binding.imgProfileAvatar.setImageResource(resId)
    }

    private fun openAvatarPicker(uid: String) {
        val sheet = AvatarPickerBottomSheet.newInstance(isChild = true)
        sheet.onPresetSelected = { avatarId -> viewModel.selectPresetAvatar(uid, avatarId) }
        sheet.show(childFragmentManager, "avatar_picker")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}