package com.example.childmonitoring.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.childmonitoring.data.entity.AlertType
import com.example.childmonitoring.data.entity.SafeZoneAlert
import com.example.childmonitoring.data.entity.SafeZoneAlertType
import com.example.childmonitoring.databinding.ItemSafeZoneAlertBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SafeZoneAlertAdapter(
    private val onItemClick: (SafeZoneAlert) -> Unit
) : ListAdapter<SafeZoneAlert, SafeZoneAlertAdapter.ViewHolder>(DiffCallback()) {

    private val dateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

    inner class ViewHolder(val binding: ItemSafeZoneAlertBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSafeZoneAlertBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val alert = getItem(position)

        val title = when (alert.type) {
            SafeZoneAlertType.SAFE_ZONE_EXIT -> "Left ${alert.zoneName}"
            else -> alert.zoneName
        }

        holder.binding.tvAlertTitle.text = title
        holder.binding.tvAlertTime.text = dateFormat.format(Date(alert.timestamp))
        holder.binding.root.alpha = if (alert.isRead) 0.6f else 1.0f

        holder.binding.root.setOnClickListener { onItemClick(alert) }
    }

    class DiffCallback : DiffUtil.ItemCallback<SafeZoneAlert>() {
        override fun areItemsTheSame(oldItem: SafeZoneAlert, newItem: SafeZoneAlert) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: SafeZoneAlert, newItem: SafeZoneAlert) = oldItem == newItem
    }
}