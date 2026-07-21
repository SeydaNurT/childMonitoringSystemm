package com.example.childmonitoring.util

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

object AppFilterUtils {

    private val DENY_KEYWORDS = listOf(
        "android.systemui",
        "com.android.settings",
        "com.android.permissioncontroller",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.packageinstaller",
        "com.android.inputmethod",
        "com.android.launcher",
        "com.android.bluetooth",
        "com.android.wifi",
        "com.android.providers.downloads",
        "com.android.documentsui",
        "com.android.providers.media",
        "com.android.shell",
        "com.android.printspooler",
        "com.android.server.telecom",
        "com.android.dialer.overlay",
        "com.android.managedprovisioning",
        "com.android.captiveportallogin",
        "com.qualcomm",
        "com.samsung.android.incallui",
        "com.samsung.android.honeyboard",
        "com.sec.android.app.launcher",
        "com.miui.core",
        "com.miui.securitycenter",
        "com.xiaomi.finddevice",
        "com.huawei.systemmanager",
        "com.coloros.",
        "com.vivo.",
        "com.oneplus.security"
    )

    fun isUserApp(context: Context, packageName: String): Boolean {
        val pm = context.packageManager

        val hasLauncherIntent = pm.getLaunchIntentForPackage(packageName) != null
        if (!hasLauncherIntent) return false

        val lowerPackage = packageName.lowercase()
        if (DENY_KEYWORDS.any { lowerPackage.contains(it) }) return false

        return try {
            val appInfo: ApplicationInfo = pm.getApplicationInfo(packageName, 0)
            val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystemApp = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

            if (isSystemApp && !isUpdatedSystemApp) return false

            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
}