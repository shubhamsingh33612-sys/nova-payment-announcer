package com.novapayment.announcer.data

enum class VoiceGender(val label: String) {
    AUTO("Auto"),
    FEMALE("Female"),
    MALE("Male")
}

enum class AnnouncementLanguage(val label: String) {
    HINDI("Hindi"),
    ENGLISH("English"),
    BILINGUAL("Both (EN+HI)")
}

enum class PaymentDirection {
    INCOMING,
    OUTGOING,
    REFUND,
    UNCLEAR,
    IGNORED
}

enum class PaymentApp(val displayName: String) {
    PHONEPE("PhonePe"),
    GOOGLE_PAY("Google Pay"),
    PAYTM("Paytm"),
    BHIM("BHIM"),
    AMAZON_PAY("Amazon Pay"),
    WHATSAPP_PAY("WhatsApp Pay"),
    OTHER("Other UPI")
}

data class ParsedPayment(
    val direction: PaymentDirection,
    val amount: Double?,
    val amountReliable: Boolean,
    val sender: String,
    val app: PaymentApp,
    val shouldAnnounce: Boolean,
    val reason: String,
    val signature: String
)

data class PaymentAlertRecord(
    val id: String,
    val timestampMs: Long,
    val amount: Double?,
    val amountReliable: Boolean,
    val sender: String,
    val app: PaymentApp,
    val direction: PaymentDirection,
    val displayText: String,
    val rawText: String,
    val announced: Boolean,
    val signature: String
)

data class VoiceDescriptor(
    val name: String,
    val languageTag: String,
    val isNetworkRequired: Boolean,
    val features: Set<String> = emptySet()
)

data class SetupSnapshot(
    val notificationAccessEnabled: Boolean,
    val ttsEngineReady: Boolean,
    val selectedVoiceGender: VoiceGender,
    val selectedVoiceMatched: Boolean,
    val selectedVoiceDetail: String,
    val backgroundListenerConnected: Boolean,
    val batteryUnrestricted: Boolean
) {
    val setupComplete: Boolean
        get() = notificationAccessEnabled &&
            ttsEngineReady &&
            selectedVoiceMatched &&
            backgroundListenerConnected
}
