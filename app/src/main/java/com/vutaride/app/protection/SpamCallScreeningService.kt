package com.vutaride.app.protection

import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.CallScreeningService.CallResponse
import android.os.Build

class SpamCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart
        // callDirection is API 29+. On older supported VutaRide devices, fail open safely.
        if (Build.VERSION.SDK_INT < 29) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }
        val incoming = callDetails.callDirection == Call.Details.DIRECTION_INCOMING
        if (!incoming) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val risk = CallerIntelligence.evaluate(this, number)
        val (policyBlock, policyReason) = SpamPolicy.shouldBlock(this, number)
        val autoBlockHighRisk = getSharedPreferences("vuta_ai", MODE_PRIVATE).getBoolean("auto_block_high_risk_calls", false)
        val aiBlock = SpamPolicy.isEnabled(this) && autoBlockHighRisk && risk.score >= 80 && risk.level != "LOW"
        val block = policyBlock || aiBlock
        val reason = if (aiBlock && !policyBlock) "Caller Intelligence: ${risk.level} (${risk.score})" else policyReason
        if (block || reason.startsWith("Cảnh báo số lạ") || risk.score >= 30) {
            if (!block) SpamStore(this).addHistory(number, "CUỘC GỌI", "$reason • Risk ${risk.score}/100")
            SpamStore(this).addSecurityEvent("CALL_RISK", risk.level, "LOCAL_HEURISTIC", if (block) "BLOCK_OR_SILENCE" else "ALLOW_OR_WARN")
        }

        val mode = getSharedPreferences(SpamPolicy.PREFS, MODE_PRIVATE).getString(SpamPolicy.CALL_MODE, "REJECT") ?: "REJECT"
        // REJECT explicitly declines blocked calls at Android call-screening level. The carrier controls any audio/network announcement; this API cannot play a custom unavailable-number message.
        // SILENCE keeps the call in the call flow without ringing.
        val explicitlyBlocklisted = !number.isNullOrBlank() && SpamStore(this).matchingKind(number) == "BLOCK"
        // Smart Call Routing is scoped to explicit BLOCK-list entries only.
        // Other policy blocks keep the safe REJECT behavior instead of inheriting a per-number route.
        val handlingMode = if (mode == "FORWARD" && !explicitlyBlocklisted) "REJECT" else mode
        if (block) {
            val handling = CallHandlingManager.recordBlockedCall(this, number, handlingMode, reason, risk.score)
            // Android CallScreeningService cannot redirect an active SIM call to an arbitrary
            // destination. FORWARD records the per-number route and rejects as the configured fallback.
            if (handlingMode == "SMART_REJECT" || handlingMode == "VOIP" || handlingMode == "FORWARD" || handlingMode == "REVERSE") {
                CallHandlingManager.notifyBlockedCall(this, number, handlingMode, handling.attempts, handling.message)
            }
        }

        val rejectMode = handlingMode != "SILENCE"
        val response = CallResponse.Builder()
            .setDisallowCall(block && rejectMode)
            .setRejectCall(block && rejectMode)
            .setSilenceCall(block && handlingMode == "SILENCE")
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
    }
}
