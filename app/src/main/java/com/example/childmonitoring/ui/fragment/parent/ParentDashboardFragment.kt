package com.example.childmonitoring.ui.fragment.parent

import android.os.Bundle
import android.util.Log
import android.view.*
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.appcompat.widget.Toolbar
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.childmonitoring.R
import com.example.childmonitoring.data.entity.*
import com.example.childmonitoring.databinding.FragmentParentDashboardBinding
import com.example.childmonitoring.ui.adapter.ParentDashboardAdapter
import com.example.childmonitoring.ui.base.BaseFragment
import com.example.childmonitoring.ui.viewmodel.ParentDashboardViewModel
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.childmonitoring.util.SosActiveAlertObserver
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.example.childmonitoring.data.repository.PresenceRepository
import com.example.childmonitoring.util.BatteryUtils
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.childmonitoring.data.repository.FcmTokenRepository
import kotlinx.coroutines.launch

class ParentDashboardFragment : Fragment() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        android.util.Log.d("NOTIFICATION_DEBUG", "Parent POST_NOTIFICATIONS granted=$granted")
    }

    private var _binding: FragmentParentDashboardBinding? = null
    private val binding get() = _binding!!

    private val presenceRepository = PresenceRepository()

    private val viewModel: ParentDashboardViewModel by viewModels()

    private val args: ParentDashboardFragmentArgs by navArgs()

    private val childUid by lazy { args.childUid }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentParentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        loadParentHeaderInfo()

        val rv = binding.rvDashboard
        binding.rvDashboard.layoutManager = GridLayoutManager(requireContext(), 1)
        Log.d("CHILD_UID", childUid)
        setupRecycler()
        autoNavigateIfConnected()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }

        val bottomNav = view.findViewById<BottomNavigationView>(R.id.bottom_nav)
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_bell -> {
                    findNavController().navigate(
                        R.id.actionParentDashboardFragmentTSafeZoneAlertFragment
                    )
                    true
                }
                R.id.nav_profile -> {
                    findNavController().navigate(
                        R.id.actionParentDashboardFragmentToParentProfileFragment
                    )
                    true
                }
                else -> false
            }
        }

        val parentUid = FirebaseAuth.getInstance().currentUser?.uid

        if (parentUid != null) {
            SosActiveAlertObserver.start(requireContext().applicationContext, parentUid)
        }

        requestNotificationPermissionIfNeeded()
        syncFcmToken()
    }

    private fun loadParentHeaderInfo() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        FirebaseFirestore.getInstance().collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (!isAdded) return@addOnSuccessListener

                val name = doc.getString("name") ?: ""
                val surname = doc.getString("surname") ?: ""
                val fullName = "$name $surname".trim()

                val formattedName = fullName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }

                binding.tvDashboardGreeting.text = "Hello ${formattedName.ifEmpty { "Parent" }}!"

                val photoUrl = doc.getString("photoUrl")
                val avatarId = doc.getString("avatarId")

                when {
                    !photoUrl.isNullOrEmpty() -> {
                        com.bumptech.glide.Glide.with(this)
                            .load(photoUrl)
                            .circleCrop()
                            .into(binding.imgDashboardAvatar)
                    }
                    !avatarId.isNullOrEmpty() -> {
                        binding.imgDashboardAvatar.setImageResource(
                            com.example.childmonitoring.ui.fragment.profile.AvatarProvider.resourceIdFor(avatarId)
                        )
                    }
                    else -> {
                        binding.imgDashboardAvatar.setImageResource(R.drawable.avatar_girl_1)
                    }
                }
            }
            .addOnFailureListener {
                if (isAdded) {
                    binding.tvDashboardGreeting.text = "Hello Parent!"
                }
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
        val parentUid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            FcmTokenRepository().syncCurrentToken(parentUid)
        }
    }


    private fun setupRecycler(){
        val dashboardList = listOf(
            DashboardItem("Location", "See where your child is right now", R.drawable.location2, DashboardType.LOCATION),
            //DashboardItem("Call Logs", "Review recent calls", R.drawable.calllogs2, DashboardType.CALL_LOGS),
            DashboardItem("Chat", "Talk to your child", R.drawable.chat, DashboardType.MESSAGES),
            DashboardItem("Screen Time", "Track daily usage", R.drawable.screentime2, DashboardType.SCREEN_TIME),
            DashboardItem("Safe Zones", "Manage safe areas and alerts", R.drawable.safe_zone, DashboardType.SAFE_ZONE)

        )


        val adapter = ParentDashboardAdapter(dashboardList) { item ->
            handleDashboardClick(item)
        }
        binding.rvDashboard.layoutManager = GridLayoutManager(requireContext(), 1)
        binding.rvDashboard.adapter = adapter
    }

    /* private fun observeLocation(){
        val childUid = "CHILD_UID_HERE"
        viewModel.observeChildLocation(childUid)

        viewModel.childLocation.observe(viewLifecycleOwner){ location ->
            Toast.makeText(requireContext(), "Child location: ${location.first}, ${location.second}", Toast.LENGTH_SHORT).show()
            viewModel.childLocation.observe(viewLifecycleOwner) { location ->
                Log.d("LOCATION", "Lat: ${location.first}, Lng: ${location.second}")
            }
        }

    } */

    private fun handleDashboardClick(item: DashboardItem) {
        when (item.type) {
            DashboardType.LOCATION -> {
                val action = ParentDashboardFragmentDirections.actionParentDashboardFragmentToParentShowLocationFragment(childUid)
                findNavController().navigate(action)
            }
            DashboardType.SCREEN_TIME, DashboardType.APP_USAGE -> {
                val action = ParentDashboardFragmentDirections
                    .actionParentDashboardFragmentToScreenTimeTabFragment(childUid)
                findNavController().navigate(action)
            }
            DashboardType.SAFE_ZONE -> {
                val action = ParentDashboardFragmentDirections
                    .actionParentDashboardFragmentToSafeZoneListFragment(childUid)
                findNavController().navigate(action)
            }
            DashboardType.CALL_LOGS -> {
            }
            DashboardType.MESSAGES -> {
                navigateToChat()
            }

            else -> {}
        }

    }

    private fun navigateToChat() {
        val parentUid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        lifecycleScope.launch {
            val childDoc = FirebaseFirestore.getInstance()
                .collection("users").document(childUid).get().await()
            val childName = childDoc.getString("name") ?: "Child"

            val action = ParentDashboardFragmentDirections
                .actionParentDashboardFragmentToChatFragment(parentUid, childUid, childName)
            findNavController().navigate(action)
        }
    }



    private fun autoNavigateIfConnected() {
        /*when child loc came  */
        viewModel.childLocation.observe(viewLifecycleOwner) { location ->
            if (location != null) {
                // enter dashboard navigation
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val parentUid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        presenceRepository.goOnline(parentUid)
        val battery = BatteryUtils.getBatteryInfo(requireContext())
        presenceRepository.updateBattery(parentUid, battery.level, battery.isCharging)
    }

    override fun onPause() {
        super.onPause()
        FirebaseAuth.getInstance().currentUser?.uid?.let { presenceRepository.goOffline(it) }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}