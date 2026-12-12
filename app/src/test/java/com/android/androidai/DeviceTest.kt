package com.android.androidai

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceTest {

    @Test
    fun testDeviceFactsCreation() {
        val facts = DeviceFacts(
            name = "Google Pixel 9 Pro",
            chip = "Google Tensor G4",
            android = 35,
            totalRamGb = 16.0,
            freeRamGb = 8.5,
            freeStorageGb = 120.0,
            lowRam = false
        )

        assertEquals("Google Pixel 9 Pro", facts.name)
        assertEquals("Google Tensor G4", facts.chip)
        assertEquals(35, facts.android)
        assertEquals(16.0, facts.totalRamGb, 0.001)
        assertEquals(8.5, facts.freeRamGb, 0.001)
        assertEquals(120.0, facts.freeStorageGb, 0.001)
        assertEquals(false, facts.lowRam)
    }
}
