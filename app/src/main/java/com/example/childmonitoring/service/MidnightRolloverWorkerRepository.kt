package com.example.childmonitoring.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.childmonitoring.data.repository.ScreenTimeRepository
import com.google.firebase.auth.FirebaseAuth

class MidnightRolloverWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val repository = ScreenTimeRepository()

    override suspend fun doWork(): Result {
        val childUid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.failure()
        repository.resetAllDailyLimitBlocks(childUid)
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "midnight_rollover_work"
    }
}