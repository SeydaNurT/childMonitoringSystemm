package com.example.childmonitoring.ui.fragment.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.GridLayoutManager
import com.example.childmonitoring.databinding.BottomsheetAvatarPickerBinding
import com.example.childmonitoring.ui.adapter.AvatarAdapter
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class AvatarPickerBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomsheetAvatarPickerBinding? = null
    private val binding get() = _binding!!

    private var isChild = false

    var onPresetSelected: ((String) -> Unit)? = null
    var onTakePhotoRequested: (() -> Unit)? = null
    var onChooseFromGalleryRequested: (() -> Unit)? = null

    companion object {
        private const val ARG_IS_CHILD = "isChild"
        fun newInstance(isChild: Boolean): AvatarPickerBottomSheet {
            return AvatarPickerBottomSheet().apply {
                arguments = Bundle().apply { putBoolean(ARG_IS_CHILD, isChild) }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomsheetAvatarPickerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        isChild = arguments?.getBoolean(ARG_IS_CHILD) ?: false

        binding.rvAvatars.layoutManager = GridLayoutManager(requireContext(), 4)
        binding.rvAvatars.adapter = AvatarAdapter(AvatarProvider.CHILD_AVATAR_IDS) { avatarId ->
            onPresetSelected?.invoke(avatarId)
            dismiss()
        }

        if (isChild) {
            binding.btnTakePhoto.visibility = View.GONE
            binding.btnChooseGallery.visibility = View.GONE
        } else {
            binding.btnTakePhoto.setOnClickListener {
                onTakePhotoRequested?.invoke()
                dismiss()
            }
            binding.btnChooseGallery.setOnClickListener {
                onChooseFromGalleryRequested?.invoke()
                dismiss()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}