package com.vutaride.app.protection

import android.content.Context
import android.telephony.PhoneNumberUtils

/** Per-blocklisted-number routing preferences. This stores intent/configuration only;
 * it does not claim that the carrier has activated selective call forwarding. */
object SmartCallRouting {
    private const val PREFS = "vuta_smart_call_routing"
    private fun key(number: String): String = "route_" + PhoneNumberUtils.normalizeNumber(number).ifBlank { number.trim() }

    fun targetFor(context: Context, number: String?): String? {
        if (number.isNullOrBlank()) return null
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(number), null)?.trim()?.takeIf { it.isNotBlank() }
    }

    fun setTarget(context: Context, number: String, target: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key(number), target.trim()).apply()
    }

    fun remove(context: Context, number: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(key(number)).apply()
    }
}
