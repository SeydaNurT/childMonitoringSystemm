package com.example.childmonitoring.service

import com.example.childmonitoring.data.entitity.ScreenTimeLimit
import java.util.Calendar

sealed class EnforcementResult {
    object Allowed : EnforcementResult()
    data class BlockedOutsideWindow(val limit: ScreenTimeLimit) : EnforcementResult()
    data class BlockedDailyLimitReached(val limit: ScreenTimeLimit) : EnforcementResult()
}

class TimeLimitEnforcer {

    fun evaluate(
        limit: ScreenTimeLimit,
        usedMinutesToday: Long,
        now: Calendar = Calendar.getInstance()
    ): EnforcementResult {

        if (!limit.isEnabled) return EnforcementResult.Allowed

        if (usedMinutesToday >= limit.dailyLimitMinutes) {
            return EnforcementResult.BlockedDailyLimitReached(limit)
        }

        val nowHour = now.get(Calendar.HOUR_OF_DAY)
        val nowMinute = now.get(Calendar.MINUTE)
        val nowTotalMinutes = nowHour * 60 + nowMinute

        val startTotalMinutes = limit.allowedStartHour * 60 + limit.allowedStartMinute
        val endTotalMinutes = limit.allowedEndHour * 60 + limit.allowedEndMinute

        val withinWindow = if (startTotalMinutes <= endTotalMinutes) {

            nowTotalMinutes in startTotalMinutes until endTotalMinutes
        } else {
            nowTotalMinutes >= startTotalMinutes || nowTotalMinutes < endTotalMinutes
        }

        if (!withinWindow) {
            return EnforcementResult.BlockedOutsideWindow(limit)
        }

        return EnforcementResult.Allowed
    }
}