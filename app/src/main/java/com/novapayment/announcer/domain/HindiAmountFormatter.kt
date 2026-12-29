package com.novapayment.announcer.domain

import kotlin.math.floor
import kotlin.math.roundToLong

object HindiAmountFormatter {

    private val hindi0To99 = arrayOf(
        "शून्य", "एक", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ",
        "दस", "ग्यारह", "बारह", "तेरह", "चौदह", "पंद्रह", "सोलह", "सत्रह", "अठारह", "उन्नीस",
        "बीस", "इक्कीस", "बाईस", "तेईस", "चौबीस", "पच्चीस", "छब्बीस", "सत्ताईस", "अट्ठाईस", "उनतीस",
        "तीस", "इकतीस", "बत्तीस", "तैंतीस", "चौंतीस", "पैंतीस", "छत्तीस", "सैंतीस", "अड़तीस", "उनतालीस",
        "चालीस", "इकतालीस", "बयालीस", "तैंतालीस", "चवालीस", "पैंतालीस", "छियालीस", "सैंतालीस", "अड़तालीस", "उनचास",
        "पचास", "इक्यावन", "बावन", "तिरेपन", "चौवन", "पचपन", "छप्पन", "सत्तावन", "अट्ठावन", "उनसठ",
        "साठ", "इकसठ", "बासठ", "तिरेसठ", "चौंसठ", "पैंसठ", "छियासठ", "सड़सठ", "अड़सठ", "उनहत्तर",
        "सत्तर", "इकहत्तर", "बहत्तर", "तिहत्तर", "चौहत्तर", "पचहत्तर", "छिहत्तर", "सतहत्तर", "अठहत्तर", "उनासी",
        "अस्सी", "इक्यासी", "बयासी", "तिरासी", "चौरासी", "पचासी", "छियासी", "सतासी", "अठासी", "नवासी",
        "नब्बे", "इक्यानवे", "बानवे", "तिरानवे", "चौरानवे", "पचानवे", "छियानवे", "सत्तानवे", "अट्ठानवे", "निन्यानवे"
    )

    fun toHindiWords(amount: Double?): String {
        if (amount == null || !amount.isFinite() || amount < 0.0 || amount > 999_999_999.99) {
            return "अस्पष्ट राशि"
        }
        val roundedPaiseTotal = (amount * 100.0).roundToLong()
        val rupees = roundedPaiseTotal / 100L
        val paise = (roundedPaiseTotal % 100L).toInt()

        if (rupees == 0L && paise == 0) return "शून्य रुपये"

        val parts = mutableListOf<String>()
        if (rupees > 0L) parts.add("${integerToHindi(rupees)} रुपये")
        if (paise > 0) parts.add("${hindi0To99[paise]} पैसे")
        return parts.joinToString(" और ")
    }

    private fun integerToHindi(num: Long): String {
        if (num == 0L) return hindi0To99[0]
        var remaining = num
        val parts = mutableListOf<String>()

        val crore = remaining / 10_000_000L
        if (crore > 0L) {
            parts.add("${integerToHindi(crore)} करोड़")
            remaining %= 10_000_000L
        }
        val lakh = remaining / 100_000L
        if (lakh > 0L) {
            parts.add("${hindi0To99[lakh.toInt()]} लाख")
            remaining %= 100_000L
        }
        val thousand = remaining / 1_000L
        if (thousand > 0L) {
            parts.add("${hindi0To99[thousand.toInt()]} हज़ार")
            remaining %= 1_000L
        }
        val hundred = remaining / 100L
        if (hundred > 0L) {
            parts.add("${hindi0To99[hundred.toInt()]} सौ")
            remaining %= 100L
        }
        if (remaining > 0L) {
            parts.add(hindi0To99[remaining.toInt()])
        }
        return parts.joinToString(" ").trim()
    }

    fun formatInrDisplay(amount: Double?): String {
        if (amount == null || !amount.isFinite() || amount < 0.0) return "Unclear"
        return if (amount == floor(amount)) {
            "₹${amount.toLong()}"
        } else {
            "₹${"%.2f".format(amount)}"
        }
    }
}
