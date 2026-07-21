/*
package com.example.childmonitoring.ui.adapter


import android.os.Parcel
import android.os.Parcelable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class ChatMessage(
    val text: String,
    val timestamp: String,
    val isSent: Boolean
)
class ChatAdapter (
    private val messages: List<ChatMessage>
): RecyclerView.Adapter<ChatAdapter.ChatViewHolder>(){

    inner class ChatViewHolder(itemView : View) : RecyclerView.ViewHolder(itemView), Parcelable {
        val messageText : TextView = itemView.findViewById(R.id.messageText)
        val messageTime : TextView = itemView.findViewById(R.id.messageTime)
        val avatar : ImageView = itemView.findViewById(R.id.avatar)



        override fun writeToParcel(parcel: Parcel, flags: Int) {

        }

        override fun describeContents(): Int {
            return 0
        }

        companion object CREATOR : Parcelable.Creator<ChatViewHolder> {
            override fun createFromParcel(parcel: Parcel): ChatViewHolder {
                return ChatViewHolder(parcel)
            }

            override fun newArray(size: Int): Array<ChatViewHolder?> {
                return arrayOfNulls(size)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_message , parent , false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val message = messages[position]
        holder.messageText.text = message.text
        holder.messageTime.text = message.timestamp

        if(message.isSent){
            holder.avatar.visibility = View.GONE
            holder.messageText.setBackgroundResource(R.drawable.bg_input_container)
        }else{
            holder.avatar.visibility = View.VISIBLE
            holder.messageText.setBackgroundResource(R.drawable.bg_message_gradient)
        }

    }

    override fun getItemCount(): Int = messages.size

}
*/