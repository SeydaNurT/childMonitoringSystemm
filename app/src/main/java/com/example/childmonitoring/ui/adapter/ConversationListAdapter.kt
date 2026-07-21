package com.example.childmonitoring.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.childmonitoring.data.entity.ChatConversation
import com.example.childmonitoring.databinding.ItemConversationBinding
import java.text.SimpleDateFormat
import java.util.Locale

class ConversationListAdapter(
    private val onClick: (ChatConversation) -> Unit
) : ListAdapter<ChatConversation, ConversationListAdapter.ViewHolder>(DiffCallback()) {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    inner class ViewHolder(val binding: ItemConversationBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemConversationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)

        holder.binding.tvChildName.text = item.childName
        holder.binding.tvLastMessage.text = item.lastMessage
        holder.binding.tvLastMessageTime.text = item.lastMessageTime?.let { timeFormat.format(it) } ?: ""

        val unread = item.unreadCountParent
        holder.binding.tvUnreadBadge.visibility = if (unread > 0) View.VISIBLE else View.GONE
        holder.binding.tvUnreadBadge.text = if (unread > 99) "99+" else unread.toString()

        holder.binding.root.setOnClickListener { onClick(item) }
    }

    class DiffCallback : DiffUtil.ItemCallback<ChatConversation>() {
        override fun areItemsTheSame(oldItem: ChatConversation, newItem: ChatConversation) =
            oldItem.chatId == newItem.chatId
        override fun areContentsTheSame(oldItem: ChatConversation, newItem: ChatConversation) =
            oldItem == newItem
    }
}