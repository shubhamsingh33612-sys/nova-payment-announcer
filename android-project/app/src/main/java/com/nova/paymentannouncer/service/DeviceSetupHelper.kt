package com.nova.paymentannouncer.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

data class SetupHealthSnapshot(
    val notificationAccessGranted: Boolean,
    val postNotificationsGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val foregroundServiceRunning: Boolean,
    val listenerConnected: Boolean
)

/**
 * Utility helpers for inspecting Android system permissions and opening the exact
 * Settings pages without using hidden APIs.
 */
object DeviceSetupHelper {

    fun snapshot(context: Context): SetupHealthSnapshot {
        val postGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val unrestricted = pm.isIgnoringBatteryOptimizations(context.packageName)

        return SetupHealthSnapshot(
            notificationAccessGranted = UpiNotificationListenerService.isPermissionGranted(context),
            postNotificationsGranted = postGranted,
            batteryUnrestricted = unrestricted,
            foregroundServiceRunning = AnnouncerForegroundService.isRunning.value,
            listenerConnected = UpiNotificationListenerService.isConnected.value
        )
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        safeLaunch(context, intent)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!safeLaunch(context, requestIntent)) {
            val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            safeLaunch(context, listIntent)
        }
    }

    fun openTtsSettings(context: Context) {
        val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!safeLaunch(context, intent)) {
            openAppDetails(context)
        }
    }

    fun openAppDetails(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        safeLaunch(context, intent)
    }

    private fun safeLaunch(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
