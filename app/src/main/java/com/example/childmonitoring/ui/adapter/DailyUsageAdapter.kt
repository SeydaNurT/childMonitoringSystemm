package com.example.childmonitoring.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.childmonitoring.data.entitity.DailyAppUsage
import com.example.childmonitoring.databinding.ItemDailyUsageBinding

class DailyUsageAdapter(
    private val onClick: (DailyAppUsage) -> Unit
) : ListAdapter<DailyAppUsage, DailyUsageAdapter.ViewHolder>(DiffCallback()) {

    inner class ViewHolder(val binding: ItemDailyUsageBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDailyUsageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val maxMinutes = getItem(0).usageMinutes.coerceAtLeast(1)

        holder.binding.tvAppName.text = item.appName

        val hours = item.usageMinutes / 60
        val minutes = item.usageMinutes % 60
        holder.binding.tvUsageMinutes.text = if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"

        val progress = ((item.usageMinutes * 100) / maxMinutes).toInt()
        holder.binding.progressAppUsage.progress = progress

        holder.binding.root.setOnClickListener { onClick(item) }
    }

    class DiffCallback : DiffUtil.ItemCallback<DailyAppUsage>() {
        override fun areItemsTheSame(oldItem: DailyAppUsage, newItem: DailyAppUsage) =
            oldItem.packageName == newItem.packageName
        override fun areContentsTheSame(oldItem: DailyAppUsage, newItem: DailyAppUsage) =
            oldItem == newItem
    }
}