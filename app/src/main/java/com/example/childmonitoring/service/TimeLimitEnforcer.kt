package com.example.childmonitoring.service

import com.example.childmonitoring.data.entitity.ScreenTimeLimit
import com.example.childmonitoring.data.entitity.TimeRange
import com.example.childmonitoring.data.repository.ScreenTimeRepository
import java.util.Calendar

sealed class EnforcementResult {
    object Allowed : EnforcementResult()
    data class BlockedOutsideWindow(val range: TimeRange) : EnforcementResult()
    data class BlockedDailyLimitReached(val limit: ScreenTimeLimit) : EnforcementResult()
}

class TimeLimitEnforcer(private val repository: ScreenTimeRepository = ScreenTimeRepository()) {

    fun evaluate(
        limit: ScreenTimeLimit?,
        timeRange: TimeRange?,
        usedMinutesToday: Long,
        now: Calendar = Calendar.getInstance()
    ): EnforcementResult {

        if (limit != null && limit.isEnabled && usedMinutesToday >= limit.dailyLimitMinutes) {
            return EnforcementResult.BlockedDailyLimitReached(limit)
        }
        if (timeRange != null && !repository.isWithinAllowedRange(timeRange, now)) {
            return EnforcementResult.BlockedOutsideWindow(timeRange)
        }

        if (timeRange != null && repository.isWithinBlockedRange(timeRange, now)) {
            return EnforcementResult.BlockedOutsideWindow(timeRange)
        }

        return EnforcementResult.Allowed
    }
}