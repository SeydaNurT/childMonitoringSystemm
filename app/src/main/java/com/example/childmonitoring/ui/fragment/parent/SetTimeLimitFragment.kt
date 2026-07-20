package com.example.childmonitoring.ui.fragment.parent

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.childmonitoring.databinding.FragmentSetTimeLimitBinding
import com.example.childmonitoring.ui.viewmodel.SaveResult
import com.example.childmonitoring.ui.viewmodel.SetLimitViewModel
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat

class SetTimeLimitFragment : Fragment() {

    private var _binding: FragmentSetTimeLimitBinding? = null
    private val binding get() = _binding!!

    private val args: SetTimeLimitFragmentArgs by navArgs()
    private val viewModel: SetLimitViewModel by viewModels()

    private var startHour = 9
    private var startMinute = 0
    private var endHour = 20
    private var endMinute = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSetTimeLimitBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvAppNameLabel.text = args.appName
        updateTimeButtons()

        binding.btnStartTime.setOnClickListener { showTimePicker(isStart = true) }
        binding.btnEndTime.setOnClickListener { showTimePicker(isStart = false) }
        binding.btnSaveLimit.setOnClickListener { onSaveClicked() }

        observeViewModel()
        viewModel.loadLimit(args.childUid, args.packageName)
    }

    private fun observeViewModel() {
        viewModel.limit.observe(viewLifecycleOwner) { limit ->
            limit?.let {
                binding.etLimitMinutes.setText(it.dailyLimitMinutes.toString())
            }
        }

        viewModel.timeRange.observe(viewLifecycleOwner) { range ->
            range?.let {
                startHour = it.startHour
                startMinute = it.startMinute
                endHour = it.endHour
                endMinute = it.endMinute
                updateTimeButtons()
            }
        }

        viewModel.saveResult.observe(viewLifecycleOwner) { result ->
            when (result) {
                is SaveResult.Success -> {
                    Toast.makeText(context, "Limit saved!", Toast.LENGTH_SHORT).show()
                    viewModel.resetSaveResult()
                    findNavController().popBackStack()
                }
                is SaveResult.Error -> {
                    binding.tvErrorMessage.text = result.message
                    binding.tvErrorMessage.visibility = View.VISIBLE
                }
                is SaveResult.Idle -> {
                    binding.tvErrorMessage.visibility = View.GONE
                }
            }
        }
    }

    private fun showTimePicker(isStart: Boolean) {
        val currentHour = if (isStart) startHour else endHour
        val currentMinute = if (isStart) startMinute else endMinute

        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(currentHour)
            .setMinute(currentMinute)
            .setTitleText(if (isStart) "Select start time" else "Select end time")
            .build()

        picker.addOnPositiveButtonClickListener {
            if (isStart) {
                startHour = picker.hour
                startMinute = picker.minute
            } else {
                endHour = picker.hour
                endMinute = picker.minute
            }
            updateTimeButtons()
        }

        picker.show(childFragmentManager, "time_picker")
    }

    private fun updateTimeButtons() {
        binding.btnStartTime.text = formatTime(startHour, startMinute)
        binding.btnEndTime.text = formatTime(endHour, endMinute)
    }

    private fun formatTime(hour: Int, minute: Int): String {
        return String.format("%02d:%02d", hour, minute)
    }

    private fun onSaveClicked() {
        val minutes = binding.etLimitMinutes.text.toString().toLongOrNull()

        viewModel.save(
            childUid = args.childUid,
            packageName = args.packageName,
            appName = args.appName,
            dailyLimitMinutes = minutes,
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}