package com.example.childmonitoring.ui.fragment.parent


import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import androidx.navigation.fragment.navArgs
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import com.example.childmonitoring.R
import com.example.childmonitoring.databinding.FragmentParentShowLocationBinding
import com.example.childmonitoring.ui.viewmodel.ParentDashboardViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.database.FirebaseDatabase


class ParentShowLocationFragment : androidx.fragment.app.Fragment(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private var _binding: FragmentParentShowLocationBinding? = null
    private val binding get() = _binding!!
    private val database = FirebaseDatabase.getInstance()
    private val viewModel: ParentDashboardViewModel by viewModels()
    private val childUid by lazy { args.childUserId }
    private val args: ParentShowLocationFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentParentShowLocationBinding.inflate(inflater, container, false)
        return binding.root

    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment?
        mapFragment?.getMapAsync(this)

        Log.d("PARENT", "Child UID = $childUid")

    }



    override fun onMapReady(googleMap: GoogleMap) {

        mMap = googleMap

        viewModel.observeChildLocation(childUid)

        viewModel.childLocation.observe(viewLifecycleOwner) { location ->

            val childLocation = LatLng(location.first, location.second)

            mMap.clear()

            mMap.addMarker(
                MarkerOptions()
                    .position(childLocation)
                    .title("Child Location")
            )

            mMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(childLocation,16f)
            )
        }
    }

    fun db(){

    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
