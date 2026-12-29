package com.novapayment.announcer

import com.novapayment.announcer.data.PaymentApp
import com.novapayment.announcer.domain.HindiAmountFormatter
import com.novapayment.announcer.domain.SpeechFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HindiFormatterAndPronunciationTest {

    @Test
    fun formatsThousandAmountInHindi() {
        assertEquals("एक हज़ार दो सौ पचास रुपये", HindiAmountFormatter.toHindiWords(1250.0))
    }

    @Test
    fun formatsLakhAmountInHindi() {
        assertEquals("एक लाख पच्चीस हज़ार रुपये", HindiAmountFormatter.toHindiWords(125000.0))
    }

    @Test
    fun formatsPaiseDecimalsInHindi() {
        assertEquals("चार सौ पचास रुपये और पचास पैसे", HindiAmountFormatter.toHindiWords(450.5))
    }

    @Test
    fun returnsUnclearForNullAmount() {
        assertEquals("अस्पष्ट राशि", HindiAmountFormatter.toHindiWords(null))
    }

    @Test
    fun keepsPhonePeInDisplayTextAndSpeaksHindiPronunciation() {
        val rendered = SpeechFormatter.renderHindi(PaymentApp.PHONEPE, "Rahul Sharma", 500.0)
        assertTrue(rendered.displayText.contains("PhonePe"))
        assertFalse(rendered.displayText.contains("फोनपे"))
        assertTrue(rendered.speechText.contains("फोनपे"))
        assertFalse(rendered.speechText.contains("PhonePe"))
    }

    @Test
    fun leavesEnglishSpeechAndOtherAppsUnchanged() {
        val enRendered = SpeechFormatter.renderEnglish(PaymentApp.PHONEPE, "Rahul Sharma", 500.0)
        assertTrue(enRendered.speechText.contains("PhonePe"))
        assertFalse(enRendered.speechText.contains("फोनपे"))

        val others = "Google Pay Paytm BHIM Amazon Pay WhatsApp Pay"
        assertEquals(others, SpeechFormatter.applyHindiPronunciation(others))
    }
}
