package com.example.childmonitoring.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.childmonitoring.databinding.ItemAvatarBinding
import com.example.childmonitoring.ui.fragment.profile.AvatarProvider

class AvatarAdapter(
    private val avatarIds: List<String>,
    private val onClick: (String) -> Unit
) : RecyclerView.Adapter<AvatarAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAvatarBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAvatarBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val avatarId = avatarIds[position]
        holder.binding.imgAvatarOption.setImageResource(AvatarProvider.resourceIdFor(avatarId))
        holder.binding.root.setOnClickListener { onClick(avatarId) }
    }

    override fun getItemCount() = avatarIds.size
}