package com.example.childmonitoring.ui.fragment.parent

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.childmonitoring.data.entitity.SafeZoneAlert
import com.example.childmonitoring.databinding.FragmentSafeZoneAlertBinding
import com.example.childmonitoring.ui.adapter.SafeZoneAlertAdapter
import com.example.childmonitoring.ui.viewmodel.SafeZoneAlertViewModel
import com.example.childmonitoring.util.NotificationHelper
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth

class SafeZoneAlertFragment : Fragment() {

    private var _binding: FragmentSafeZoneAlertBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SafeZoneAlertViewModel by viewModels()
    private val auth = FirebaseAuth.getInstance()

    private var previousAlertIds: Set<String> = emptySet()
    private var isFirstLoad = true

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSafeZoneAlertBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbarAlerts)
        binding.rvAlerts.layoutManager = LinearLayoutManager(requireContext())

        val parentUid = auth.currentUser?.uid ?: return

        val adapter = SafeZoneAlertAdapter { alert ->
            onAlertClicked(parentUid, alert)
        }
        binding.rvAlerts.adapter = adapter

        viewModel.alerts.observe(viewLifecycleOwner) { alerts ->
            adapter.submitList(alerts)
            binding.tvEmptyAlerts.visibility = if (alerts.isEmpty()) View.VISIBLE else View.GONE

            handleNewAlerts(alerts)
        }

        viewModel.startListening(parentUid)
    }

    private fun handleNewAlerts(alerts: List<SafeZoneAlert>) {
        val currentIds = alerts.map { it.id }.toSet()

        if (isFirstLoad) {
            previousAlertIds = currentIds
            isFirstLoad = false
            return
        }

        val newAlerts = alerts.filter { it.id !in previousAlertIds && !it.isRead }
        previousAlertIds = currentIds

        newAlerts.firstOrNull()?.let { alert ->
            showExitAlert(alert)
        }
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showExitAlert(alert: SafeZoneAlert) {
        val message = " Child Left ${alert.zoneName} Safe Zone"

        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()

        NotificationHelper.showSafeZoneAlert(
            requireContext(),
            title = "Safe Zone Alert",
            message = message
        )

        AlertDialog.Builder(requireContext())
            .setTitle("Safe Zone Alert")
            .setMessage(message)
            .setPositiveButton("View") { dialog, _ ->
                val parentUid = auth.currentUser?.uid
                if (parentUid != null) {
                    onAlertClicked(parentUid, alert)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Dismiss", null)
            .show()
    }

    private fun onAlertClicked(parentUid: String, alert: SafeZoneAlert) {
        if (!alert.isRead) {
            viewModel.markAsRead(parentUid, alert.id)
        }
        openInMaps(alert.latitude, alert.longitude, alert.zoneName)
    }

    private fun openInMaps(lat: Double, lng: Double, label: String) {
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        if (intent.resolveActivity(requireContext().packageManager) != null) {
            startActivity(intent)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}