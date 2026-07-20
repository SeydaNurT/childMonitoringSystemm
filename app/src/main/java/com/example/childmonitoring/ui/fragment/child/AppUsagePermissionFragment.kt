package com.example.childmonitoring.ui.fragment.child

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.childmonitoring.databinding.FragmentAppUsagePermissionBinding
import com.example.childmonitoring.service.AppBlockerAccessibilityService
import com.example.childmonitoring.util.PermissionUtils

class AppUsagePermissionFragment : Fragment() {

    private var _binding: FragmentAppUsagePermissionBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAppUsagePermissionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        updateUi()
        checkOverlayPermission()

        binding.btnGrantUsageAccess.setOnClickListener {
            PermissionUtils.requestUsageStatsPermission(requireContext())
        }
        binding.btnGrantAccessibility.setOnClickListener {
            PermissionUtils.requestAccessibilityPermission(requireContext())
        }

    }

    override fun onResume() {
        super.onResume()
        updateUi()
        checkOverlayPermission()
    }

    private fun checkOverlayPermission() {
        if (!PermissionUtils.hasOverlayPermission(requireContext())) {
            PermissionUtils.requestOverlayPermission(requireContext())
        }
    }

    private fun updateUi() {
        val hasUsage = PermissionUtils.hasUsageStatsPermission(requireContext())
        val hasAccessibility = PermissionUtils.hasAccessibilityPermission(
            requireContext(), AppBlockerAccessibilityService::class.java
        )
        binding.btnGrantUsageAccess.isEnabled = !hasUsage
        binding.btnGrantAccessibility.isEnabled = !hasAccessibility
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}