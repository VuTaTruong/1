package com.vutaride.app

import org.junit.Assert.*
import org.junit.Test

class SafetyEventPolicyTest {
    @Test fun detectsLongStopOnlyAfterContinuousReliableStationaryFixes() {
        val policy = SafetyEventPolicy()
        assertFalse(policy.update(true, 0.5f, 8f, 1_000L).newlyDetected)
        var result = SafetyMonitorSnapshot(false, 0L, false, false)
        for (time in 11_000L..301_000L step 10_000L) {
            result = policy.update(true, 0.4f, 9f, time)
        }
        assertTrue(result.longStopDetected)
        assertTrue(result.newlyDetected)
        assertFalse(policy.update(true, 0.2f, 7f, 311_000L).newlyDetected)
    }

    @Test fun weakGpsDoesNotAccumulateStationaryTime() {
        val policy = SafetyEventPolicy()
        policy.update(true, 0.2f, 8f, 1_000L)
        val weak = policy.update(true, 0.2f, 50f, 290_000L)
        assertFalse(weak.monitoring)
        val resumed = policy.update(true, 0.2f, 8f, 300_000L)
        assertEquals(0L, resumed.stoppedDurationMillis)
    }

    @Test fun longGpsSampleGapRestartsStationaryWindow() {
        val policy = SafetyEventPolicy()
        policy.update(true, 0.2f, 8f, 1_000L)
        val afterGap = policy.update(true, 0.2f, 8f, 120_000L)
        assertEquals(0L, afterGap.stoppedDurationMillis)
        assertFalse(afterGap.newlyDetected)
    }

    @Test fun movementAndRideStopResetTheLatch() {
        val policy = SafetyEventPolicy()
        for (time in 0L..300_000L step 10_000L) policy.update(true, 0.2f, 8f, time)
        assertTrue(policy.update(true, 0.2f, 8f, 310_000L).longStopDetected)
        assertFalse(policy.update(true, 4f, 8f, 320_000L).longStopDetected)
        for (time in 330_000L..620_000L step 10_000L) policy.update(true, 0.2f, 8f, time)
        assertTrue(policy.update(true, 0.2f, 8f, 630_000L).newlyDetected)
        assertFalse(policy.update(false, 0f, 0f, 640_000L).longStopDetected)
    }
}
