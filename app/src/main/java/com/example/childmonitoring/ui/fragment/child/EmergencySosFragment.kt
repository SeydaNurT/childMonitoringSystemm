package com.example.childmonitoring.ui.fragment.child

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.childmonitoring.data.repository.SosRepository
import com.example.childmonitoring.databinding.FragmentEmergencySosBinding
import com.example.childmonitoring.service.SosLocationForegroundService
import com.example.childmonitoring.ui.viewmodel.SosScreenState
import com.example.childmonitoring.ui.viewmodel.SosViewModel
import com.example.childmonitoring.util.BatteryUtils
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import android.os.VibrationEffect
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import android.content.Context
import kotlinx.coroutines.tasks.await

class EmergencySosFragment : Fragment() {

    private var _binding: FragmentEmergencySosBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SosViewModel by viewModels()
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private var countDownTimer: CountDownTimer? = null
    private val holdDurationMs = 3_000L

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEmergencySosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSosButton()
        setupStopButton()
        observeState()
    }

    @Suppress("ClickableViewAccessibility")
    private fun setupSosButton() {
        binding.btnSos.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (!hasLocationPermission()) {
                        binding.tvHint.text = "Location permission is required to send SOS."
                        return@setOnTouchListener true
                    }
                    startHoldCountdown()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    cancelHoldCountdown()
                    true
                }
                else -> false
            }
        }
    }

    private fun startHoldCountdown() {
        viewModel.onCountdownStarted()
        binding.progressHold.progress = 0
        binding.progressHold.max = 3

        countDownTimer = object : CountDownTimer(holdDurationMs, 1000L) {
            var tick = 0

            override fun onTick(millisUntilFinished: Long) {
                tick++
                binding.progressHold.progress = tick
                binding.tvCountdown.text = (3 - tick + 1).coerceAtLeast(1).toString()
                vibrateTick()
            }

            override fun onFinish() {
                binding.progressHold.progress = 3
                triggerEmergency()
            }
        }.start()
    }

    private fun cancelHoldCountdown() {
        countDownTimer?.cancel()
        countDownTimer = null
        binding.progressHold.progress = 0
        viewModel.onCountdownCancelled()
    }

    private fun vibrateTick() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (requireContext().getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            requireContext().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(150)
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun triggerEmergency() {
        val childUid = auth.currentUser?.uid ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            val childDoc = db.collection("users").document(childUid).get().await()
            val parentUid = childDoc.getString("parentUid") ?: return@launch
            val childName = childDoc.getString("name") ?: "Your child"

            val fusedClient = LocationServices.getFusedLocationProviderClient(requireContext())
            try {
                val location = fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
                if (location == null) {
                    binding.tvHint.text = "Waiting for GPS..."
                    return@launch
                }
                val battery = BatteryUtils.getBatteryInfo(requireContext())

                viewModel.triggerSos(
                    childUid, parentUid, childName,
                    location.latitude, location.longitude, location.accuracy,
                    battery.level, battery.isCharging
                )
            } catch (e: SecurityException) {
                binding.tvHint.text = "Location permission denied."
            }
        }
    }

    private fun setupStopButton() {
        binding.btnStopSos.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Stop Emergency?")
                .setMessage("Are you sure you want to stop the SOS alert?")
                .setPositiveButton("Yes") { _, _ ->
                    auth.currentUser?.uid?.let { viewModel.stopSos(it) }
                }
                .setNegativeButton("No", null)
                .show()
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.screenState.collect { state ->
                    when (state) {
                        is SosScreenState.Idle -> showIdleUi()
                        is SosScreenState.Countdown -> {}
                        is SosScreenState.Starting -> binding.tvHint.text = "Starting emergency..."
                        is SosScreenState.Active -> {
                            showActiveUi()
                            startLocationForegroundService(state.alertId)
                        }
                        is SosScreenState.Resolved -> {
                            showIdleUi()
                            stopLocationForegroundService()
                        }
                        is SosScreenState.Error -> binding.tvHint.text = state.message
                    }
                }
            }
        }
    }

    private fun showIdleUi() {
        binding.groupActive.visibility = View.GONE
        binding.btnSos.visibility = View.VISIBLE
        binding.progressHold.progress = 0
        binding.tvHint.text = "Press and hold for 3 seconds"
    }

    private fun showActiveUi() {
        binding.groupActive.visibility = View.VISIBLE
        binding.btnSos.visibility = View.GONE
        binding.tvActiveStatus.text = "Emergency Active\nParent has been notified.\nSharing live location..."
    }

    private fun startLocationForegroundService(alertId: String) {
        val intent = Intent(requireContext(), SosLocationForegroundService::class.java)
            .putExtra(SosLocationForegroundService.EXTRA_ALERT_ID, alertId)
        ContextCompat.startForegroundService(requireContext(), intent)
    }

    private fun stopLocationForegroundService() {
        requireContext().stopService(Intent(requireContext(), SosLocationForegroundService::class.java))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        countDownTimer?.cancel()
        _binding = null
    }
}