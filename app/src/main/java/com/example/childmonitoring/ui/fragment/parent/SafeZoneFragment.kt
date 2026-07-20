package com.example.childmonitoring.ui.fragment.parent

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.childmonitoring.R
import com.example.childmonitoring.databinding.FragmentSafeZoneBinding
import com.example.childmonitoring.ui.viewmodel.MapCenter
import com.example.childmonitoring.ui.viewmodel.SafeZoneViewModel
import com.example.childmonitoring.ui.viewmodel.SearchResultState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class SafeZoneFragment : Fragment(), OnMapReadyCallback {

    private var _binding: FragmentSafeZoneBinding? = null
    private val binding get() = _binding!!

    private val args: SafeZoneFragmentArgs by navArgs()
    private val viewModel: SafeZoneViewModel by viewModels()

    private var map: GoogleMap? = null
    private var marker: Marker? = null
    private var circle: Circle? = null

    private var hasCameraBeenPositioned = false

    companion object {
        private const val DEFAULT_ZOOM = 15f
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSafeZoneBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val mapFragment = childFragmentManager.findFragmentById(R.id.map_safe_zone) as SupportMapFragment?
        mapFragment?.getMapAsync(this)

        setupSearchBar()
        setupRadiusChips()
        setupButtons()
        observeUiState()
        observeSearchResult()

        if (!args.zoneId.isNullOrEmpty()) {
            viewModel.loadZoneForEdit(args.childUid, args.zoneId!!)
        } else {
            viewModel.loadInitialLocation(args.childUid)
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap

        map?.setOnMapClickListener { latLng ->
            viewModel.updateSelectedCenter(MapCenter(latLng.latitude, latLng.longitude))
        }

        applyCurrentStateToMap()
    }

    private fun setupSearchBar() {
        binding.searchViewZone.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else {
                false
            }
        }

        binding.btnSearchGo.setOnClickListener {
            performSearch()
        }

        binding.btnUseCurrentLocation.setOnClickListener {
            viewModel.useChildCurrentLocation()
        }
    }

    private fun performSearch() {
        val query = binding.searchViewZone.text?.toString().orEmpty()
        if (query.isBlank()) {
            Snackbar.make(binding.root, "Please enter a search term", Snackbar.LENGTH_SHORT).show()
            return
        }

        val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchViewZone.windowToken, 0)

        viewModel.search(requireContext(), query)
    }

    private fun setupRadiusChips() {
        binding.chipGroupRadius.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val radius = when (id) {
                R.id.chip_100m -> 100f
                R.id.chip_300m -> 300f
                R.id.chip_500m -> 500f
                else -> 500f
            }
            viewModel.updateRadius(radius)
        }
    }

    private fun setupButtons() {
        binding.etZoneName.doAfterTextChangedCompat { text ->
            viewModel.updateZoneName(text)
        }

        binding.btnSaveZone.setOnClickListener {
            viewModel.saveZone(args.childUid)
        }
    }

    private fun com.google.android.material.textfield.TextInputEditText.doAfterTextChangedCompat(
        action: (String) -> Unit
    ) {
        addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                action(s?.toString().orEmpty())
            }
        })
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoadingLocation.visibility =
                        if (state.isLoadingLocation) View.VISIBLE else View.GONE

                    binding.btnSaveZone.isEnabled = state.isSaveEnabled

                    if (binding.etZoneName.text.toString() != state.zoneName) {
                        binding.etZoneName.setText(state.zoneName)
                    }

                    when (state.radius.toInt()) {
                        100 -> binding.chipGroupRadius.check(R.id.chip_100m)
                        300 -> binding.chipGroupRadius.check(R.id.chip_300m)
                        500 -> binding.chipGroupRadius.check(R.id.chip_500m)
                    }

                    updateMapMarkerAndCircle(state.selectedCenter, state.radius)
                    state.moveCameraTo?.let {
                        animateCameraTo(it, DEFAULT_ZOOM)
                        viewModel.consumeCameraMove()
                    }

                    if (!hasCameraBeenPositioned && state.selectedCenter != null) {
                        animateCameraTo(state.selectedCenter, DEFAULT_ZOOM)
                        hasCameraBeenPositioned = true
                    }

                    if (state.noLocationAvailable) {
                        Snackbar.make(binding.root, "No child location available", Snackbar.LENGTH_LONG).show()
                        viewModel.consumeNoLocationFlag()
                    }

                    state.errorMessage?.let { message ->
                        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                        viewModel.consumeError()
                    }

                    if (state.saveSuccess) {
                        Snackbar.make(binding.root, "Safe zone saved!", Snackbar.LENGTH_SHORT).show()
                        viewModel.consumeSaveSuccess()
                        findNavController().popBackStack()
                    }
                }
            }
        }
    }

    private fun observeSearchResult() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.searchResult.collect { result ->
                    when (result) {
                        is SearchResultState.Loading -> {
                            binding.progressSearch.visibility = View.VISIBLE
                        }
                        is SearchResultState.Found -> {
                            binding.progressSearch.visibility = View.GONE
                            viewModel.updateSelectedCenter(result.center)
                            animateCameraTo(result.center, DEFAULT_ZOOM)
                            viewModel.resetSearchResult()
                        }
                        is SearchResultState.NotFound -> {
                            binding.progressSearch.visibility = View.GONE
                            Snackbar.make(
                                binding.root,
                                "No results found for \"${result.query}\"",
                                Snackbar.LENGTH_LONG
                            ).show()
                            viewModel.resetSearchResult()
                        }
                        is SearchResultState.Error -> {
                            binding.progressSearch.visibility = View.GONE
                            Snackbar.make(binding.root, result.message, Snackbar.LENGTH_LONG).show()
                            viewModel.resetSearchResult()
                        }
                        is SearchResultState.Idle -> {
                            binding.progressSearch.visibility = View.GONE
                        }
                    }
                }
            }
        }
    }

    private fun applyCurrentStateToMap() {
        val state = viewModel.uiState.value
        updateMapMarkerAndCircle(state.selectedCenter, state.radius)
        state.selectedCenter?.let {
            animateCameraTo(it, DEFAULT_ZOOM)
            hasCameraBeenPositioned = true
        }
    }

    private fun updateMapMarkerAndCircle(center: MapCenter?, radius: Float) {
        val googleMap = map ?: return
        if (center == null) return

        val latLng = LatLng(center.latitude, center.longitude)

        if (marker == null) {
            marker = googleMap.addMarker(
                MarkerOptions().position(latLng).title("Safe Zone Center")
            )
        } else {
            marker?.position = latLng
        }

        if (circle == null) {
            circle = googleMap.addCircle(
                CircleOptions()
                    .center(latLng)
                    .radius(radius.toDouble())
                    .strokeWidth(3f)
                    .strokeColor(0xFF2196F3.toInt())
                    .fillColor(0x332196F3)
            )
        } else {
            circle?.center = latLng
            circle?.radius = radius.toDouble()
        }
    }

    private fun animateCameraTo(center: MapCenter, zoom: Float) {
        val googleMap = map ?: return
        val latLng = LatLng(center.latitude, center.longitude)
        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, zoom))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        marker = null
        circle = null
        map = null
        _binding = null
    }
}