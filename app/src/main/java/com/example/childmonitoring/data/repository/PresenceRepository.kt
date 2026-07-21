package com.example.childmonitoring.data.repository

import com.example.childmonitoring.data.entity.Presence
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener

class PresenceRepository {

    private val db = FirebaseDatabase.getInstance()
    private fun presenceRef(uid: String) = db.getReference("presence").child(uid)
    private fun typingRef(chatId: String, uid: String) =
        db.getReference("chatTyping").child(chatId).child(uid)

    fun goOnline(uid: String) {
        val ref = presenceRef(uid)
        ref.child("online").setValue(true)
        ref.child("lastSeen").setValue(ServerValue.TIMESTAMP)
        ref.child("online").onDisconnect().setValue(false)
        ref.child("lastSeen").onDisconnect().setValue(ServerValue.TIMESTAMP)
    }

    fun goOffline(uid: String) {
        presenceRef(uid).child("online").setValue(false)
        presenceRef(uid).child("lastSeen").setValue(ServerValue.TIMESTAMP)
    }

    fun updateBattery(uid: String, level: Int, charging: Boolean) {
        presenceRef(uid).child("batteryLevel").setValue(level)
        presenceRef(uid).child("batteryCharging").setValue(charging)
    }

    fun setActiveChat(uid: String, chatId: String?) {
        if (chatId == null) {
            presenceRef(uid).child("activeChatId").removeValue()
        } else {
            presenceRef(uid).child("activeChatId").setValue(chatId)
        }
    }

    fun listenPresence(uid: String, onUpdate: (Presence) -> Unit): ValueEventListener {
        val ref = presenceRef(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val presence = Presence(
                    online = snapshot.child("online").getValue(Boolean::class.java) ?: false,
                    lastSeen = snapshot.child("lastSeen").getValue(Long::class.java) ?: 0L,
                    batteryLevel = snapshot.child("batteryLevel").getValue(Int::class.java) ?: -1,
                    batteryCharging = snapshot.child("batteryCharging").getValue(Boolean::class.java) ?: false,
                    activeChatId = snapshot.child("activeChatId").getValue(String::class.java)
                )
                onUpdate(presence)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        return listener
    }

    fun removePresenceListener(uid: String, listener: ValueEventListener) {
        presenceRef(uid).removeEventListener(listener)
    }

    fun setTyping(chatId: String, uid: String, isTyping: Boolean) {
        val ref = typingRef(chatId, uid)
        if (isTyping) {
            ref.setValue(true)
            ref.onDisconnect().removeValue()
        } else {
            ref.removeValue()
        }
    }

    fun listenTyping(chatId: String, otherUid: String, onTypingChanged: (Boolean) -> Unit): ValueEventListener {
        val ref = typingRef(chatId, otherUid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onTypingChanged(snapshot.getValue(Boolean::class.java) ?: false)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        return listener
    }

    fun removeTypingListener(chatId: String, otherUid: String, listener: ValueEventListener) {
        typingRef(chatId, otherUid).removeEventListener(listener)
    }
}