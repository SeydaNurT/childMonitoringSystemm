package com.example.childmonitoring.ui.fragment.parent

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.childmonitoring.databinding.FragmentDayDetailBinding
import com.example.childmonitoring.ui.adapter.DailyUsageAdapter
import com.example.childmonitoring.ui.viewmodel.DayDetailViewModel
import kotlinx.coroutines.launch

class DayDetailFragment : Fragment() {

    private var _binding: FragmentDayDetailBinding? = null
    private val binding get() = _binding!!

    private val args: DayDetailFragmentArgs by navArgs()
    private val viewModel: DayDetailViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDayDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbarDayDetail)
        binding.toolbarDayDetail.title = args.dayLabel

        binding.rvDayApps.layoutManager = LinearLayoutManager(requireContext())
        val adapter = DailyUsageAdapter { appUsage ->
            val action = DayDetailFragmentDirections
                .actionDayDetailFragmentToSetTimeLimitFragment(
                    args.childUid, appUsage.packageName, appUsage.appName
                )
            findNavController().navigate(action)
        }
        binding.rvDayApps.adapter = adapter

        observeState(adapter)
        viewModel.loadDay(args.childUid, args.date)
    }

    private fun observeState(adapter: DailyUsageAdapter) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoadingDay.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.tvEmptyDay.visibility =
                        if (!state.isLoading && state.apps.isEmpty()) View.VISIBLE else View.GONE

                    adapter.submitList(state.apps)

                    val hours = state.totalMinutes / 60
                    val minutes = state.totalMinutes % 60
                    binding.tvDayTotalTime.text = if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
                    binding.tvDayAppCount.text = "${state.appCount} apps used"
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}