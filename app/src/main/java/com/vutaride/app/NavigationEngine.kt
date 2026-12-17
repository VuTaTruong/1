package com.vutaride.app

/**
 * Small stateful navigation policy separated from Compose/UI code.
 * A reroute is requested only after consecutive off-route samples and a cooldown.
 */
class NavigationEngine(
    private val requiredOffRouteSamples: Int = 3,
    private val rerouteCooldownMillis: Long = 45_000L
) {
    private var offRouteSamples: Int = 0
    private var lastRerouteRequestAt: Long? = null

    init {
        require(requiredOffRouteSamples >= 1) { "requiredOffRouteSamples must be positive" }
        require(rerouteCooldownMillis >= 0L) { "rerouteCooldownMillis must not be negative" }
    }

    /** Returns true exactly when the caller should start a reroute request. */
    fun shouldRequestReroute(
        deviationMeters: Float,
        thresholdMeters: Float,
        nowMillis: Long,
        rerouting: Boolean
    ): Boolean {
        if (!deviationMeters.isFinite() || !thresholdMeters.isFinite() || thresholdMeters < 0f) {
            offRouteSamples = 0
            return false
        }

        offRouteSamples = if (deviationMeters > thresholdMeters) {
            (offRouteSamples + 1).coerceAtMost(requiredOffRouteSamples)
        } else {
            0
        }

        if (rerouting || offRouteSamples < requiredOffRouteSamples) return false

        val previousRequest = lastRerouteRequestAt
        val cooldownElapsed = previousRequest == null ||
            (nowMillis >= previousRequest && nowMillis - previousRequest >= rerouteCooldownMillis)
        if (!cooldownElapsed) return false

        lastRerouteRequestAt = nowMillis
        return true
    }

    /** Clear the consecutive-sample counter after a route update or failed attempt. */
    fun resetProgress() {
        offRouteSamples = 0
    }

    /** Clear both progress and cooldown, for an explicitly replaced destination/route. */
    fun reset() {
        offRouteSamples = 0
        lastRerouteRequestAt = null
    }

    internal fun offRouteSampleCountForTest(): Int = offRouteSamples
}
