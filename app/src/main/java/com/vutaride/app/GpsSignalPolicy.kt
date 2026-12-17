package com.vutaride.app

/** A conservative, UI-facing classification of the most recent location fix. */
enum class GpsSignalStatus(val label: String) {
    NO_FIX("Chưa có tín hiệu GPS"),
    GOOD("GPS ổn định"),
    WEAK("GPS yếu · kiểm tra vị trí"),
    STALE("Mất cập nhật GPS · đang chờ tín hiệu")
}

object GpsSignalPolicy {
    /**
     * [ageMillis] is measured with elapsedRealtime(), not wall-clock time, so
     * clock changes cannot make an old fix appear fresh.
     */
    fun evaluate(accuracyMeters: Float, ageMillis: Long): GpsSignalStatus {
        if (ageMillis < 0L || ageMillis > 25_000L) return GpsSignalStatus.STALE
        if (!accuracyMeters.isFinite() || accuracyMeters <= 0f) return GpsSignalStatus.WEAK
        if (accuracyMeters > 35f) return GpsSignalStatus.WEAK
        return GpsSignalStatus.GOOD
    }
}
