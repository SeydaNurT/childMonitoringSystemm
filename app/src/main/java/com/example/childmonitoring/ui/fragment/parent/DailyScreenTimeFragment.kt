package com.example.childmonitoring.ui.fragment.parent

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.childmonitoring.databinding.FragmentDailyScreenTimeBinding
import com.example.childmonitoring.ui.adapter.DailyUsageAdapter
import com.example.childmonitoring.ui.viewmodel.DailyScreenTimeViewModel
import kotlinx.coroutines.launch

class DailyScreenTimeFragment : Fragment() {

    private var _binding: FragmentDailyScreenTimeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DailyScreenTimeViewModel by viewModels()
    private lateinit var childUid: String

    companion object {
        private const val ARG_CHILD_UID = "childUid"
        fun newInstance(childUid: String): DailyScreenTimeFragment {
            return DailyScreenTimeFragment().apply {
                arguments = Bundle().apply { putString(ARG_CHILD_UID, childUid) }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDailyScreenTimeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        childUid = arguments?.getString(ARG_CHILD_UID) ?: return

        binding.rvDailyUsage.layoutManager = LinearLayoutManager(requireContext())
        val adapter = DailyUsageAdapter { appUsage ->
            android.util.Log.d("NAV_DEBUG", "Clicked: ${appUsage.packageName}")
            try {
                val action = ScreenTimeTabFragmentDirections
                    .actionScreenTimeTabFragmentToSetTimeLimitFragment(
                        childUid, appUsage.packageName, appUsage.appName
                    )
                findNavController().navigate(action)
                android.util.Log.d("NAV_DEBUG", "Navigate Called")
            } catch (e: Exception) {
                android.util.Log.e("NAV_DEBUG", "Navigate Error: ${e.message}")
            }
        }

        binding.rvDailyUsage.adapter = adapter

        observeState(adapter)
        viewModel.startListening(childUid)
    }

    private fun observeState(adapter: DailyUsageAdapter) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoading.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    adapter.submitList(state.apps)

                    val hours = state.totalMinutes / 60
                    val minutes = state.totalMinutes % 60
                    binding.tvTodayTotal.text = "${hours}h ${minutes}m"
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}