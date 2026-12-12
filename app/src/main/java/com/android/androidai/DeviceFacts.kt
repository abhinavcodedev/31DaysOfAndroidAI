package com.android.androidai

data class DeviceFacts(
    val name: String,
    val chip: String,
    val android: Int,
    val totalRamGb: Double,
    val freeRamGb: Double,
    val freeStorageGb: Double,
    val lowRam: Boolean,
)
