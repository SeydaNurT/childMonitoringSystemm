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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private sealed class Row {
    data class MessageRow(val message: ChatMessage) : Row()
    data class DateSeparatorRow(val label: String) : Row()
}

class ChatMessageAdapter(private val currentUid: String) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_SENT = 0
        private const val TYPE_RECEIVED = 1
        private const val TYPE_SYSTEM = 2
        private const val TYPE_DATE = 3
    }

    private var rows: List<Row> = emptyList()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())

    fun submitMessages(messages: List<ChatMessage>) {
        val newRows = mutableListOf<Row>()
        var lastDateLabel: String? = null

        val ascending = messages.sortedBy { it.timestamp?.time ?: 0L }
        val builtAscending = mutableListOf<Row>()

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
                android.util.Log.d(
                    "CHAT_DEBUG",
                    "msg='${row.message.message}', sender=${row.message.senderUid}, currentUid=$currentUid, viewType=${holder.itemViewType}"
                )
                when (holder) {
                    is SentViewHolder -> holder.bind(row.message)
                    is ReceivedViewHolder -> holder.bind(row.message)
                    is SystemViewHolder -> holder.bind(row.message)
                    else -> {}
                }
            }
        }
    }

    override fun getItemCount(): Int = rows.size

    inner class SentViewHolder(val binding: ItemMessageSentBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: ChatMessage) {
            binding.tvMessageText.text = message.message
            binding.tvMessageTime.text = timeFormat.format(message.timestamp ?: Date())
            binding.tvMessageStatus.text = when (message.status) {
                MessageStatus.READ -> "Read"
                MessageStatus.DELIVERED -> "Delivered"
                else -> "Sent"
            }
            val isEmergency = message.messageType == MessageType.EMERGENCY_QUICK ||
                    message.messageType == MessageType.SOS
            binding.bubbleContainer.setCardBackgroundColor(
                if (isEmergency) 0xFFE53935.toInt() else 0xFF2196F3.toInt()
            )
        }
    }

    inner class ReceivedViewHolder(val binding: ItemMessageReceivedBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: ChatMessage) {
            binding.tvMessageText.text = message.message
            binding.tvMessageTime.text = timeFormat.format(message.timestamp ?: Date())
            val isEmergency = message.messageType == MessageType.EMERGENCY_QUICK ||
                    message.messageType == MessageType.SOS
            binding.bubbleContainer.setCardBackgroundColor(
                if (isEmergency) 0xFFFFCDD2.toInt() else 0xFFF1F1F1.toInt()
            )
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