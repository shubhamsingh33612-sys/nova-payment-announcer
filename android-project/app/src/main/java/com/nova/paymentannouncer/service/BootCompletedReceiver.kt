package com.nova.paymentannouncer.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nova.paymentannouncer.NovaApplication

/**
 * Restores the foreground announcer service after device reboot or app update,
 * provided the user kept announcements and background mode enabled and granted
 * notification listener access.
 *
 * Important: Android prevents any BootReceiver from firing after a user executes Force Stop.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val app = context.applicationContext as? NovaApplication ?: return
        val settings = app.prefs.currentSettings()
        val hasListenerPermission = UpiNotificationListenerService.isPermissionGranted(context)

        if (settings.announcementsEnabled && settings.foregroundServiceEnabled && hasListenerPermission) {
            AnnouncerForegroundService.start(context)
        }
    }
}
