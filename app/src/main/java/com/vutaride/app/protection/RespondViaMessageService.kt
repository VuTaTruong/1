package com.vutaride.app.protection

import android.app.IntentService
import android.content.Intent
import android.net.Uri
import android.telephony.SmsManager

/** Handles Android's "reply by SMS" integration for the default SMS role. */
class RespondViaMessageService : IntentService("VutaRideRespondViaMessage") {
    override fun onHandleIntent(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        val recipient = data.schemeSpecificPart?.trim().orEmpty()
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        if (recipient.isBlank() || text.isBlank()) return
        runCatching {
            SmsManager.getDefault().sendTextMessage(recipient, null, text, null, null)
            SpamStore(this).saveSms("out_${System.currentTimeMillis()}", recipient, text, "OUT", System.currentTimeMillis())
        }
    }
}
