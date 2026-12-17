package com.vutaride.app.protection

import android.content.Context

/** Settings for Family mode. Time limits are tracked/configured only; Android does not let an
 * ordinary app forcibly suspend arbitrary apps without special device-owner/accessibility setup. */
object FamilyPolicy {
    private const val PREF = "vuta_family"
    const val ENABLED = "enabled"
    const val APPROVED_ONLY = "approved_only"
    const val DAILY_LIMIT = "daily_limit_minutes"
    const val QUIET_START = "quiet_start"
    const val QUIET_END = "quiet_end"
    fun prefs(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean(ENABLED, false)
    fun approvedOnly(c: Context) = enabled(c) && prefs(c).getBoolean(APPROVED_ONLY, false)
}

object CallControlPolicy {
    const val PREF = "protection"
    const val MODE = "smart_call_mode"
    const val ALLOW_ALL = "ALLOW_ALL"
    const val WARN_UNKNOWN = "WARN_UNKNOWN"
    const val BLOCK_SPAM = "BLOCK_SPAM"
    const val APPROVED_ONLY = "APPROVED_ONLY"
    const val BLOCK_NON_CONTACTS = "BLOCK_NON_CONTACTS"

    fun mode(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        .getString(MODE, BLOCK_SPAM) ?: BLOCK_SPAM
}
