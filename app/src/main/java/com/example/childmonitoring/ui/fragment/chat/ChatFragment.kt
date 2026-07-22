package com.example.childmonitoring.ui.fragment.chat

import android.animation.ObjectAnimator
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
import com.example.childmonitoring.R
import com.example.childmonitoring.data.entity.MessageType
import com.example.childmonitoring.databinding.FragmentChatBinding
import com.example.childmonitoring.ui.adapter.ChatMessageAdapter
import com.example.childmonitoring.ui.fragment.profile.AvatarProvider
import com.example.childmonitoring.ui.viewmodel.ChatViewModel
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.combine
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

    private lateinit var adapter: ChatMessageAdapter
    private var dotAnimators: List<ObjectAnimator> = emptyList()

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
        binding.toolbarChat.title = ""

        val currentUid = auth.currentUser?.uid ?: return
        val isCurrentUserChild = currentUid == args.childUid

        setupMessageList()

        if (isCurrentUserChild) {
            setupQuickEmergencyChips()
            binding.btnLastLocation.visibility = View.GONE
        } else {
            binding.chipGroupEmergency.visibility = View.GONE
        }

        setupInput()
        setupHeaderActions()
        observeState(currentUid)

        viewModel.initialize(args.parentUid, args.childUid, currentUid, args.otherUserName)
    }

    private fun setupMessageList() {
        val currentUid = auth.currentUser?.uid ?: return
        val isChildTheme = currentUid == args.childUid
        adapter = ChatMessageAdapter(currentUid, isChildTheme)

        val layoutManager = LinearLayoutManager(requireContext()).apply {
            reverseLayout = true
            stackFromEnd = true
        }
        binding.rvMessages.layoutManager = layoutManager
        binding.rvMessages.adapter = adapter

        binding.rvMessages.addOnScrollListener(object : androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: androidx.recyclerview.widget.RecyclerView, dx: Int, dy: Int) {
                val lm = recyclerView.layoutManager as LinearLayoutManager
                if (lm.findLastVisibleItemPosition() >= adapter.itemCount - 3) {
                    viewModel.loadOlderMessages()
                }
            }
        })

        applyChatBackground(isChildTheme)
    }

    private fun applyChatBackground(isChildTheme: Boolean) {
        if (isChildTheme) {
            binding.root.setBackgroundResource(R.drawable.bg_gradient_child_dashboard)
            binding.toolbarChat.setBackgroundColor(
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.chat_child_sent_bubble)
            )
        } else {
            binding.root.setBackgroundColor(
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.chat_parent_background)
            )
            binding.toolbarChat.setBackgroundColor(
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.buttonOther)
            )
        }
    }

    private fun setupQuickEmergencyChips() {
        quickMessages.forEach { text ->
            val chip = Chip(requireContext()).apply {
                this.text = text
                setChipBackgroundColorResource(R.color.sos_end)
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

    private fun observeState(currentUid: String) {

        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    viewModel.otherPresence.collect { presence ->
                        val onlineText = when {
                            presence.online -> "Online"
                            presence.lastSeen > 0 -> "Last seen ${timeFormat.format(Date(presence.lastSeen))}"
                            else -> "Offline"
                        }
                        val batteryText = if (presence.batteryLevel >= 0) {
                            "Battery ${presence.batteryLevel}%${if (presence.batteryCharging) " ⚡" else ""}"
                        } else {
                            ""
                        }
                        binding.tvOnlineStatus.text = if (batteryText.isNotEmpty()) {
                            "$onlineText · $batteryText"
                        } else {
                            onlineText
                        }
                    }
                }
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
                    viewModel.otherUserDisplayName.collect { name ->
                        if (name.isNotEmpty()) binding.tvToolbarName.text = name
                    }
                }

                launch {
                    viewModel.otherUserAvatar.collect { avatar ->
                        avatar?.let {
                            AvatarProvider.loadInto(binding.imgToolbarAvatar, it.photoUrl, it.avatarId)
                        }
                    }
                }

                launch {
                    combine(viewModel.currentUserAvatar, viewModel.otherUserAvatar) { current, other ->
                        current to other
                    }.collect { (current, other) ->
                        if (current != null || other != null) {
                            adapter.updateAvatars(current, other)
                        }
                    }
                }

                launch {
                    viewModel.otherTyping.collect { isTyping ->
                        binding.typingIndicatorContainer.visibility = if (isTyping) View.VISIBLE else View.GONE
                        if (isTyping) startTypingDotsAnimation() else stopTypingDotsAnimation()
                    }
                }
            }
        }
    }

    private fun startTypingDotsAnimation() {
        if (dotAnimators.isNotEmpty()) return

        val dots = listOf(binding.dotOne, binding.dotTwo, binding.dotThree)
        dotAnimators = dots.mapIndexed { index, dot ->
            ObjectAnimator.ofFloat(dot, View.TRANSLATION_Y, 0f, -6f, 0f).apply {
                duration = 600
                startDelay = index * 150L
                repeatCount = ObjectAnimator.INFINITE
                start()
            }
        }
    }

    private fun stopTypingDotsAnimation() {
        dotAnimators.forEach { it.cancel() }
        dotAnimators = emptyList()
        listOf(binding.dotOne, binding.dotTwo, binding.dotThree).forEach { it.translationY = 0f }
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
        stopTypingDotsAnimation()
        _binding = null
    }
}