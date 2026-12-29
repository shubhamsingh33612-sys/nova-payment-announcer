package com.novapayment.announcer

import com.novapayment.announcer.data.PaymentAlertRecord
import com.novapayment.announcer.data.PaymentApp
import com.novapayment.announcer.data.PaymentDirection
import com.novapayment.announcer.data.VoiceDescriptor
import com.novapayment.announcer.data.VoiceGender
import com.novapayment.announcer.domain.DuplicateDetector
import com.novapayment.announcer.domain.VoiceMatchResult
import com.novapayment.announcer.domain.VoiceSelector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSelectorAndDuplicateTest {

    private val femaleHindi = VoiceDescriptor(
        name = "hi-in-x-hia-local",
        languageTag = "hi-IN",
        isNetworkRequired = false
    )
    private val maleHindi = VoiceDescriptor(
        name = "hi-in-x-hid-local",
        languageTag = "hi-IN",
        isNetworkRequired = false
    )

    @Test
    fun detectsAndroidHindiMaleAndFemaleVoices() {
        assertEquals(VoiceGender.FEMALE, VoiceSelector.detectGender(femaleHindi))
        assertEquals(VoiceGender.MALE, VoiceSelector.detectGender(maleHindi))
    }

    @Test
    fun selectsMaleHindiVoiceWhenAvailable() {
        val result = VoiceSelector.selectStrict(
            available = listOf(femaleHindi, maleHindi),
            languagePrefix = "hi",
            preferredVoiceName = "",
            preferredGender = VoiceGender.MALE
        )
        assertEquals(VoiceMatchResult.Status.MATCHED, result.status)
        assertEquals(maleHindi.name, result.voice?.name)
    }

    @Test
    fun neverFallsBackToFemaleWhenMaleVoiceIsMissing() {
        val result = VoiceSelector.selectStrict(
            available = listOf(femaleHindi),
            languagePrefix = "hi",
            preferredVoiceName = "",
            preferredGender = VoiceGender.MALE
        )
        assertEquals(VoiceMatchResult.Status.MISSING_GENDER, result.status)
        assertNull(result.voice)
    }

    @Test
    fun blocksConflictingManuallySavedFemaleVoiceWhenMaleIsSelected() {
        val result = VoiceSelector.selectStrict(
            available = listOf(femaleHindi, maleHindi),
            languagePrefix = "hi",
            preferredVoiceName = femaleHindi.name,
            preferredGender = VoiceGender.MALE
        )
        assertEquals(VoiceMatchResult.Status.MISSING_GENDER, result.status)
        assertNull(result.voice)
    }

    @Test
    fun reportsMissingLanguageWhenNoHindiVoiceExists() {
        val englishOnly = listOf(
            VoiceDescriptor("en-us-samantha", "en-US", false)
        )
        val result = VoiceSelector.selectStrict(
            available = englishOnly,
            languagePrefix = "hi",
            preferredVoiceName = "",
            preferredGender = VoiceGender.AUTO
        )
        assertEquals(VoiceMatchResult.Status.MISSING_LANGUAGE, result.status)
        assertNull(result.voice)
    }

    @Test
    fun suppressesDuplicateInsideWindowAndAllowsAfterExpiry() {
        val now = 1_700_000_000_000L
        val sig = "phonepe|1250.00|rahul|received"
        val existing = listOf(
            PaymentAlertRecord(
                id = "1",
                timestampMs = now,
                amount = 1250.0,
                amountReliable = true,
                sender = "Rahul",
                app = PaymentApp.PHONEPE,
                direction = PaymentDirection.INCOMING,
                displayText = "PhonePe",
                rawText = "Received 1250",
                announced = true,
                signature = sig
            )
        )
        assertTrue(DuplicateDetector.isDuplicate(sig, now + 30_000L, existing, 60))
        assertFalse(DuplicateDetector.isDuplicate(sig, now + 75_000L, existing, 60))
    }
}
