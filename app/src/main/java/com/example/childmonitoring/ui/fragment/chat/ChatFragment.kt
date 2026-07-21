package com.example.childmonitoring.ui.fragment.chat

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.childmonitoring.data.entity.MessageType
import com.example.childmonitoring.databinding.FragmentChatBinding
import com.example.childmonitoring.ui.adapter.ChatMessageAdapter
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.example.childmonitoring.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ChatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!

    private val args: ChatFragmentArgs by navArgs()
    private val viewModel: ChatViewModel by viewModels()
    private val auth = FirebaseAuth.getInstance()

    private val quickMessages = listOf(
        "I need help.",
        "Call me.",
        "I am safe.",
        "Come and pick me up."
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbarChat)
        binding.toolbarChat.title = args.otherUserName

        val currentUid = auth.currentUser?.uid ?: return
        val isCurrentUserChild = currentUid == args.childUid

        setupMessageList()

        if (isCurrentUserChild) {
            setupQuickEmergencyChips()
            binding.btnLastLocation.visibility = View.GONE
        } else {
            binding.chipGroupEmergency.visibility = View.GONE
        }

        setupQuickEmergencyChips()
        setupInput()
        setupHeaderActions()
        observeState(currentUid)

        viewModel.initialize(args.parentUid, args.childUid, currentUid, args.otherUserName)
    }

    private lateinit var adapter: ChatMessageAdapter

    private fun setupMessageList() {
        val currentUid = auth.currentUser?.uid ?: return
        adapter = ChatMessageAdapter(currentUid)

        val layoutManager = LinearLayoutManager(requireContext()).apply {
            reverseLayout = true
            stackFromEnd = true
        }
        binding.rvMessages.layoutManager = layoutManager
        binding.rvMessages.adapter = adapter

        binding.rvMessages.addOnScrollListener(object : androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: androidx.recyclerview.widget.RecyclerView, dx: Int, dy: Int) {
                val lm = recyclerView.layoutManager as LinearLayoutManager
                val lastVisible = lm.findLastVisibleItemPosition()
                val totalCount = adapter.itemCount
                if (lastVisible >= totalCount - 3) {
                    viewModel.loadOlderMessages()
                }
            }
        })
    }

    private fun setupQuickEmergencyChips() {
        quickMessages.forEach { text ->
            val chip = Chip(requireContext()).apply {
                this.text = text
                setChipBackgroundColorResource(com.example.childmonitoring.R.color.sos_end)
                setTextColor(android.graphics.Color.WHITE)
                setOnClickListener {
                    viewModel.sendMessage(text, MessageType.EMERGENCY_QUICK)
                }
            }
            binding.chipGroupEmergency.addView(chip)
        }
    }

    private fun setupInput() {
        binding.etMessageInput.doAfterTextChanged { text ->
            viewModel.onInputTextChanged(text?.toString().orEmpty())
        }

        binding.btnSend.setOnClickListener {
            val text = binding.etMessageInput.text?.toString().orEmpty()
            if (text.isNotBlank()) {
                viewModel.sendMessage(text)
                binding.etMessageInput.text?.clear()
            }
        }

        binding.btnSearch.setOnClickListener { toggleSearchBar() }

        binding.etSearch.doAfterTextChanged { text ->
            viewModel.searchByKeyword(text?.toString().orEmpty())
        }

        binding.btnSearchByDate.setOnClickListener { openDatePicker() }
    }

    private fun toggleSearchBar() {
        binding.searchBarContainer.visibility =
            if (binding.searchBarContainer.visibility == View.VISIBLE) {
                viewModel.clearSearch()
                View.GONE
            } else {
                View.VISIBLE
            }
    }

    private fun openDatePicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Search by date")
            .build()

        picker.addOnPositiveButtonClickListener { selection ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = selection
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
            val start = cal.time
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val end = cal.time
            viewModel.searchByDate(start, end)
        }

        picker.show(childFragmentManager, "date_search")
    }

    private fun setupHeaderActions() {
        binding.btnLastLocation.setOnClickListener {
            navigateToChildLocation()
        }
    }

    private fun navigateToChildLocation() {
        val action = ChatFragmentDirections
            .actionChatFragmentToParentShowLocationFragment(args.childUid)
        findNavController().navigate(action)
    }

   /* private fun openLastKnownLocationOnMap() {
        val childUidToQuery = if (auth.currentUser?.uid == args.parentUid) args.childUid else args.childUid
        FirebaseDatabase.getInstance().getReference("children")
            .child(childUidToQuery).child("location")
            .get()
            .addOnSuccessListener { snapshot ->
                val lat = snapshot.child("lat").getValue(Double::class.java)
                val lng = snapshot.child("lng").getValue(Double::class.java)
                if (lat != null && lng != null) {
                    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${args.otherUserName})")
                    val intent = Intent(Intent.ACTION_VIEW, uri)
                    if (intent.resolveActivity(requireContext().packageManager) != null) {
                        startActivity(intent)
                    }
                }
            }
    }  */

    private fun observeState(currentUid: String) {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.messages.collect { messages ->
                        adapter.submitMessages(messages)
                    }
                }
                launch {
                    viewModel.searchResults.collect { results ->
                        if (results != null) {
                            adapter.submitMessages(results)
                        } else {
                            adapter.submitMessages(viewModel.messages.value)
                        }
                    }
                }
                launch {
                    viewModel.otherPresence.collect { presence ->
                        binding.tvBattery.text = if (presence.batteryLevel >= 0) {
                            "Battery ${presence.batteryLevel}%${if (presence.batteryCharging) " ⚡" else ""}"
                        } else {
                            "Battery unknown"
                        }

                        binding.tvOnlineStatus.text = when {
                            presence.online -> "Online"
                            presence.lastSeen > 0 -> "Last seen ${timeFormat.format(Date(presence.lastSeen))}"
                            else -> "Offline"
                        }
                    }
                }
                launch {
                    viewModel.otherTyping.collect { isTyping ->
                        binding.tvTypingIndicator.visibility = if (isTyping) View.VISIBLE else View.GONE
                        binding.tvTypingIndicator.text = "${args.otherUserName} is typing..."
                    }
                }
                launch {
                    viewModel.isLoadingOlder.collect { isLoading ->
                        binding.progressLoadingOlder.visibility = if (isLoading) View.VISIBLE else View.GONE
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onScreenVisible()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onScreenHidden()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}