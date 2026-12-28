# NOVA Payment Announcer ProGuard rules
# Keep notification data models and SQLite helpers intact for R8 minification.
-keep class com.nova.paymentannouncer.data.** { *; }
-keep class com.nova.paymentannouncer.tts.** { *; }
-keep class com.nova.paymentannouncer.service.** { *; }
