package com.example.childmonitoring.ui.fragment.child

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.childmonitoring.R
import com.example.childmonitoring.service.SafeZoneForegroundService
import com.example.childmonitoring.util.PermissionUtils
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.childmonitoring.service.SafeZoneMonitor
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.util.Calendar
import java.util.concurrent.TimeUnit
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.ExistingPeriodicWorkPolicy
import com.example.childmonitoring.service.MidnightRolloverWorker
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.childmonitoring.data.repository.PresenceRepository
import com.example.childmonitoring.util.BatteryUtils
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.example.childmonitoring.data.repository.FcmTokenRepository
import kotlinx.coroutines.launch
import com.example.childmonitoring.ui.fragment.profile.AvatarProvider
import com.bumptech.glide.Glide

class FirstChildDashboardFragment : Fragment() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        android.util.Log.d("NOTIFICATION_DEBUG", "Child POST_NOTIFICATIONS granted=$granted")
    }

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var safeZoneMonitor: SafeZoneMonitor? = null

    private val presenceRepository = PresenceRepository()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_first_child_dashboardd, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val bottomNav = view.findViewById<BottomNavigationView>(R.id.bottom_nav)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {

                R.id.nav_profile -> {
                    findNavController().navigate(
                        R.id.actionFirstChildDashboardFragmentToChildProfileFragment
                    )
                    true
                }

                else -> false
            }
        }

        setupCards(view)
        loadUserNameFromFirebase(view)
        requestNotificationPermissionIfNeeded()
        syncFcmToken()
        scheduleUsageSync()
        scheduleMidnightRollover()
        test()

        startSafeZoneMonitoringService()

        val uid = auth.currentUser?.uid
        if (uid != null) {
            safeZoneMonitor = SafeZoneMonitor(uid).also { it.start() }

        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun syncFcmToken() {
        val childUid = auth.currentUser?.uid ?: return
        lifecycleScope.launch {
            FcmTokenRepository().syncCurrentToken(childUid)
        }
    }


    override fun onResume() {
        super.onResume()
        val childUid = auth.currentUser?.uid ?: return
        presenceRepository.goOnline(childUid)
        val battery = BatteryUtils.getBatteryInfo(requireContext())
        presenceRepository.updateBattery(childUid, battery.level, battery.isCharging)
        loadAvatarImage(requireView())
    }

    override fun onPause() {
        super.onPause()
        auth.currentUser?.uid?.let { presenceRepository.goOffline(it) }
    }

    private fun loadAvatarImage(root: View) {
        val uid = auth.currentUser?.uid ?: return
        val imgAvatar = root.findViewById<ImageView>(R.id.img_avatar)

        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (!isAdded) return@addOnSuccessListener

                val photoUrl = doc.getString("photoUrl")
                val avatarId = doc.getString("avatarId")

                when {
                    !photoUrl.isNullOrEmpty() -> {
                        Glide.with(this).load(photoUrl).circleCrop().into(imgAvatar)
                    }

                    !avatarId.isNullOrEmpty() -> {
                        imgAvatar.setImageResource(AvatarProvider.resourceIdFor(avatarId))
                    }

                    else -> {
                        imgAvatar.setImageResource(R.drawable.avatar_girl_1)
                    }
                }
            }}

    private fun setupCards(root: View) {
        val cardSos = root.findViewById<MaterialCardView>(R.id.card_sos)
        val cardLocation = root.findViewById<MaterialCardView>(R.id.card_location)
        val cardChat = root.findViewById<MaterialCardView>(R.id.card_chat)

        // SOS
        cardSos.findViewById<FrameLayout>(R.id.icon_container)
            .setBackgroundResource(R.drawable.child_sos)
        cardSos.findViewById<TextView>(R.id.tv_card_title).apply {
            text = getString(R.string.sos_title)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_end))
        }
        cardSos.findViewById<TextView>(R.id.tv_card_desc).text = getString(R.string.sos_desc)

        cardSos.setOnClickListener {
            findNavController().navigate(R.id.actionFirstChildDashboardFragmentToEmergencySosFragment)
        }

        // Location Card
        cardLocation.findViewById<FrameLayout>(R.id.icon_container)
            .setBackgroundResource(R.drawable.child_loc)
        cardLocation.findViewById<TextView>(R.id.tv_card_title).apply {
            text = getString(R.string.location_title)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.location_purple))
        }

        cardLocation.findViewById<TextView>(R.id.tv_card_desc).text =
            getString(R.string.location_desc)

        cardLocation.setOnClickListener {
            findNavController().navigate(R.id.actionFirstChildDashboardFragmentToChildDashboardFragment)
        }

        // Chat
        cardChat.findViewById<FrameLayout>(R.id.icon_container)
            .setBackgroundResource(R.drawable.child_chat)
        cardChat.findViewById<TextView>(R.id.tv_card_title).apply {
            text = getString(R.string.chat_title)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.chat_blue))
        }

        cardChat.findViewById<TextView>(R.id.tv_card_desc).text =
            getString(R.string.chat_desc)

        cardChat.setOnClickListener {
            val childUid = auth.currentUser?.uid ?: return@setOnClickListener
            lifecycleScope.launch {
                val doc = db.collection("users").document(childUid).get().await()
                val parentUid = doc.getString("parentUid") ?: return@launch
                val action = FirstChildDashboardFragmentDirections
                    .actionFirstChildDashboardFragmentToChatFragment(parentUid, childUid, "Parent")
                findNavController().navigate(action)
            }
        }


    }

    private fun loadUserNameFromFirebase(root: View) {
        val tvGreeting = root.findViewById<TextView>(R.id.tv_greeting)
        val tvPoints = root.findViewById<TextView>(R.id.tv_points)
        val uid = auth.currentUser?.uid ?: return

        db.collection("users").document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (!isAdded) return@addOnSuccessListener

                val name = doc.getString("name") ?: "User"
                val points = doc.getLong("points") ?: 0

                val formattedName = name.replaceFirstChar { it.uppercase() }
                tvGreeting.text = "${getString(R.string.greeting_prefix)} $formattedName! 👋"
                tvPoints.text = points.toString()
            }
            .addOnFailureListener {
                if (isAdded) {
                    tvGreeting.text = "${getString(R.string.greeting_prefix)} User! 👋"
                }
            }
    }

    private fun scheduleUsageSync() {
        if (!PermissionUtils.hasUsageStatsPermission(requireContext())) {
            PermissionUtils.requestUsageStatsPermission(requireContext())
            return
        }

        val request = androidx.work.PeriodicWorkRequestBuilder<com.example.childmonitoring.service.UsageSyncWorker>(
            15, java.util.concurrent.TimeUnit.MINUTES
        ).build()

        androidx.work.WorkManager.getInstance(requireContext())
            .enqueueUniquePeriodicWork(
                "usage_sync",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }

    fun test(){
        val testRequest = androidx.work.OneTimeWorkRequestBuilder<com.example.childmonitoring.service.UsageSyncWorker>().build()
        androidx.work.WorkManager.getInstance(requireContext()).enqueue(testRequest)
    }

    private fun startSafeZoneMonitoringService() {
        val intent = Intent(requireContext(), SafeZoneForegroundService::class.java)
        ContextCompat.startForegroundService(requireContext(), intent)
    }

    private fun scheduleMidnightRollover() {
        val now = Calendar.getInstance()
        val nextMidnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val initialDelay = nextMidnight.timeInMillis - now.timeInMillis

        val request = PeriodicWorkRequestBuilder<MidnightRolloverWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(requireContext())
            .enqueueUniquePeriodicWork(
                MidnightRolloverWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }

}