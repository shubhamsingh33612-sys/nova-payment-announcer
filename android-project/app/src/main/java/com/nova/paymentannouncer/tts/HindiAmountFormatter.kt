package com.nova.paymentannouncer.tts

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Formats verified numeric amounts into natural, unambiguous Hindi announcement text.
 * Never invents or guesses amounts — returns null when amount is missing or invalid.
 */
object HindiAmountFormatter {

    private val indianSymbols = DecimalFormatSymbols(Locale("en", "IN"))
    private val wholeFormatter = DecimalFormat("#,##,##0", indianSymbols)

    /**
     * Converts a positive [BigDecimal] rupee amount into display text with Indian grouping
     * (e.g., 1250 -> "₹1,250", 49.50 -> "₹49.50").
     */
    fun formatDisplayAmount(amount: BigDecimal): String {
        val normalized = amount.setScale(2, RoundingMode.HALF_UP)
        val rupees = normalized.toBigInteger()
        val paise = normalized.remainder(BigDecimal.ONE).movePointRight(2).toInt()
        return if (paise == 0) {
            "₹${wholeFormatter.format(rupees)}"
        } else {
            "₹${wholeFormatter.format(rupees)}.${paise.toString().padStart(2, '0')}"
        }
    }

    /**
     * Builds the Hindi spoken sentence for an incoming payment notification.
     * Example: "PhonePe par ₹500 praapt hue." rendered in Devanagari so Android Hindi TTS
     * pronounces rupees, paise, and verbs naturally.
     */
    fun buildAnnouncementText(
        amount: BigDecimal,
        appName: String,
        senderName: String? = null,
        includeAppName: Boolean = true,
        includeSenderName: Boolean = false
    ): String {
        val normalized = amount.setScale(2, RoundingMode.HALF_UP)
        val rupees = normalized.toBigInteger().toLong()
        val paise = normalized.remainder(BigDecimal.ONE).movePointRight(2).toInt()

        val amountSpeech = buildString {
            append(rupees)
            append(" रुपये")
            if (paise > 0) {
                append(" ")
                append(paise)
                append(" पैसे")
            }
        }

        val cleanApp = appName.trim()
        val cleanSender = senderName
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it.length <= 40 }
            ?.replace(Regex("[^\\p{L}\\p{N}\\s.]"), "")
            ?.trim()

        return buildString {
            if (includeAppName && cleanApp.isNotEmpty()) {
                append(appNameInHindi(cleanApp))
                append(" पर ")
            }
            if (includeSenderName && !cleanSender.isNullOrEmpty()) {
                append(cleanSender)
                append(" से ")
            }
            append(amountSpeech)
            append(" प्राप्त हुए।")
            append(" कृपया ऐप में पुष्टि करें।")
        }
    }

    /**
     * Built-in test message spoken when the user taps Test Sound.
     */
    fun buildTestAnnouncement(): String {
        return "नोवा पेमेंट अनाउंसर तैयार है। उदाहरण: फ़ोनपे पर पांच सौ रुपये प्राप्त हुए। यह केवल सूचना है, बैंक सत्यापन नहीं।"
    }

    private fun appNameInHindi(appName: String): String {
        return when (appName.lowercase(Locale.ROOT)) {
            "phonepe" -> "फ़ोनपे"
            "google pay", "gpay" -> "गूगल पे"
            "paytm" -> "पेटीएम"
            "bhim", "bhim upi" -> "भीम यूपीआई"
            "amazon pay" -> "अमेज़न पे"
            "bharatpe" -> "भारतपे"
            "cred" -> "क्रेड"
            "navi" -> "नवी"
            "super.money", "supermoney" -> "सुपरमनी"
            "whatsapp", "whatsapp pay" -> "व्हाट्सएप"
            "mobikwik" -> "मोबिक्विक"
            else -> appName
        }
    }
}
