package com.example.childmonitoring.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.childmonitoring.data.entity.ChatMessage
import com.example.childmonitoring.data.entity.MessageStatus
import com.example.childmonitoring.data.entity.MessageType
import com.example.childmonitoring.databinding.ItemDateSeparatorBinding
import com.example.childmonitoring.databinding.ItemMessageReceivedBinding
import com.example.childmonitoring.databinding.ItemMessageSentBinding
import com.example.childmonitoring.databinding.ItemMessageSystemBinding
import com.example.childmonitoring.ui.fragment.profile.AvatarProvider
import com.example.childmonitoring.ui.viewmodel.AvatarInfo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private sealed class Row {
    data class MessageRow(val message: ChatMessage) : Row()
    data class DateSeparatorRow(val label: String) : Row()
}

class ChatMessageAdapter(
    private val currentUid: String,
    private val isChildTheme: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_SENT = 0
        private const val TYPE_RECEIVED = 1
        private const val TYPE_SYSTEM = 2
        private const val TYPE_DATE = 3
        private const val NEW_MESSAGE_FADE_MS = 180L
    }

    private var rows: List<Row> = emptyList()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())

    private var currentUserAvatar: AvatarInfo? = null
    private var otherUserAvatar: AvatarInfo? = null

    private var lastAnimatedMessageId: String? = null

    fun submitMessages(messages: List<ChatMessage>) {
        var lastDateLabel: String? = null
        val builtAscending = mutableListOf<Row>()

        val ascending = messages.sortedBy { it.timestamp?.time ?: 0L }
        ascending.forEach { msg ->
            val label = dateLabelFor(msg.timestamp)
            if (label != lastDateLabel) {
                builtAscending.add(Row.DateSeparatorRow(label))
                lastDateLabel = label
            }
            builtAscending.add(Row.MessageRow(msg))
        }

        rows = builtAscending.reversed()
        notifyDataSetChanged()
    }

    fun updateAvatars(current: AvatarInfo?, other: AvatarInfo?) {
        currentUserAvatar = current
        otherUserAvatar = other
        notifyDataSetChanged()
    }

    private fun dateLabelFor(date: Date?): String {
        if (date == null) return "Unknown date"
        val today = Calendar.getInstance()
        val target = Calendar.getInstance().apply { time = date }

        return when {
            isSameDay(today, target) -> "Today"
            isSameDay(yesterday(today), target) -> "Yesterday"
            else -> dateFormat.format(date)
        }
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
                a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    private fun yesterday(cal: Calendar): Calendar {
        return (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    }

    override fun getItemViewType(position: Int): Int {
        return when (val row = rows[position]) {
            is Row.DateSeparatorRow -> TYPE_DATE
            is Row.MessageRow -> when {
                row.message.messageType == MessageType.SYSTEM -> TYPE_SYSTEM
                row.message.senderUid == currentUid -> TYPE_SENT
                else -> TYPE_RECEIVED
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_SENT -> SentViewHolder(ItemMessageSentBinding.inflate(inflater, parent, false))
            TYPE_RECEIVED -> ReceivedViewHolder(ItemMessageReceivedBinding.inflate(inflater, parent, false))
            TYPE_SYSTEM -> SystemViewHolder(ItemMessageSystemBinding.inflate(inflater, parent, false))
            else -> DateViewHolder(ItemDateSeparatorBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.DateSeparatorRow -> (holder as DateViewHolder).bind(row.label)
            is Row.MessageRow -> {
                when (holder) {
                    is SentViewHolder -> holder.bind(row.message, currentUserAvatar)
                    is ReceivedViewHolder -> holder.bind(row.message, otherUserAvatar)
                    is SystemViewHolder -> holder.bind(row.message)
                    else -> {}
                }
                maybeAnimateNewMessage(holder.itemView, position, row.message.messageId)
            }
        }
    }

    private fun maybeAnimateNewMessage(itemView: android.view.View, position: Int, messageId: String) {
        if (position == 0 && messageId != lastAnimatedMessageId) {
            lastAnimatedMessageId = messageId
            itemView.alpha = 0f
            itemView.animate().alpha(1f).setDuration(NEW_MESSAGE_FADE_MS).start()
        }
    }

    override fun getItemCount(): Int = rows.size

    inner class SentViewHolder(val binding: ItemMessageSentBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: ChatMessage, avatar: AvatarInfo?) {
            binding.tvMessageText.text = message.message
            binding.tvMessageTime.text = timeFormat.format(message.timestamp ?: Date())

            AvatarProvider.loadInto(binding.imgAvatar, avatar?.photoUrl, avatar?.avatarId)

            val isEmergency = message.messageType == MessageType.EMERGENCY_QUICK ||
                    message.messageType == MessageType.SOS

            val bubbleColor = when {
                isEmergency -> 0xFFE53935.toInt()
                isChildTheme -> 0xFF7B5FEA.toInt()
                else -> 0xFF2F6FED.toInt()
            }
            binding.bubbleContainer.setCardBackgroundColor(bubbleColor)
            bindStatusIcons(message.status)
        }

        private fun bindStatusIcons(status: String) {
            val readColor = if (isChildTheme) 0xFF4CE0FF.toInt() else 0xFF9BE7FF.toInt()
            when (status) {
                MessageStatus.SENT -> {
                    binding.imgCheckOne.visibility = android.view.View.VISIBLE
                    binding.imgCheckTwo.visibility = android.view.View.GONE
                    binding.imgCheckOne.setColorFilter(0xFFCFD8FF.toInt())
                }
                MessageStatus.DELIVERED -> {
                    binding.imgCheckOne.visibility = android.view.View.VISIBLE
                    binding.imgCheckTwo.visibility = android.view.View.VISIBLE
                    binding.imgCheckOne.setColorFilter(0xFFCFD8FF.toInt())
                    binding.imgCheckTwo.setColorFilter(0xFFCFD8FF.toInt())
                }
                MessageStatus.READ -> {
                    binding.imgCheckOne.visibility = android.view.View.VISIBLE
                    binding.imgCheckTwo.visibility = android.view.View.VISIBLE
                    binding.imgCheckOne.setColorFilter(readColor)
                    binding.imgCheckTwo.setColorFilter(readColor)
                }
            }
        }
    }

    inner class ReceivedViewHolder(val binding: ItemMessageReceivedBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: ChatMessage, avatar: AvatarInfo?) {
            binding.tvMessageText.text = message.message
            binding.tvMessageTime.text = timeFormat.format(message.timestamp ?: Date())

            AvatarProvider.loadInto(binding.imgAvatar, avatar?.photoUrl, avatar?.avatarId)

            val isEmergency = message.messageType == MessageType.EMERGENCY_QUICK ||
                    message.messageType == MessageType.SOS

            val bubbleColor = when {
                isEmergency -> 0xFFFFCDD2.toInt()
                isChildTheme -> 0xFFFFFFFF.toInt()
                else -> 0xFFF0F2F7.toInt()
            }
            binding.bubbleContainer.setCardBackgroundColor(bubbleColor)
        }
    }

    inner class SystemViewHolder(val binding: ItemMessageSystemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: ChatMessage) {
            binding.tvSystemMessage.text = message.message
        }
    }

    inner class DateViewHolder(val binding: ItemDateSeparatorBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(label: String) {
            binding.tvDateLabel.text = label
        }
    }
}