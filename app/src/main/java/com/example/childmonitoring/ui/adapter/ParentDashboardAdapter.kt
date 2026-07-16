package com.example.childmonitoring.ui.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.childmonitoring.data.entitity.DashboardItem
import com.example.childmonitoring.databinding.CardViewBinding

class ParentDashboardAdapter(
    private val itemList : List<DashboardItem>,
    private val onClick : (DashboardItem) -> Unit
) :RecyclerView.Adapter<ParentDashboardAdapter.CardviewHolder>() {

    inner class CardviewHolder(val binding: CardViewBinding)
        : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardviewHolder {
        val binding = CardViewBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CardviewHolder(binding)
    }


    override fun onBindViewHolder(holder: CardviewHolder, position: Int) {
        val item = itemList[position]

        holder.binding.imageView4.setImageResource(item.icon)
        holder.binding.tvCardTitle.text = item.title
        holder.binding.tvCardDesc.text = item.description

        holder.binding.cardview.setOnClickListener{
            onClick(item)
        }
        holder.binding.cardview.setOnClickListener {
            android.util.Log.d("CARD_CLICK", "Clicked: ${item.type}")
            onClick(item)
        }

    }

    override fun getItemCount(): Int {
        return itemList.size
    }
}