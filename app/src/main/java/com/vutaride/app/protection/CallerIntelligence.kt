package com.vutaride.app.protection

import android.content.Context
import android.telephony.PhoneNumberUtils

/** Local, explainable heuristic scoring. This is not a trained AI model or identity verification. */
data class CallerRisk(val score: Int, val level: String, val reasons: List<String>)

object CallerIntelligence {
    fun evaluate(context: Context, number: String?): CallerRisk {
        val localized = VutaLocale.wrap(context)
        if (number.isNullOrBlank()) return CallerRisk(35, "MEDIUM", listOf(localized.getString(com.vutaride.app.R.string.caller_reason_hidden)))
        if (PhoneNumberUtils.isEmergencyNumber(number)) return CallerRisk(0, "LOW", listOf(localized.getString(com.vutaride.app.R.string.caller_reason_emergency)))
        val store = SpamStore(context)
        val kind = store.matchingKind(number)
        if (kind == "ALLOW" || kind == "FAMILY_ALLOW") return CallerRisk(0, "LOW", listOf(localized.getString(com.vutaride.app.R.string.caller_reason_vip)))
        if (kind == "BLOCK") return CallerRisk(95, "CRITICAL", listOf(localized.getString(com.vutaride.app.R.string.caller_reason_blocked)))
        val prefix = store.blockedByPrefix(number)
        if (prefix != null) return CallerRisk(85, "HIGH", listOf(localized.getString(com.vutaride.app.R.string.caller_reason_prefix, prefix)))
        val score = if (number.filter { it.isDigit() }.length < 7) 30 else 5
        return CallerRisk(score, if (score >= 30) "MEDIUM" else "LOW",
            listOf(localized.getString(if (score >= 30) com.vutaride.app.R.string.caller_reason_unusual else com.vutaride.app.R.string.caller_reason_no_signal)))
    }
}
