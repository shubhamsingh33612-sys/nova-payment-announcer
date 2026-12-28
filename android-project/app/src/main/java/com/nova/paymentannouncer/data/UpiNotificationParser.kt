package com.nova.paymentannouncer.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.util.Locale

/**
 * Pure Kotlin parser that inspects notifications strictly from supported UPI apps.
 *
 * Safety principles:
 * 1. Never announce arbitrary notifications or OTP / PIN / banking security messages.
 * 2. Never announce outgoing / sent / debited payments as received payments.
 * 3. Reject collect requests, failed transactions, pending alerts, and cashback promos.
 * 4. Refuse to guess amounts when zero or multiple conflicting amounts appear.
 */
object UpiNotificationParser {

    // Maximum plausible single UPI alert cap for sanity guard (₹10,00,000)
    private val MAX_REASONABLE_AMOUNT = BigDecimal("1000000.00")

    private val sensitivePatterns = listOf(
        Regex("\\botp\\b", RegexOption.IGNORE_CASE),
        Regex("\\bone[\\s-]?time[\\s-]?password\\b", RegexOption.IGNORE_CASE),
        Regex("\\bupi\\s*pin\\b", RegexOption.IGNORE_CASE),
        Regex("\\bmpin\\b", RegexOption.IGNORE_CASE),
        Regex("\\bcvv\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpassword\\b", RegexOption.IGNORE_CASE),
        Regex("\\bverification\\s*code\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdo\\s*not\\s*share\\b", RegexOption.IGNORE_CASE),
        Regex("\\blogin\\s*(code|alert|attempt)\\b", RegexOption.IGNORE_CASE)
    )

    private val promoPatterns = listOf(
        Regex("\\bcashback\\b", RegexOption.IGNORE_CASE),
        Regex("\\bscratch\\s*card\\b", RegexOption.IGNORE_CASE),
        Regex("\\breward(s)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bcoupon\\b", RegexOption.IGNORE_CASE),
        Regex("\\bvoucher\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdiscount\\b", RegexOption.IGNORE_CASE),
        Regex("\\boffer\\b", RegexOption.IGNORE_CASE),
        Regex("\\bwin\\s+(up\\s*to|rs|₹)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bearn\\s+(up\\s*to|rs|₹)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bget\\s+up\\s*to\\b", RegexOption.IGNORE_CASE),
        Regex("\\bflat\\s+(rs\\.?|inr|₹)\\b", RegexOption.IGNORE_CASE),
        Regex("\\bbill\\s+(reminder|due)\\b", RegexOption.IGNORE_CASE)
    )

    private val outgoingPatterns = listOf(
        Regex("\\bpaid\\s+(to|rs|inr|₹|\\d)", RegexOption.IGNORE_CASE),
        Regex("\\byou\\s+paid\\b", RegexOption.IGNORE_CASE),
        Regex("\\bsent\\s+(to|rs|inr|₹|\\d)", RegexOption.IGNORE_CASE),
        Regex("\\byou\\s+sent\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdebited\\b", RegexOption.IGNORE_CASE),
        Regex("\\bwithdrawn\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpayment\\s+successful\\s+to\\b", RegexOption.IGNORE_CASE),
        Regex("\\btransfer(red)?\\s+to\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdeducted\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpurchase(d)?\\b", RegexOption.IGNORE_CASE),
        Regex("\\bautopay\\s+debited\\b", RegexOption.IGNORE_CASE),
        Regex("भुकतान\\s*किया|भुगतान\\s*किया|भेजे|काटे\\s*गए|डेबिट", RegexOption.IGNORE_CASE)
    )

    private val requestOrPendingPatterns = listOf(
        Regex("\\brequested\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpayment\\s+request\\b", RegexOption.IGNORE_CASE),
        Regex("\\bcollect\\s+request\\b", RegexOption.IGNORE_CASE),
        Regex("\\bhas\\s+sent\\s+a\\s+request\\b", RegexOption.IGNORE_CASE),
        Regex("\\bapprove\\s+to\\s+pay\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpending\\b", RegexOption.IGNORE_CASE),
        Regex("\\bfailed\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdeclined\\b", RegexOption.IGNORE_CASE),
        Regex("\\bcancelled\\b", RegexOption.IGNORE_CASE),
        Regex("\\bexpired\\b", RegexOption.IGNORE_CASE),
        Regex("\\bwill\\s+be\\s+credited\\b", RegexOption.IGNORE_CASE),
        Regex("\\brefund\\s+initiated\\b", RegexOption.IGNORE_CASE),
        Regex("अनुरोध|लंबित|विफल", RegexOption.IGNORE_CASE)
    )

    private val incomingPatterns = listOf(
        Regex("\\breceived\\b", RegexOption.IGNORE_CASE),
        Regex("\\bcredited\\b", RegexOption.IGNORE_CASE),
        Regex("\\bhas\\s+paid\\s+you\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpaid\\s+you\\b", RegexOption.IGNORE_CASE),
        Regex("\\bsent\\s+you\\b", RegexOption.IGNORE_CASE),
        Regex("\\bdeposited\\b", RegexOption.IGNORE_CASE),
        Regex("\\bmoney\\s+received\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpayment\\s+received\\b", RegexOption.IGNORE_CASE),
        Regex("प्राप्त\\s*हुए|प्राप्त\\s*हुआ|जमा\\s*हुए|जमा\\s*किए|क्रेडिट\\s*हुए", RegexOption.IGNORE_CASE)
    )

