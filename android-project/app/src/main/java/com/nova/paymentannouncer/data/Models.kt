package com.nova.paymentannouncer.data

import java.math.BigDecimal

/**
 * Supported UPI app metadata. Only notifications coming from explicitly allowed
 * package names are inspected.
 */
data class SupportedUpiApp(
    val packageName: String,
    val displayName: String,
    val shortCode: String
)

/**
 * Result of inspecting a notification for safety and incoming payment validity.
 */
sealed class ParseDecision {
    data class IncomingPayment(
        val app: SupportedUpiApp,
        val amount: BigDecimal,
        val senderName: String?,
        val rawTitle: String,
        val rawText: String,
        val fingerprint: String
    ) : ParseDecision()

    data class Ignored(val reason: IgnoreReason) : ParseDecision()
}

enum class IgnoreReason(val label: String) {
    UNSUPPORTED_APP("Unsupported app"),
    EMPTY_TEXT("Empty notification"),
    SENSITIVE_CREDENTIAL("OTP / PIN / security message blocked"),
    PROMOTIONAL_OR_OFFER("Promotional or reward message ignored"),
    OUTGOING_OR_DEBIT("Outgoing / debit notification ignored"),
    COLLECT_OR_PENDING("Request / pending notification ignored"),
    NO_CREDIT_INTENT("No confirmed incoming payment phrase"),
    UNCLEAR_OR_MISSING_AMOUNT("Amount missing or ambiguous — not guessed"),
    DUPLICATE("Duplicate alert suppressed")
}

/**
 * Local history record stored strictly on-device.
 * Always represents a notification alert, never a bank-verified settlement.
 */
data class PaymentAlert(
    val id: Long = 0L,
    val appPackage: String,
    val appName: String,
    val amount: BigDecimal,
    val senderName: String?,
    val spokenText: String,
    val rawSummary: String,
    val fingerprint: String,
    val timestampMillis: Long,
    val announced: Boolean
)

/**
 * User-configurable runtime preferences for NOVA Payment Announcer.
 */
data class AnnouncerSettings(
    val announcementsEnabled: Boolean = true,
    val foregroundServiceEnabled: Boolean = true,
    val preferFemaleVoice: Boolean = true,
    val selectedVoiceId: String? = null,
    val volume: Float = 0.9f,
    val speechRate: Float = 0.95f,
    val includeAppName: Boolean = true,
    val includeSenderName: Boolean = false,
    val duplicateWindowSeconds: Int = 45,
    val enabledAppPackages: Set<String> = SupportedUpiApps.defaultEnabledPackages
)
