package com.novapayment.announcer.domain

import com.novapayment.announcer.data.PaymentApp

data class RenderedAnnouncement(
    val displayText: String,
    val speechText: String
)

/**
 * Maintains separate displayText and speechText.
 * Keeps "PhonePe" on screen while pronouncing it as "फोनपे" for Hindi TTS only.
 * Leaves all other UPI app names completely unchanged.
 */
object SpeechFormatter {

    private val phonePeRegex = Regex("\\bphone\\s*pe\\b", RegexOption.IGNORE_CASE)

    fun applyHindiPronunciation(text: String): String =
        phonePeRegex.replace(text, "फोनपे")

    fun renderHindi(
        app: PaymentApp,
        sender: String,
        amount: Double?
    ): RenderedAnnouncement {
        val amountWords = HindiAmountFormatter.toHindiWords(amount)
        val display = "${app.displayName} पर $sender से $amountWords प्राप्त हुए।"
        return RenderedAnnouncement(
            displayText = display,
            speechText = applyHindiPronunciation(display)
        )
    }

    fun renderEnglish(
        app: PaymentApp,
        sender: String,
        amount: Double?
    ): RenderedAnnouncement {
        val amtText = HindiAmountFormatter.formatInrDisplay(amount)
        val display = "Received $amtText on ${app.displayName} from $sender."
        return RenderedAnnouncement(
            displayText = display,
            speechText = display
        )
    }
}
