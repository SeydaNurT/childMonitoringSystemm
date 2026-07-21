package com.example.childmonitoring.util

import android.content.Context
import android.content.IntentFilter
import android.os.BatteryManager

data class BatteryInfo(val level: Int, val isCharging: Boolean)

object BatteryUtils {
    fun getBatteryInfo(context: Context): BatteryInfo {
        val intent = context.registerReceiver(
            null, IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)
        )
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percentage = if (level >= 0 && scale > 0) (level * 100 / scale) else -1

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        return BatteryInfo(percentage, isCharging)
    }
}