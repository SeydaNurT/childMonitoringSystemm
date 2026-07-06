package com.example.childmonitoring.ui.viewmodel

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.database.*

class ParentDashboardViewModel : ViewModel() {

    private val database = FirebaseDatabase.getInstance()
    private val _childLocation = MutableLiveData<Pair<Double, Double>>()
    val childLocation: LiveData<Pair<Double, Double>> get() = _childLocation


    fun observeChildLocation(childUid: String) {
        database.getReference("children").child(childUid).child("location")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val lat = snapshot.child("lat").getValue(Double::class.java)
                    val lng = snapshot.child("lng").getValue(Double::class.java)
                    if (lat != null && lng != null) {
                        _childLocation.value = Pair(lat, lng)
                    }
                }


                override fun onCancelled(error: DatabaseError) {
                        Log.e("PARENT_LOCATION", error.message)
                }
            })
    }

}