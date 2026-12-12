package com.android.androidai

import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogueTest {

    @Test
    fun testCatalogueContainsExpectedModels() {
        assertEquals(4, catalogue.size)
        assertEquals("FunctionGemma 270M", catalogue[0].name)
        assertEquals("Gemma 3 1B", catalogue[1].name)
        assertEquals("Gemma 4 E2B", catalogue[2].name)
        assertEquals("Gemma 4 E4B", catalogue[3].name)
    }

    @Test
    fun testFitOfCalculations() {
        val flagshipDevice = DeviceFacts(
            name = "Flagship Phone",
            chip = "Snapdragon 8 Gen 3",
            android = 35,
            totalRamGb = 16.0,
            freeRamGb = 8.0,
            freeStorageGb = 100.0,
            lowRam = false
        )

        val smallModel = catalogue[0] // 0.29 GB
        val largeModel = catalogue[3] // 3.65 GB

        assertEquals(Fit.FITS, fitOf(smallModel, flagshipDevice))
        assertEquals(Fit.FITS, fitOf(largeModel, flagshipDevice)) // 3.65 * 1.3 = 4.745 <= 16 * 0.35 (5.6)
    }

    @Test
    fun testFitOfLowStorageAndLowRam() {
        val lowStorageDevice = DeviceFacts(
            name = "Low Storage Phone",
            chip = "Chip",
            android = 34,
            totalRamGb = 16.0,
            freeRamGb = 8.0,
            freeStorageGb = 1.0, // Storage low
            lowRam = false
        )

        val largeModel = catalogue[3] // 3.65 GB * 1.2 = 4.38 > 1.0 free storage
        assertEquals(Fit.NO_ROOM, fitOf(largeModel, lowStorageDevice))

        val lowRamDevice = DeviceFacts(
            name = "Low RAM Phone",
            chip = "Chip",
            android = 34,
            totalRamGb = 16.0,
            freeRamGb = 8.0,
            freeStorageGb = 100.0,
            lowRam = true // lowRam active
        )
        val smallModel = catalogue[0]
        assertEquals(Fit.NO_ROOM, fitOf(smallModel, lowRamDevice))
    }
}
