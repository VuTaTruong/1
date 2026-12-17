package com.vutaride.app

/** Distance stage for a single upcoming maneuver. */
enum class GuidanceStage(val thresholdMeters: Int) {
    APPROACH(500), PREPARE(200), NOW(60)
}

data class GuidanceAnnouncement(
    val routeIndex: Int,
    val direction: String,
    val stage: GuidanceStage,
    val distanceMeters: Int
)

/** Emits each maneuver stage at most once, even when GPS fixes repeat or jitter. */
class NavigationGuidanceEngine {
    private var activeRouteIndex: Int? = null
    private var lastStage: GuidanceStage? = null

    fun update(turn: UpcomingTurn?): GuidanceAnnouncement? {
        if (turn == null || turn.distanceMeters < 0) return null
        if (activeRouteIndex != turn.routeIndex) {
            activeRouteIndex = turn.routeIndex
            lastStage = null
        }
        val reached = GuidanceStage.entries.lastOrNull { turn.distanceMeters <= it.thresholdMeters } ?: return null
        if (lastStage != null && reached.ordinal <= lastStage!!.ordinal) return null
        lastStage = reached
        return GuidanceAnnouncement(turn.routeIndex, turn.direction, reached, turn.distanceMeters)
    }

    fun reset() {
        activeRouteIndex = null
        lastStage = null
    }
}

/** Requires several accurate-enough fixes near the destination before declaring arrival. */
class RouteArrivalPolicy(private val requiredFixes: Int = 3) {
    private var consecutiveFixes = 0
    private var arrived = false

    init { require(requiredFixes >= 1) }

    fun update(distanceMeters: Float, accuracyMeters: Float): Boolean {
        if (arrived) return false
        if (!distanceMeters.isFinite() || distanceMeters < 0f || !accuracyMeters.isFinite()) {
            consecutiveFixes = 0
            return false
        }
        val uncertainty = accuracyMeters.coerceIn(0f, 40f)
        val arrivalRadius = (30f + uncertainty * 0.5f).coerceAtMost(50f)
        consecutiveFixes = if (distanceMeters <= arrivalRadius) consecutiveFixes + 1 else 0
        if (consecutiveFixes < requiredFixes) return false
        arrived = true
        return true
    }

    fun reset() {
        consecutiveFixes = 0
        arrived = false
    }

    internal fun consecutiveFixesForTest(): Int = consecutiveFixes
}
