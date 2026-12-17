package com.vutaride.app

import org.junit.Assert.assertEquals
import org.junit.Test

class GpsSignalPolicyTest {
    @Test fun reportsGoodFixOnlyWhenFreshAndAccurate() {
        assertEquals(GpsSignalStatus.GOOD, GpsSignalPolicy.evaluate(8f, 1_000L))
        assertEquals(GpsSignalStatus.GOOD, GpsSignalPolicy.evaluate(35f, 25_000L))
    }

    @Test fun reportsWeakAccuracyOrMissingAccuracy() {
        assertEquals(GpsSignalStatus.WEAK, GpsSignalPolicy.evaluate(36f, 1_000L))
        assertEquals(GpsSignalStatus.WEAK, GpsSignalPolicy.evaluate(0f, 1_000L))
        assertEquals(GpsSignalStatus.WEAK, GpsSignalPolicy.evaluate(Float.NaN, 1_000L))
    }

    @Test fun reportsStaleFixAndInvalidAge() {
        assertEquals(GpsSignalStatus.STALE, GpsSignalPolicy.evaluate(5f, 25_001L))
        assertEquals(GpsSignalStatus.STALE, GpsSignalPolicy.evaluate(5f, -1L))
        assertEquals(GpsSignalStatus.STALE, GpsSignalPolicy.evaluate(5f, Long.MAX_VALUE))
    }
}