    // Matches ₹500, ₹ 1,250.50, Rs. 500, Rs 250, INR 100.00, etc.
    private val currencyAmountRegex = Regex(
        "(?:₹|rs\\.?|inr)\\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE
    )

    private val senderFromPatterns = listOf(
        Regex("^(.*?)\\s+(?:paid|sent)\\s+you\\b", RegexOption.IGNORE_CASE),
        Regex("\\bfrom\\s+([A-Za-z][A-Za-z0-9\\s.&]{1,36}?)(?:\\s+(?:via|on|to|in|upi|ref|utr)\\b|[.,!]|$)", RegexOption.IGNORE_CASE),
        Regex("\\breceived\\s+(?:₹|rs\\.?|inr)?\\s*[0-9,.]+\\s+from\\s+([A-Za-z][A-Za-z0-9\\s.&]{1,36})", RegexOption.IGNORE_CASE)
    )

    fun parse(
        packageName: String,
        title: String,
        text: String,
        enabledPackages: Set<String> = SupportedUpiApps.defaultEnabledPackages
    ): ParseDecision {
        val app = SupportedUpiApps.findByPackage(packageName)
            ?: return ParseDecision.Ignored(IgnoreReason.UNSUPPORTED_APP)

        if (packageName !in enabledPackages) {
            return ParseDecision.Ignored(IgnoreReason.UNSUPPORTED_APP)
        }

        val cleanTitle = title.trim()
        val cleanText = text.trim()
        val combined = listOf(cleanTitle, cleanText)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (combined.isEmpty()) {
            return ParseDecision.Ignored(IgnoreReason.EMPTY_TEXT)
        }

        // Security & anti-noise gates run BEFORE amount extraction
        if (sensitivePatterns.any { it.containsMatchIn(combined) }) {
            return ParseDecision.Ignored(IgnoreReason.SENSITIVE_CREDENTIAL)
        }
        if (promoPatterns.any { it.containsMatchIn(combined) }) {
            return ParseDecision.Ignored(IgnoreReason.PROMOTIONAL_OR_OFFER)
        }
        if (requestOrPendingPatterns.any { it.containsMatchIn(combined) }) {
            return ParseDecision.Ignored(IgnoreReason.COLLECT_OR_PENDING)
        }

        // Reject outgoing payments explicitly. Note: "paid you" / "sent you" are incoming,
        // so check incoming phrasing first for those specific English phrases.
        val hasDirectPaidYou = Regex("\\b(paid|sent)\\s+you\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(combined)
        if (!hasDirectPaidYou && outgoingPatterns.any { it.containsMatchIn(combined) }) {
            return ParseDecision.Ignored(IgnoreReason.OUTGOING_OR_DEBIT)
        }

        if (incomingPatterns.none { it.containsMatchIn(combined) }) {
            return ParseDecision.Ignored(IgnoreReason.NO_CREDIT_INTENT)
        }

        val amount = extractUnambiguousAmount(combined)
            ?: return ParseDecision.Ignored(IgnoreReason.UNCLEAR_OR_MISSING_AMOUNT)

        val sender = extractSender(cleanTitle, cleanText)
        val fingerprint = computeFingerprint(packageName, amount, sender, combined)

        return ParseDecision.IncomingPayment(
            app = app,
            amount = amount,
            senderName = sender,
            rawTitle = cleanTitle,
            rawText = cleanText,
            fingerprint = fingerprint
        )
    }

    /**
     * Extracts exactly one unambiguous positive rupee amount.
     * If two different currency amounts appear (for example balance + payment amount
     * in a confusing sentence), returns null instead of guessing.
     */
    internal fun extractUnambiguousAmount(combined: String): BigDecimal? {
        val cleaned = combined
            // Strip reference / balance clauses so "Avl Bal ₹9,500" does not conflict with received amount
            .replace(Regex("(?:avl\\.?|available|updated|total)\\s*bal(?:ance)?\\s*(?:is|:)?\\s*(?:₹|rs\\.?|inr)?\\s*[0-9,]+(?:\\.[0-9]{1,2})?", RegexOption.IGNORE_CASE), " ")

        val distinctAmounts = currencyAmountRegex.findAll(cleaned)
            .mapNotNull { match ->
                val raw = match.groupValues[1].replace(",", "")
                try {
                    BigDecimal(raw).setScale(2, RoundingMode.HALF_UP)
                } catch (_: NumberFormatException) {
                    null
                }
            }
            .filter { it > BigDecimal.ZERO && it <= MAX_REASONABLE_AMOUNT }
            .toSet()

        return if (distinctAmounts.size == 1) distinctAmounts.first() else null
    }

    private fun extractSender(title: String, text: String): String? {
        val candidates = listOf(title, text)
        for (source in candidates) {
            if (source.isBlank()) continue
            for (pattern in senderFromPatterns) {
                val found = pattern.find(source)?.groupValues?.getOrNull(1)?.trim()
                if (!found.isNullOrBlank()) {
                    val sanitized = found
                        .replace(Regex("^(?:rs\\.?|inr|₹|money|payment|you)\\s*", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (sanitized.length in 2..36 && !sanitized.equals("bank", ignoreCase = true)) {
                        return sanitized
                    }
                }
            }
        }
        return null
    }

    private fun computeFingerprint(
        packageName: String,
        amount: BigDecimal,
        sender: String?,
        combined: String
    ): String {
        val seed = listOf(
            packageName,
            amount.toPlainString(),
            sender?.lowercase(Locale.ROOT).orEmpty(),
            combined.lowercase(Locale.ROOT).take(120)
        ).joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
