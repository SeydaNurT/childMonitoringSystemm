/*
package com.example.childmonitoring


import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText

class ChatFragment : Fragment(R.layout.fragment_chat) {

    private val viewModel: ChatViewModel by viewModels()
    private lateinit var adapter: ChatAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.chatRecyclerView)
        val messageEditText = view.findViewById<TextInputEditText>(R.id.messageEditText)
        val sendButton = view.findViewById<FloatingActionButton>(R.id.sendButton)

        adapter = ChatAdapter(mutableListOf())

        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        viewModel.loadInitialMessages()


        viewModel.messages.observe(viewLifecycleOwner) { messages ->
            adapter = ChatAdapter(messages)
            recyclerView.adapter = adapter
            recyclerView.scrollToPosition(messages.size - 1)
        }

        sendButton.setOnClickListener {
            val text = messageEditText.text.toString().trim()
            if (text.isNotEmpty()) {
                viewModel.addMessage(
                    ChatMessage(text, "12:05 PM", true)
                )
                messageEditText.text?.clear()
            }
        }
    }
}
 */