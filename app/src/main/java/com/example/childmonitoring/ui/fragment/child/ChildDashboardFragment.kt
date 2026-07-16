package com.example.childmonitoring.ui.fragment.child

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.Criteria

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.example.childmonitoring.R
import com.example.childmonitoring.databinding.FragmentChildDashboardBinding

import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.ktx.Firebase

class ChildDashboardFragment : androidx.fragment.app.Fragment(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private var _binding: FragmentChildDashboardBinding? = null
    private val binding get() = _binding!!
    private val database = FirebaseDatabase.getInstance()
    private val auth = Firebase.auth

    private lateinit var locationManager: LocationManager
    private lateinit var locationListener: LocationListener
    private lateinit var permissionLauncher: ActivityResultLauncher<String>


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChildDashboardBinding.inflate(inflater, container, false)
        return binding.root

    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Log.d("GPS_TEST", "CHILD DASHBOARD AÇILDI")

        val mapFragment =
            childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment?

        Log.d("GPS_TEST", "MAP FRAGMENT = $mapFragment")

        mapFragment?.getMapAsync(this)


        registerLauncher()


        exitMenu()
    }



    override fun onMapReady(googleMap: GoogleMap) {
        Log.d("GPS_TEST", "MAP READY")
        mMap = googleMap

        locationManager = requireContext().getSystemService(AppCompatActivity.LOCATION_SERVICE) as LocationManager

        locationListener = object : LocationListener {

            override fun onLocationChanged(location: Location) {
                mMap.clear()
                val userLocation = LatLng(location.latitude, location.longitude)
                mMap.addMarker(MarkerOptions().position(userLocation).title("Your Location"))
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 15f))


                val currentUser = auth.currentUser
                if(currentUser != null) {
                    val userUid = currentUser.uid
                    val locationMap = mapOf(
                        "lng" to location.longitude,
                        "lat" to location.latitude,
                        "timestamp" to System.currentTimeMillis()
                    )

                    database.getReference("children")
                        .child(userUid)
                        .child("location")
                        .setValue(locationMap)

                    Log.d("CHILD_LOCATION", "Lat=${location.latitude}, Lng=${location.longitude}")

                }
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

            override fun onProviderEnabled(provider: String) {}

            override fun onProviderDisabled(provider: String) {}
        }



        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            startLocationUpdates()
        }
    }

    private fun startLocationUpdates() {
        Log.d("GPS_TEST", "START LOCATION CALLED")

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {val provider = locationManager.getBestProvider(
            Criteria(),
            true
        )

            Log.d("GPS_TEST", "PROVIDER = $provider")


            if (provider != null) {

                locationManager.requestLocationUpdates(
                    provider,
                    5000,
                    10f,
                    locationListener
                )

            }
        }
    }

    private fun registerLauncher() {
        permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
            if (result) {
                startLocationUpdates()
            } else {
                Toast.makeText(requireContext(), "Permission doesn't granted!", Toast.LENGTH_LONG).show()
            }
        }
    }
    fun db(){

    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    public fun exitMenu() {
        requireActivity().addMenuProvider(object : MenuProvider {

            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.main_menu, menu)


                menu.findItem(R.id.menu_show_map)?.isVisible = true
            }

            override fun onMenuItemSelected(item: MenuItem): Boolean {

                return when (item.itemId) {

                    R.id.menu_exit -> {

                        AlertDialog.Builder(requireContext())
                            .setTitle("Exit")
                            .setMessage("Are you sure you want to quit?")
                            .setPositiveButton("Yes") { dialog, _ ->

                                auth.signOut()

                                findNavController().navigate(
                                    R.id.FirstScreenFragment
                                )

                                dialog.dismiss()
                            }
                            .setNegativeButton("No", null)
                            .show()

                        true
                    }

                    else -> false
                }
            }

        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

}
