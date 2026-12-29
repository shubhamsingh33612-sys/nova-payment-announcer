package com.novapayment.announcer.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.novapayment.announcer.data.SetupStatusHelper

/**
 * Android-compliant receiver requesting NotificationListenerService rebind after
 * device reboot or app update when Notification Access is already granted.
 * Does not launch hidden Activities or bypass Android background limits.
 */
class BootRestoreReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        SetupStatusHelper.requestListenerRebindIfPermitted(context)
    }
}
