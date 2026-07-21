package com.example.childmonitoring.activity

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.childmonitoring.data.entity.SosStatus
import com.example.childmonitoring.databinding.ActivityEmergencyAlertBinding
import com.example.childmonitoring.service.SosFcmService
import com.example.childmonitoring.ui.viewmodel.EmergencyAlertViewModel
import com.example.childmonitoring.util.SosAlarmPlayer
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EmergencyAlertActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEmergencyAlertBinding
    private val viewModel: EmergencyAlertViewModel by viewModels()
    private lateinit var alarmPlayer: SosAlarmPlayer

    private var alertId: String? = null
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()

        binding = ActivityEmergencyAlertBinding.inflate(layoutInflater)
        setContentView(binding.root)

        alarmPlayer = SosAlarmPlayer(this)

        alertId = intent.getStringExtra(SosFcmService.EXTRA_ALERT_ID)
        val childName = intent.getStringExtra(SosFcmService.EXTRA_CHILD_NAME) ?: "Your child"
        binding.tvChildName.text = childName

        alarmPlayer.startAlarm()
        alarmPlayer.startVibration()

        alertId?.let { viewModel.observeAlert(it) }
        observeAlert()
        setupButtons()
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(KeyguardManager::class.java)
            keyguardManager?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    private fun observeAlert() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.alert.collect { alert ->
                    if (alert == null) return@collect

                    binding.tvStatus.text = alert.status
                    binding.tvLastUpdate.text = "Last update: ${timeFormat.format(Date(alert.timestamp))}"

                    if (alert.status == SosStatus.RESOLVED) {
                        alarmPlayer.stopAll()
                        finish()
                    }
                }
            }
        }
    }

    private fun setupButtons() {
        binding.btnViewLocation.setOnClickListener {
            val alert = viewModel.alert.value ?: return@setOnClickListener
            val uri = Uri.parse(
                "geo:${alert.latitude},${alert.longitude}?q=${alert.latitude},${alert.longitude}(${alert.childName})"
            )
            val mapIntent = Intent(Intent.ACTION_VIEW, uri)
            if (mapIntent.resolveActivity(packageManager) != null) {
                startActivity(mapIntent)
            }
        }

        binding.btnStopSound.setOnClickListener {
            alarmPlayer.stopAll()
        }

        binding.btnResolve.setOnClickListener {
            viewModel.resolve()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        alarmPlayer.stopAll()
    }
}