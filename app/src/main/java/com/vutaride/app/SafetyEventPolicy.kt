package com.vutaride.app

/** Conservative ride-safety monitor. It never starts SOS or contacts anyone. */
data class SafetyMonitorSnapshot(
    val monitoring: Boolean,
    val stoppedDurationMillis: Long,
    val longStopDetected: Boolean,
    val newlyDetected: Boolean
)

class SafetyEventPolicy(
    private val longStopThresholdMillis: Long = 5 * 60 * 1_000L,
    private val stationarySpeedKmh: Float = 1.5f,
    private val movingResetSpeedKmh: Float = 3f,
    private val maxSampleGapMillis: Long = 15_000L
) {
    private var stoppedSinceMillis: Long? = null
    private var lastSampleElapsedMillis: Long? = null
    private var eventLatched = false

    fun update(
        recording: Boolean,
        speedKmh: Float,
        accuracyMeters: Float,
        nowElapsedMillis: Long
    ): SafetyMonitorSnapshot {
        if (!recording) {
            stoppedSinceMillis = null
            lastSampleElapsedMillis = null
            eventLatched = false
            return SafetyMonitorSnapshot(false, 0L, false, false)
        }

        val previousSample = lastSampleElapsedMillis
        if (previousSample != null && (nowElapsedMillis - previousSample > maxSampleGapMillis || nowElapsedMillis < previousSample)) {
            stoppedSinceMillis = null
        }
        lastSampleElapsedMillis = nowElapsedMillis

        if (speedKmh.isFinite() && speedKmh >= movingResetSpeedKmh) {
            stoppedSinceMillis = null
            eventLatched = false
        }

        val reliableStationaryFix = speedKmh.isFinite() && speedKmh in 0f..stationarySpeedKmh &&
            accuracyMeters.isFinite() && accuracyMeters in 0.1f..35f
        if (!reliableStationaryFix) {
            stoppedSinceMillis = null
            return SafetyMonitorSnapshot(false, 0L, eventLatched, false)
        }

        val start = stoppedSinceMillis ?: nowElapsedMillis.also { stoppedSinceMillis = it }
        val duration = (nowElapsedMillis - start).coerceAtLeast(0L)
        val newlyDetected = duration >= longStopThresholdMillis && !eventLatched
        if (newlyDetected) eventLatched = true
        return SafetyMonitorSnapshot(true, duration, eventLatched, newlyDetected)
    }
}
