package com.example.childmonitoring.ui.fragment.profile

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.example.childmonitoring.R
import com.example.childmonitoring.data.repository.UserProfile
import com.example.childmonitoring.databinding.FragmentParentProfileBinding
import com.example.childmonitoring.ui.base.BaseFragment
import com.example.childmonitoring.ui.viewmodel.AvatarUpdateResult
import com.example.childmonitoring.ui.viewmodel.ProfileViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ParentProfileFragment : BaseFragment() {

    private var _binding: FragmentParentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()

    private var pendingCameraUri: Uri? = null

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? -> uri?.let { uploadPhoto(it) } }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success -> if (success) pendingCameraUri?.let { uploadPhoto(it) } }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(context, "Camera permission is required", Toast.LENGTH_SHORT).show()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentParentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val toolbar = view.findViewById<Toolbar>(R.id.toolbar2)
        toolbar.title = " "
        (requireActivity() as AppCompatActivity).setSupportActionBar(toolbar)

        val uid = auth.currentUser?.uid ?: return

        binding.btnChangeAvatar.setOnClickListener { openAvatarPicker(uid) }

        observeState()
        viewModel.loadProfile(uid)
        setupExitMenu()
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
                                Toast.makeText(context, "Photo updated!", Toast.LENGTH_SHORT).show()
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
        binding.tvProfileRole.text = "Parent"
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
        when {
            !profile.photoUrl.isNullOrEmpty() -> {
                Glide.with(this).load(profile.photoUrl).circleCrop().into(binding.imgProfileAvatar)
            }
            !profile.avatarId.isNullOrEmpty() -> {
                binding.imgProfileAvatar.setImageResource(AvatarProvider.resourceIdFor(profile.avatarId))
            }
            else -> binding.imgProfileAvatar.setImageResource(R.drawable.avatar_girl_1)
        }
    }

    private fun openAvatarPicker(uid: String) {

        val sheet = AvatarPickerBottomSheet.newInstance(isChild = false)

        sheet.onPresetSelected = { avatarId -> viewModel.selectPresetAvatar(uid, avatarId) }
        sheet.onTakePhotoRequested = { requestCameraAndLaunch() }
        sheet.onChooseFromGalleryRequested = { galleryLauncher.launch("image/*") }

        sheet.show(childFragmentManager, "avatar_picker")
    }

    private fun requestCameraAndLaunch() {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun launchCamera() {
        val photoFile = File(requireContext().cacheDir, "profile_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            requireContext(), "${requireContext().packageName}.fileprovider", photoFile
        )
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    private fun uploadPhoto(uri: Uri) {
        val uid = auth.currentUser?.uid ?: return
        viewModel.uploadPhoto(uid, uri)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}