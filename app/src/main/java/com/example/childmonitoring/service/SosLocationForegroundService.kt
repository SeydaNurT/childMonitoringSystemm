package com.example.childmonitoring.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.childmonitoring.R
import com.example.childmonitoring.data.repository.SosRepository
import com.example.childmonitoring.util.BatteryUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SosLocationForegroundService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private val repository = SosRepository()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var alertId: String? = null

    companion object {
        const val EXTRA_ALERT_ID = "alertId"
        private const val CHANNEL_ID = "sos_tracking_channel"
        private const val NOTIFICATION_ID = 9002
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        startForegroundWithNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        alertId = intent?.getStringExtra(EXTRA_ALERT_ID)
        if (alertId != null) startHighFrequencyUpdates(alertId!!)
        return START_STICKY
    }

    private fun startHighFrequencyUpdates(currentAlertId: String) {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateDistanceMeters(10f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                val childUid = FirebaseAuth.getInstance().currentUser?.uid ?: return

                scope.launch {
                    val battery = BatteryUtils.getBatteryInfo(applicationContext)
                    repository.updateLocation(
                        alertId = currentAlertId,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracy = location.accuracy,
                        batteryLevel = battery.level,
                        batteryCharging = battery.isCharging
                    )
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                request, locationCallback, mainLooper
            )
        } catch (e: SecurityException) {

        }
    }

    private fun startForegroundWithNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "SOS Live Tracking", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Emergency SOS active")
            .setContentText("Sharing live location with parent")
            .setSmallIcon(R.drawable.ic_notifications)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this, NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::locationCallback.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}