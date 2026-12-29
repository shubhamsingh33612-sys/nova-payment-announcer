# Keep NotificationListenerService and BootRestoreReceiver intact
-keep class com.novapayment.announcer.service.PaymentNotificationListener { *; }
-keep class com.novapayment.announcer.receiver.BootRestoreReceiver { *; }
