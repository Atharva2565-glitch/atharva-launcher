package com.atharva.launcher.data

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import java.lang.reflect.Method

object LauncherActions {

    fun expandNotifications(context: Context) {
        try {
            val sb = context.getSystemService("statusbar")
            val method: Method? = try {
                sb?.javaClass?.getMethod("expandNotificationsPanel")
            } catch (e: NoSuchMethodException) { null }
            method?.invoke(sb)
        } catch (e: Exception) {
            // Hidden API blocked on many OEM builds — fall back to notification settings
            try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e2: Exception) { /* ignore */ }
        }
    }

    fun requestHomeRole(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rm = context.getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !rm.isRoleHeld(RoleManager.ROLE_HOME)
                ) {
                    val intent = rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    true
                } else false
            } else false
        } catch (e: Exception) { false }
    }

    fun openDefaultHomeSettings(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (e: Exception) { /* try next */ }
        }
        try {
            val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) { /* ignore */ }
    }

    fun lockScreen(context: Context): Boolean {
        // Best-effort: only works with device-admin grant. Returns false otherwise
        // so callers can show guidance instead of pretending it worked.
        return try {
            val dpm = context.getSystemService(android.app.admin.DevicePolicyManager::class.java)
            val cn = android.content.ComponentName(
                context,
                LockDeviceAdminReceiver::class.java
            )
            if (dpm != null && dpm.isAdminActive(cn)) {
                dpm.lockNow()
                true
            } else false
        } catch (e: Exception) { false }
    }
}

class LockDeviceAdminReceiver : android.app.admin.DeviceAdminReceiver()
