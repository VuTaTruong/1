package com.vutaride.app.protection

import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat

/** Receives SMS_DELIVER only while VutaRide holds the Android SMS role. */
class IncomingSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = runCatching { Telephony.Sms.Intents.getMessagesFromIntent(intent)?.toList().orEmpty() }.getOrDefault(emptyList())
        if (messages.isEmpty()) return
        val sender = messages.firstOrNull()?.originatingAddress
        val body = messages.joinToString("") { it.messageBody.orEmpty() }
        val timestamp = messages.minOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
        val id = "in_${timestamp}_${(sender.orEmpty() + body).hashCode()}"
        val (filtered, reason) = SpamPolicy.shouldFilterSms(context, sender, body)
        val risk = SmsScamAnalyzer.analyze(body, context)
        val store = SpamStore(context)
        val box = if (filtered) "SPAM" else "IN"
        store.saveSms(id, sender.orEmpty(), body, box, timestamp)
        store.setSmsRisk(id, risk.score, risk.level, if (filtered) reason else risk.reasons.joinToString("; "))
        if (filtered) {
            store.addHistory(sender, "SMS", reason)
            store.addSecurityEvent("SMS_FILTERED", risk.level, sender ?: "UNKNOWN", reason)
            notifyFiltered(context, sender, reason)
        } else {
            // Keep ordinary SMS in Android's shared SMS provider so other permitted apps can read it.
            runCatching {
                val values = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, sender)
                    put(Telephony.Sms.BODY, body)
                    put(Telephony.Sms.DATE, timestamp)
                    put(Telephony.Sms.READ, 0)
                    put(Telephony.Sms.SEEN, 0)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                }
                context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
            }
        }
    }

    private fun notifyFiltered(context: Context, sender: String?, reason: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = "vuta_sms_spam"
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(channel) == null)
            manager.createNotificationChannel(NotificationChannel(channel, "SMS đã lọc", NotificationManager.IMPORTANCE_DEFAULT))
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("VutaRide đã lọc một SMS")
            .setContentText("${sender ?: "Người gửi không xác định"} • $reason")
            .setAutoCancel(true).build()
        runCatching { manager.notify((sender.orEmpty() + System.currentTimeMillis()).hashCode(), notification) }
    }
}

/** MMS payload decoding is intentionally not claimed yet; this receiver records delivery availability. */
class IncomingMmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "android.provider.Telephony.WAP_PUSH_DELIVER") {
            SpamStore(context).addSecurityEvent("MMS_RECEIVED", "INFO", "WAP_PUSH", "MMS payload received; MMS decoding/storage is not implemented in Fix7 baseline")
        }
    }
}
