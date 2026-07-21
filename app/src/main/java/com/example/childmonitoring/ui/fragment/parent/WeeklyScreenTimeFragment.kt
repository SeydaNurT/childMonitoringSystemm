package com.example.childmonitoring.ui.fragment.parent

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.findNavController
import com.example.childmonitoring.data.entity.DaySummary
import com.example.childmonitoring.databinding.FragmentWeeklyScreenTimeBinding
import com.example.childmonitoring.ui.viewmodel.WeeklyScreenTimeViewModel
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import com.github.mikephil.charting.highlight.Highlight
import kotlinx.coroutines.launch

class WeeklyScreenTimeFragment : Fragment() {

    private var _binding: FragmentWeeklyScreenTimeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: WeeklyScreenTimeViewModel by viewModels()
    private lateinit var childUid: String

    private var currentDaySummaries: List<DaySummary> = emptyList()

    companion object {
        private const val ARG_CHILD_UID = "childUid"
        fun newInstance(childUid: String): WeeklyScreenTimeFragment {
            return WeeklyScreenTimeFragment().apply {
                arguments = Bundle().apply { putString(ARG_CHILD_UID, childUid) }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWeeklyScreenTimeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        childUid = arguments?.getString(ARG_CHILD_UID) ?: return

        setupChartClickListener()
        observeState()
        viewModel.loadWeeklyStats(childUid)
    }

    private fun setupChartClickListener() {
        binding.barChartWeekly.setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
            override fun onValueSelected(e: com.github.mikephil.charting.data.Entry?, h: Highlight?) {
                val index = e?.x?.toInt() ?: return
                val day = currentDaySummaries.getOrNull(index) ?: return
                navigateToDayDetail(day)
            }

            override fun onNothingSelected() {}
        })
    }

    private fun navigateToDayDetail(day: DaySummary) {
        val fullDayLabel = formatFullDayLabel(day.date)
        val action = com.example.childmonitoring.ui.fragment.parent.ScreenTimeTabFragmentDirections
            .actionScreenTimeTabFragmentToDayDetailFragment(childUid, day.date, fullDayLabel)
        view?.findNavController()?.navigate(action)
    }

    private fun formatFullDayLabel(dateString: String): String {
        return try {
            val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val displayFormat = java.text.SimpleDateFormat("EEEE, MMM d", java.util.Locale.getDefault())
            displayFormat.format(parser.parse(dateString)!!)
        } catch (e: Exception) {
            dateString
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoadingWeekly.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    if (!state.isLoading) {
                        currentDaySummaries = state.stats.days
                        renderChart(state.stats.days.map { it.dayLabel to it.totalMinutes })
                        renderSummary(state.stats)
                    }
                }
            }
        }
    }

    private fun renderChart(data: List<Pair<String, Long>>) {
        val entries = data.mapIndexed { index, (_, minutes) ->
            BarEntry(index.toFloat(), minutes.toFloat())
        }

        val dataSet = BarDataSet(entries, "Minutes").apply {
            color = Color.parseColor("#2196F3")
            valueTextSize = 10f
        }

        binding.barChartWeekly.apply {
            this.data = BarData(dataSet)
            xAxis.valueFormatter = IndexAxisValueFormatter(data.map { it.first })
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            description.isEnabled = false
            legend.isEnabled = false
            setTouchEnabled(true)
            isHighlightPerTapEnabled = true
            animateY(600)
            invalidate()
        }
    }

    private fun renderSummary(stats: com.example.childmonitoring.data.entity.WeeklyStats) {
        val totalHours = stats.totalWeeklyMinutes / 60
        val totalMins = stats.totalWeeklyMinutes % 60
        binding.tvWeeklyTotal.text = "${totalHours}h ${totalMins}m"

        val avgHours = stats.averageDailyMinutes / 60
        val avgMins = stats.averageDailyMinutes % 60
        binding.tvWeeklyAverage.text = "${avgHours}h ${avgMins}m"

        binding.tvMostUsedApp.text = stats.mostUsedAppName ?: "N/A"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}