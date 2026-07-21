package com.example.childmonitoring.service

import com.example.childmonitoring.data.entity.AlertType
import com.example.childmonitoring.data.entity.SafeZone
import com.example.childmonitoring.data.entity.SafeZoneAlert
import com.example.childmonitoring.data.entity.SafeZoneAlertType
import com.example.childmonitoring.data.entity.ZoneState
import com.example.childmonitoring.data.entity.ZoneTransition
import com.example.childmonitoring.data.repository.SafeZoneRepository
import com.example.childmonitoring.ui.fragment.child.ChildLocationMonitor
import com.example.childmonitoring.ui.fragment.child.ZoneEvaluation
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SafeZoneMonitor(
    private val childUid: String,
    private val repository: SafeZoneRepository = SafeZoneRepository()
) {

    private val evaluator = ChildLocationMonitor()
    private val realtimeDb = FirebaseDatabase.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val transitionMutex = Mutex()

    private var zonesRegistration: ListenerRegistration? = null
    private var locationListener: ValueEventListener? = null

    @Volatile private var activeZones: List<SafeZone> = emptyList()
    @Volatile private var cachedParentUid: String? = null

    fun start() {
        scope.launch {
            cachedParentUid = repository.getParentUidForChild(childUid)
        }

        zonesRegistration = repository.listenZonesForMonitoring(childUid) { zones ->
            activeZones = zones
        }

        val locationRef = realtimeDb.getReference("children").child(childUid).child("location")

        locationListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lat = snapshot.child("lat").getValue(Double::class.java) ?: return
                val lng = snapshot.child("lng").getValue(Double::class.java) ?: return

                val zonesSnapshot = activeZones
                if (zonesSnapshot.isEmpty()) return

                scope.launch {
                    processLocationUpdate(lat, lng, zonesSnapshot)
                }
            }

            override fun onCancelled(error: DatabaseError) {

            }
        }

        locationListener?.let { locationRef.addValueEventListener(it) }
    }

    private suspend fun processLocationUpdate(lat: Double, lng: Double, zones: List<SafeZone>) {
        zones.forEach { zone ->
            transitionMutex.withLock {
                handleZone(zone, lat, lng)
            }
        }
    }

    private suspend fun handleZone(zone: SafeZone, lat: Double, lng: Double) {
        when (val result = evaluator.evaluate(lat, lng, zone)) {

            is ZoneEvaluation.Baseline -> {
                val state = if (result.isInside) ZoneState.INSIDE else ZoneState.OUTSIDE
                repository.saveLastState(childUid, zone.id, state, transition = null)
            }

            is ZoneEvaluation.Exited -> {
                repository.saveLastState(childUid, zone.id, ZoneState.OUTSIDE, ZoneTransition.EXITED)
                sendAlert(zone, result.latitude, result.longitude, isExit = true)
            }

            is ZoneEvaluation.Entered -> {
                repository.saveLastState(childUid, zone.id, ZoneState.INSIDE, ZoneTransition.ENTERED)
                sendAlert(zone, result.latitude, result.longitude, isExit = false)
            }

            ZoneEvaluation.NoChange -> { /* inside->inside or outside->outside: do nothing */ }
        }
    }

    private suspend fun sendAlert(zone: SafeZone, lat: Double, lng: Double, isExit: Boolean) {
        val parentUid = cachedParentUid ?: repository.getParentUidForChild(childUid) ?: return
        cachedParentUid = parentUid

        val alert = SafeZoneAlert(
            type = if (isExit) SafeZoneAlertType.SAFE_ZONE_EXIT else SafeZoneAlertType.SAFE_ZONE_ENTER,
            childUid = childUid,
            zoneId = zone.id,
            zoneName = zone.zoneName,
            latitude = lat,
            longitude = lng,
            timestamp = System.currentTimeMillis(),
            isRead = false
        )
        repository.createAlert(parentUid, alert)
    }

    fun stop() {
        zonesRegistration?.remove()
        locationListener?.let {
            realtimeDb.getReference("children").child(childUid).child("location")
                .removeEventListener(it)
        }
        scope.cancel()
    }
}