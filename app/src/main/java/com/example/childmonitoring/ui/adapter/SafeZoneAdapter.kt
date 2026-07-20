package com.example.childmonitoring.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.childmonitoring.data.entitity.SafeZone
import com.example.childmonitoring.databinding.ItemSafeZoneBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SafeZoneAdapter(
    private val onItemClick: (SafeZone) -> Unit,
    private val onDeleteClick: (SafeZone) -> Unit,
    private val onToggleEnabled: (SafeZone, Boolean) -> Unit
) : ListAdapter<SafeZone, SafeZoneAdapter.ViewHolder>(DiffCallback()) {

    inner class ViewHolder(val binding: ItemSafeZoneBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSafeZoneBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val zone = getItem(position)

        holder.binding.tvZoneName.text = zone.zoneName
        holder.binding.tvZoneRadius.text = "${zone.radius.toInt()}m radius"

        holder.binding.switchZoneEnabled.setOnCheckedChangeListener(null)
        holder.binding.switchZoneEnabled.isChecked = zone.enabled
        holder.binding.switchZoneEnabled.setOnCheckedChangeListener { _, isChecked ->
            onToggleEnabled(zone, isChecked)
        }


        holder.binding.root.setOnClickListener { onItemClick(zone) }
        holder.binding.btnDeleteZone.setOnClickListener {
            MaterialAlertDialogBuilder(holder.itemView.context)
                .setTitle("Delete Safe Zone") .setMessage("Are you sure you want to delete this safe zone?")
                .setPositiveButton("Delete") { _, _ -> onDeleteClick(zone) }
                    .setNegativeButton("Cancel", null) .show() }
    }

    class DiffCallback : DiffUtil.ItemCallback<SafeZone>() {
        override fun areItemsTheSame(oldItem: SafeZone, newItem: SafeZone) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: SafeZone, newItem: SafeZone) = oldItem == newItem
    }
}