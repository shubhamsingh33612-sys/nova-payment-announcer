package com.nova.paymentannouncer

import com.nova.paymentannouncer.data.DuplicateGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateGuardTest {

    @Test
    fun suppressesDuplicateInsideWindowAndAllowsAfterExpiry() {
        var fakeNow = 10_000L
        val guard = DuplicateGuard(clockMillis = { fakeNow })

        assertTrue(guard.shouldAnnounce("fp_abc", "notif_1", windowSeconds = 30))
        fakeNow += 10_000L
        assertFalse(guard.shouldAnnounce("fp_abc", "notif_1", windowSeconds = 30))
        fakeNow += 5_000L
        assertFalse(guard.shouldAnnounce("fp_abc", "notif_2", windowSeconds = 30))
        fakeNow += 20_000L
        assertTrue(guard.shouldAnnounce("fp_abc", "notif_3", windowSeconds = 30))
    }

    @Test
    fun allowsDifferentFingerprintsImmediately() {
        val guard = DuplicateGuard(clockMillis = { 50_000L })
        assertTrue(guard.shouldAnnounce("fp_1", "k_1", windowSeconds = 45))
        assertTrue(guard.shouldAnnounce("fp_2", "k_2", windowSeconds = 45))
    }
}
