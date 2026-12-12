package com.android.androidai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs

fun readDeviceFacts(context: Context): DeviceFacts {
    val am = context.getSystemService(ActivityManager::class.java)
    val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    val gb = 1_000_000_000.0
    val chip = if (Build.VERSION.SDK_INT >= 31) "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}" else "Unknown"

    return DeviceFacts(
        name = "${Build.MANUFACTURER} ${Build.MODEL}",
        chip = chip,
        android = Build.VERSION.SDK_INT,
        totalRamGb = mem.totalMem / gb,
        freeRamGb = mem.availMem / gb,
        freeStorageGb = StatFs(context.filesDir.path).availableBytes / gb,
        lowRam = am.isLowRamDevice,
    )
}
