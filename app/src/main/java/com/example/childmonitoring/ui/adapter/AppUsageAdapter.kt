package com.example.childmonitoring.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.childmonitoring.data.entitity.AppUsageInfo
import com.example.childmonitoring.databinding.ItemAppUsageBinding

class AppUsageAdapter(
    private val items: List<AppUsageInfo>,
    private val onClick: (AppUsageInfo) -> Unit
) : RecyclerView.Adapter<AppUsageAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAppUsageBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAppUsageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvAppName.text = item.appName
        holder.binding.tvUsageMinutes.text = "${item.usageMinutesToday} min"
        holder.binding.root.setOnClickListener { onClick(item) }
    }

    override fun getItemCount() = items.size
}