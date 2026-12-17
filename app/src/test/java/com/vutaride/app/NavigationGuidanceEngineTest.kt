package com.vutaride.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationGuidanceEngineTest {
    @Test fun announcesApproachPrepareAndNowOnceEach() {
        val engine = NavigationGuidanceEngine()
        val approach = engine.update(UpcomingTurn(12, "trái", 480))
        assertEquals(GuidanceStage.APPROACH, approach?.stage)
        assertNull(engine.update(UpcomingTurn(12, "trái", 430)))
        assertEquals(GuidanceStage.PREPARE, engine.update(UpcomingTurn(12, "trái", 180))?.stage)
        assertNull(engine.update(UpcomingTurn(12, "trái", 120)))
        assertEquals(GuidanceStage.NOW, engine.update(UpcomingTurn(12, "trái", 40))?.stage)
        assertNull(engine.update(UpcomingTurn(12, "trái", 20)))
    }

    @Test fun skipsEarlierStageWhenGpsFirstAppearsCloseToTurn() {
        val engine = NavigationGuidanceEngine()
        assertEquals(GuidanceStage.PREPARE, engine.update(UpcomingTurn(3, "phải", 150))?.stage)
        assertEquals(GuidanceStage.NOW, engine.update(UpcomingTurn(3, "phải", 50))?.stage)
    }

    @Test fun newManeuverAndResetStartFreshAnnouncementSequence() {
        val engine = NavigationGuidanceEngine()
        engine.update(UpcomingTurn(1, "trái", 400))
        assertEquals(GuidanceStage.APPROACH, engine.update(UpcomingTurn(2, "phải", 400))?.stage)
        engine.reset()
        assertEquals(GuidanceStage.APPROACH, engine.update(UpcomingTurn(2, "phải", 400))?.stage)
    }

    @Test fun invalidOrMissingTurnDoesNotAnnounce() {
        val engine = NavigationGuidanceEngine()
        assertNull(engine.update(null))
        assertNull(engine.update(UpcomingTurn(1, "trái", -1)))
    }
}

class RouteArrivalPolicyTest {
    @Test fun requiresThreeConsecutiveFixesInsideAccuracyAdjustedRadius() {
        val policy = RouteArrivalPolicy()
        assertFalse(policy.update(20f, 5f))
        assertFalse(policy.update(80f, 5f)) // outside radius resets the streak
        assertEquals(0, policy.consecutiveFixesForTest())
        assertFalse(policy.update(25f, 5f))
        assertFalse(policy.update(25f, 5f))
        assertTrue(policy.update(25f, 5f))
        assertFalse(policy.update(1f, 5f)) // one-shot until reset
    }

    @Test fun gpsUncertaintyWidensRadiusButIsCapped() {
        val policy = RouteArrivalPolicy()
        assertFalse(policy.update(45f, 40f))
        assertFalse(policy.update(45f, 40f))
        assertTrue(policy.update(45f, 40f))
    }

    @Test fun invalidMeasurementsResetProgress() {
        val policy = RouteArrivalPolicy()
        policy.update(10f, 5f)
        assertFalse(policy.update(Float.NaN, 5f))
        assertEquals(0, policy.consecutiveFixesForTest())
    }

    @Test fun resetAllowsAnotherArrivalEvent() {
        val policy = RouteArrivalPolicy()
        repeat(3) { policy.update(10f, 0f) }
        assertFalse(policy.update(10f, 0f))
        policy.reset()
        assertFalse(policy.update(10f, 0f))
        assertFalse(policy.update(10f, 0f))
        assertTrue(policy.update(10f, 0f))
    }
}
