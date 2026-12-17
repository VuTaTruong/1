package com.vutaride.app.protection

import android.Manifest
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object AntiTampering {
    data class Check(val name: String, val ok: Boolean, val detail: String)

    fun snapshot(context: Context): List<Check> {
        val checks = mutableListOf<Check>()
        // RoleManager was introduced in API 29. Keep both service lookup and
        // role queries inside the SDK guard for devices running API 26-28.
        val (callRole, smsRole) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java)
            (roles?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true) to
                (roles?.isRoleHeld(RoleManager.ROLE_SMS) == true)
        } else {
            false to false
        }
        val localized = VutaLocale.wrap(context)
        checks += Check(localized.getString(com.vutaride.app.R.string.audit_call_screening), callRole,
            localized.getString(if (callRole) com.vutaride.app.R.string.audit_role_granted else com.vutaride.app.R.string.audit_call_role_missing))
        checks += Check(localized.getString(com.vutaride.app.R.string.audit_sms_role), smsRole,
            localized.getString(if (smsRole) com.vutaride.app.R.string.audit_role_granted else com.vutaride.app.R.string.audit_sms_role_missing))
        val contacts = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        checks += Check(localized.getString(com.vutaride.app.R.string.audit_contacts), contacts,
            localized.getString(if (contacts) com.vutaride.app.R.string.audit_permission_granted else com.vutaride.app.R.string.audit_contacts_missing))
        val notifications = if (Build.VERSION.SDK_INT >= 33) ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED else {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.areNotificationsEnabled()
        }
        checks += Check(localized.getString(com.vutaride.app.R.string.audit_notifications), notifications,
            localized.getString(if (notifications) com.vutaride.app.R.string.audit_notifications_allowed else com.vutaride.app.R.string.audit_notifications_disabled))
        val enabled = context.getSharedPreferences(SpamPolicy.PREFS, Context.MODE_PRIVATE).getBoolean(SpamPolicy.ENABLED, true)
        checks += Check(localized.getString(com.vutaride.app.R.string.audit_auto_protection), enabled,
            localized.getString(if (enabled) com.vutaride.app.R.string.audit_enabled else com.vutaride.app.R.string.audit_user_disabled))
        val pin = PinSecurity.configured(context)
        checks += Check(localized.getString(com.vutaride.app.R.string.audit_admin_lock), pin,
            localized.getString(if (pin) com.vutaride.app.R.string.audit_pin_enabled else com.vutaride.app.R.string.audit_pin_missing))
        return checks
    }
}
