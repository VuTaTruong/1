package com.vutaride.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationEngineTest {
    @Test fun requiresThreeConsecutiveOffRouteSamples() {
        val engine = NavigationEngine()
        assertFalse(engine.shouldRequestReroute(100f, 80f, 1_000L, false))
        assertFalse(engine.shouldRequestReroute(100f, 80f, 2_000L, false))
        assertTrue(engine.shouldRequestReroute(100f, 80f, 3_000L, false))
    }

    @Test fun anOnRouteSampleResetsTheConsecutiveCounter() {
        val engine = NavigationEngine()
        engine.shouldRequestReroute(100f, 80f, 1_000L, false)
        engine.shouldRequestReroute(100f, 80f, 2_000L, false)
        assertFalse(engine.shouldRequestReroute(20f, 80f, 3_000L, false))
        assertEquals(0, engine.offRouteSampleCountForTest())
        assertFalse(engine.shouldRequestReroute(100f, 80f, 4_000L, false))
    }

    @Test fun respectsReroutingFlagAndCooldown() {
        val engine = NavigationEngine()
        repeat(3) { assertFalse(engine.shouldRequestReroute(100f, 80f, 1_000L + it, true)) }
        assertTrue(engine.shouldRequestReroute(100f, 80f, 2_000L, false))
        engine.resetProgress()
        repeat(3) { assertFalse(engine.shouldRequestReroute(100f, 80f, 10_000L + it, false)) }
        engine.resetProgress()
        repeat(2) { engine.shouldRequestReroute(100f, 80f, 47_000L + it, false) }
        assertTrue(engine.shouldRequestReroute(100f, 80f, 48_000L, false))
    }

    @Test fun invalidMeasurementsNeverTriggerRerouting() {
        val engine = NavigationEngine()
        assertFalse(engine.shouldRequestReroute(Float.NaN, 80f, 1_000L, false))
        assertFalse(engine.shouldRequestReroute(100f, Float.POSITIVE_INFINITY, 2_000L, false))
        assertFalse(engine.shouldRequestReroute(100f, -1f, 3_000L, false))
    }

    @Test fun resetClearsCooldownAndProgress() {
        val engine = NavigationEngine()
        repeat(2) { engine.shouldRequestReroute(100f, 80f, 1_000L + it, false) }
        assertTrue(engine.shouldRequestReroute(100f, 80f, 3_000L, false))
        engine.reset()
        repeat(2) { assertFalse(engine.shouldRequestReroute(100f, 80f, 4_000L + it, false)) }
        assertTrue(engine.shouldRequestReroute(100f, 80f, 6_000L, false))
    }
}
