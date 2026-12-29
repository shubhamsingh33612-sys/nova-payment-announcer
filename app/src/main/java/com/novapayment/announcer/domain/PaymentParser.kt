package com.novapayment.announcer.domain

import com.novapayment.announcer.data.ParsedPayment
import com.novapayment.announcer.data.PaymentApp
import com.novapayment.announcer.data.PaymentDirection

object PaymentParser {

    private val securityPatterns = listOf(
        Regex("\\b(otp|one[\\s-]?time[\\s-]?password|upi\\s*pin|mpin|cvv|passcode|verification\\s*code)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdo\\s*not\\s*share\\b", RegexOption.IGNORE_CASE)
    )

    private val promoPatterns = listOf(
        Regex("\\b(cashback\\s*up\\s*to|win\\s*up\\s*to|scratch\\s*card|offer\\s*expires|flat\\s*\\d+%\\s*off|pre-?approved\\s*loan)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(requested\\s*money|payment\\s*request|collect\\s*request|pay\\s*bill\\s*now|recharge\\s*now)\\b", RegexOption.IGNORE_CASE)
    )

    private val failedPendingPatterns = listOf(
        Regex("\\b(failed|declined|unsuccessful|cancelled|canceled|pending|processing|awaiting)\\b", RegexOption.IGNORE_CASE)
    )

    private val outgoingPatterns = listOf(
        Regex("\\b(debited|debit|paid\\s+to|sent\\s+to|you\\s+paid|you\\s+sent|transfer(?:red)?\\s+to|spent\\s+(?:at|on)|withdrawn|autopay\\s+debited|deducted)\\b", RegexOption.IGNORE_CASE)
    )

    private val refundPatterns = listOf(
        Regex("\\b(refund(?:ed)?|reversal|reversed\\s+to\\s+your)\\b", RegexOption.IGNORE_CASE)
    )

    private val incomingPatterns = listOf(
        Regex("\\b(received|credited|sent\\s+you|paid\\s+you|deposited|money\\s+received|received\\s+from|credit\\s+of)\\b", RegexOption.IGNORE_CASE)
    )

    private val amountPatterns = listOf(
        Regex("(?:₹|rs\\.?|inr)\\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE),
        Regex("([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)\\s*(?:₹|rs\\.?|inr|rupees)", RegexOption.IGNORE_CASE)
    )

    private val packageAppMap = mapOf(
        "com.phonepe.app" to PaymentApp.PHONEPE,
        "com.google.android.apps.nbu.paisa.user" to PaymentApp.GOOGLE_PAY,
        "net.one97.paytm" to PaymentApp.PAYTM,
        "in.org.npci.upiapp" to PaymentApp.BHIM,
        "in.amazon.mShop.android.shopping" to PaymentApp.AMAZON_PAY,
        "com.whatsapp" to PaymentApp.WHATSAPP_PAY
    )

    fun detectApp(packageName: String?, text: String): PaymentApp {
        val fromPkg = packageName?.let { packageAppMap[it.lowercase()] }
        if (fromPkg != null) return fromPkg
        val lower = text.lowercase()
        return when {
            "phonepe" in lower -> PaymentApp.PHONEPE
            "google pay" in lower || "gpay" in lower -> PaymentApp.GOOGLE_PAY
            "paytm" in lower -> PaymentApp.PAYTM
            "bhim" in lower -> PaymentApp.BHIM
            "amazon pay" in lower -> PaymentApp.AMAZON_PAY
            "whatsapp" in lower -> PaymentApp.WHATSAPP_PAY
            else -> PaymentApp.OTHER
        }
    }

    fun isSupportedPackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        return packageAppMap.containsKey(packageName.lowercase())
    }

