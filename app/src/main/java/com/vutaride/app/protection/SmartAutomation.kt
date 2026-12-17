package com.vutaride.app.protection

import android.content.Context
import java.util.Calendar

/** Time-window automation. This is evaluated inline by the policy engine, not by a background job. */
object SmartAutomation {
    private const val PREF = "vuta_automation"
    const val ENABLED = "enabled"
    const val UNKNOWN_AT_NIGHT = "unknown_at_night"
    const val START_MINUTE = "start_minute"
    const val END_MINUTE = "end_minute"

    fun shouldRestrictUnknown(context: Context): Boolean {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        if (!p.getBoolean(ENABLED, false) || !p.getBoolean(UNKNOWN_AT_NIGHT, false)) return false
        val now = Calendar.getInstance()
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val start = p.getInt(START_MINUTE, 21 * 60 + 30).coerceIn(0, 1439)
        val end = p.getInt(END_MINUTE, 6 * 60).coerceIn(0, 1439)
        return if (start == end) true else if (start < end) minute in start until end else minute >= start || minute < end
    }

    fun isConfigured(context: Context): Boolean = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean(ENABLED, false)
}
