package com.example.childmonitoring.ui.fragment.parent

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.childmonitoring.R
import com.example.childmonitoring.databinding.FragmentSafeZoneListBinding
import com.example.childmonitoring.ui.adapter.SafeZoneAdapter
import com.example.childmonitoring.ui.viewmodel.SafeZoneViewModel

class SafeZoneListFragment : Fragment() {

    private var _binding: FragmentSafeZoneListBinding? = null
    private val binding get() = _binding!!

    private val args: SafeZoneListFragmentArgs by navArgs()
    private val viewModel: SafeZoneViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSafeZoneListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbarSafeZones)
        setupMenu()

        binding.rvSafeZones.layoutManager = LinearLayoutManager(requireContext())

        val adapter = SafeZoneAdapter(
            onItemClick = { zone ->
                val action = SafeZoneListFragmentDirections
                    .actionSafeZoneListFragmentToSafeZoneFragment(args.childUid, zone.id)
                findNavController().navigate(action)
            },
            onDeleteClick = { zone ->
                viewModel.deleteZone(args.childUid, zone.id)
            },
            onToggleEnabled = { zone, isEnabled ->
                viewModel.toggleZoneEnabled(args.childUid, zone.id, isEnabled)
            }
        )
        binding.rvSafeZones.adapter = adapter

        viewModel.zones.observe(viewLifecycleOwner) { zones ->
            adapter.submitList(zones)
            binding.tvEmptyState.visibility = if (zones.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.startListeningZones(args.childUid)

        binding.fabAddZone.setOnClickListener {
            val action = SafeZoneListFragmentDirections
                .actionSafeZoneListFragmentToSafeZoneFragment(args.childUid, null)
            findNavController().navigate(action)
        }
    }

    private fun setupMenu() {
        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.safe_zone_list_menu, menu)
            }

            override fun onMenuItemSelected(item: MenuItem): Boolean {
                return when (item.itemId) {
                    R.id.menu_view_alerts -> {
                        val action = SafeZoneListFragmentDirections
                            .actionSafeZoneListFragmentToSafeZoneAlertFragment(args.childUid)
                        findNavController().navigate(action)
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}