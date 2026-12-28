package com.nova.paymentannouncer

import com.nova.paymentannouncer.tts.HindiAmountFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class HindiAmountFormatterTest {

    @Test
    fun formatsIndianGroupingDisplayAmounts() {
        assertEquals("₹500", HindiAmountFormatter.formatDisplayAmount(BigDecimal("500")))
        assertEquals("₹1,250.50", HindiAmountFormatter.formatDisplayAmount(BigDecimal("1250.5")))
        assertEquals("₹1,00,000", HindiAmountFormatter.formatDisplayAmount(BigDecimal("100000")))
    }

    @Test
    fun buildsHindiAnnouncementWithAppAndPaise() {
        val text = HindiAmountFormatter.buildAnnouncementText(
            amount = BigDecimal("245.50"),
            appName = "PhonePe",
            includeAppName = true,
            includeSenderName = false
        )
        assertTrue(text.contains("फ़ोनपे"))
        assertTrue(text.contains("245 रुपये 50 पैसे"))
        assertTrue(text.contains("प्राप्त हुए"))
    }

    @Test
    fun buildsTestAnnouncementWithSafetyNote() {
        val text = HindiAmountFormatter.buildTestAnnouncement()
        assertTrue(text.contains("नोवा"))
        assertTrue(text.contains("बैंक सत्यापन नहीं"))
    }
}
