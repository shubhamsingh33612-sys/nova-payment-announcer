package com.novapayment.announcer

import com.novapayment.announcer.data.PaymentApp
import com.novapayment.announcer.data.PaymentDirection
import com.novapayment.announcer.domain.PaymentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentParserTest {

    @Test
    fun parsesIncomingPhonePePayment() {
        val result = PaymentParser.parse(
            "Received ₹1,250 from Rahul Sharma via PhonePe UPI.",
            "com.phonepe.app"
        )
        assertEquals(PaymentDirection.INCOMING, result.direction)
        assertEquals(PaymentApp.PHONEPE, result.app)
        assertEquals(1250.0, result.amount!!, 0.001)
        assertEquals("Rahul Sharma", result.sender)
        assertTrue(result.shouldAnnounce)
    }

    @Test
    fun parsesIncomingGooglePayPayment() {
        val result = PaymentParser.parse(
            "Ananya Verma paid you Rs. 450.00 on Google Pay.",
            "com.google.android.apps.nbu.paisa.user"
        )
        assertEquals(PaymentDirection.INCOMING, result.direction)
        assertEquals(PaymentApp.GOOGLE_PAY, result.app)
        assertEquals("Ananya Verma", result.sender)
        assertEquals(450.0, result.amount!!, 0.001)
        assertTrue(result.shouldAnnounce)
    }

    @Test
    fun blocksOutgoingDebitNotification() {
        val result = PaymentParser.parse(
            "Paid ₹890 to Metro Retail via Paytm UPI. Debited from bank.",
            "net.one97.paytm"
        )
        assertEquals(PaymentDirection.OUTGOING, result.direction)
        assertFalse(result.shouldAnnounce)
    }

    @Test
    fun blocksOtpAndPinMessages() {
        val result = PaymentParser.parse(
            "Your OTP is 482910 for UPI PIN reset. Do not share with anyone."
        )
        assertEquals(PaymentDirection.IGNORED, result.direction)
        assertFalse(result.shouldAnnounce)
    }

    @Test
    fun refusesToGuessConflictingAmounts() {
        val result = PaymentParser.parse(
            "UPI alert received: ₹500 or ₹5,000 balance updated"
        )
        assertEquals(PaymentDirection.UNCLEAR, result.direction)
        assertNull(result.amount)
        assertFalse(result.amountReliable)
        assertFalse(result.shouldAnnounce)
    }

    @Test
    fun ignoresMalformedShortText() {
        val result = PaymentParser.parse("Hi")
        assertEquals(PaymentDirection.IGNORED, result.direction)
        assertFalse(result.shouldAnnounce)
    }
}