    fun parse(rawText: String, packageName: String? = null): ParsedPayment {
        val trimmed = rawText.trim()
        val app = detectApp(packageName, trimmed)

        if (trimmed.length < 6) {
            return ParsedPayment(
                direction = PaymentDirection.IGNORED,
                amount = null,
                amountReliable = false,
                sender = "Unknown sender",
                app = app,
                shouldAnnounce = false,
                reason = "Notification text too short",
                signature = computeSignature(app, null, "unknown", trimmed)
            )
        }

        if (securityPatterns.any { it.containsMatchIn(trimmed) }) {
            return ParsedPayment(
                direction = PaymentDirection.IGNORED,
                amount = null,
                amountReliable = false,
                sender = "Unknown sender",
                app = app,
                shouldAnnounce = false,
                reason = "OTP/PIN security notification ignored",
                signature = computeSignature(app, null, "security", "ignored_sensitive")
            )
        }

        if (failedPendingPatterns.any { it.containsMatchIn(trimmed) }) {
            return ParsedPayment(
                direction = PaymentDirection.IGNORED,
                amount = null,
                amountReliable = false,
                sender = "Unknown sender",
                app = app,
                shouldAnnounce = false,
                reason = "Failed or pending alert ignored",
                signature = computeSignature(app, null, "failed", trimmed)
            )
        }

        if (promoPatterns.any { it.containsMatchIn(trimmed) }) {
            return ParsedPayment(
                direction = PaymentDirection.IGNORED,
                amount = null,
                amountReliable = false,
                sender = "Unknown sender",
                app = app,
                shouldAnnounce = false,
                reason = "Promotional or collect request ignored",
                signature = computeSignature(app, null, "promo", trimmed)
            )
        }

        val amount = extractReliableAmount(trimmed)
        val sender = extractSender(trimmed)
        val isRefund = refundPatterns.any { it.containsMatchIn(trimmed) }
        val isOutgoing = outgoingPatterns.any { it.containsMatchIn(trimmed) }
        val isIncoming = incomingPatterns.any { it.containsMatchIn(trimmed) }

        if (isOutgoing && !isRefund) {
            return ParsedPayment(
                direction = PaymentDirection.OUTGOING,
                amount = amount,
                amountReliable = amount != null,
                sender = sender,
                app = app,
                shouldAnnounce = false,
                reason = "Outgoing debit blocked from incoming announcement",
                signature = computeSignature(app, amount, sender, trimmed)
            )
        }

        if (isRefund) {
            return ParsedPayment(
                direction = PaymentDirection.REFUND,
                amount = amount,
                amountReliable = amount != null,
                sender = sender,
                app = app,
                shouldAnnounce = false,
                reason = "Refund logged without announcing as new payment",
                signature = computeSignature(app, amount, sender, trimmed)
            )
        }

        if (isIncoming) {
            if (amount == null) {
                return ParsedPayment(
                    direction = PaymentDirection.UNCLEAR,
                    amount = null,
                    amountReliable = false,
                    sender = sender,
                    app = app,
                    shouldAnnounce = false,
                    reason = "Amount is missing or conflicting — skipped guessing",
                    signature = computeSignature(app, null, sender, trimmed)
                )
            }
            return ParsedPayment(
                direction = PaymentDirection.INCOMING,
                amount = amount,
                amountReliable = true,
                sender = sender,
                app = app,
                shouldAnnounce = true,
                reason = "Incoming payment notification matched",
                signature = computeSignature(app, amount, sender, trimmed)
            )
        }

        return ParsedPayment(
            direction = PaymentDirection.IGNORED,
            amount = null,
            amountReliable = false,
            sender = sender,
            app = app,
            shouldAnnounce = false,
            reason = "Not an incoming payment notification",
            signature = computeSignature(app, null, sender, trimmed)
        )
    }

    private fun extractReliableAmount(text: String): Double? {
        val candidates = linkedSetOf<Double>()
        for (pattern in amountPatterns) {
            pattern.findAll(text).forEach { match ->
                val cleaned = match.groupValues[1].replace(",", "")
                val parsed = cleaned.toDoubleOrNull()
                if (parsed != null && parsed > 0.0 && parsed <= 100_000_000.0) {
                    candidates.add(Math.round(parsed * 100.0) / 100.0)
                }
            }
        }
        return if (candidates.size == 1) candidates.first() else null
    }

    private fun extractSender(text: String): String {
        val leading = Regex("^([A-Za-z][A-Za-z0-9 .&'-]{1,36}?)\\s+(?:paid\\s+you|sent\\s+you)\\b", RegexOption.IGNORE_CASE)
            .find(text)
        if (leading != null) return sanitizeSender(leading.groupValues[1])

        val trailing = Regex("\\b(?:from|by)\\s+([A-Za-z][A-Za-z0-9 .&'-]{1,36}?)(?:\\s+(?:via|on|in|to|using|ref|upi|txn|utr|at)|[.,;]|$)", RegexOption.IGNORE_CASE)
            .find(text)
        if (trailing != null) return sanitizeSender(trailing.groupValues[1])

        return "Unknown sender"
    }

    private fun sanitizeSender(raw: String): String {
        val cleaned = raw
            .replace(Regex("\\b(a/c|acct|account|bank|upi|ref|utr|txn|otp|pin)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\d{4,}"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (cleaned.length < 2) "Unknown sender" else cleaned.take(40)
    }

    fun computeSignature(app: PaymentApp, amount: Double?, sender: String, rawText: String): String {
        val normalized = rawText.lowercase().replace(Regex("\\s+"), " ").trim().take(48)
        val amtToken = amount?.let { "%.2f".format(it) } ?: "na"
        val senderToken = sender.lowercase().replace(Regex("\\s+"), "_").take(24)
        return "${app.name.lowercase()}|$amtToken|$senderToken|$normalized"
    }
}
