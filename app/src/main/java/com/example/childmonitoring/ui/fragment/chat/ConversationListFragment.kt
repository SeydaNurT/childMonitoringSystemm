/*
package com.example.childmonitoring.ui.fragment.chat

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.childmonitoring.databinding.FragmentConversationListBinding
import com.example.childmonitoring.ui.adapter.ConversationListAdapter
import com.example.childmonitoring.ui.viewmodel.ConversationListViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class ConversationListFragment : Fragment() {

    private var _binding: FragmentConversationListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ConversationListViewModel by viewModels()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentConversationListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbarConversations)
        binding.rvConversations.layoutManager = LinearLayoutManager(requireContext())

        val parentUid = auth.currentUser?.uid ?: return

        val adapter = ConversationListAdapter { conversation ->
            val action = ConversationListFragmentDirections
                .actionConversationListFragmentToChatFragment(
                    conversation.parentUid,
                    conversation.childUid,
                    conversation.childName
                )
            findNavController().navigate(action)
        }
        binding.rvConversations.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.conversations.collect { list ->
                    adapter.submitList(list)
                    binding.tvEmptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }

        viewModel.startListening(parentUid)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
*/