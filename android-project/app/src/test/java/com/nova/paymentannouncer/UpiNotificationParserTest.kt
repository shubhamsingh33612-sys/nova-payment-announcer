package com.nova.paymentannouncer

import com.nova.paymentannouncer.data.IgnoreReason
import com.nova.paymentannouncer.data.ParseDecision
import com.nova.paymentannouncer.data.UpiNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class UpiNotificationParserTest {

    @Test
    fun detectsPhonePeIncomingPayment() {
        val result = UpiNotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "Money Received",
            text = "Received ₹500 from Rahul Sharma via UPI"
        )
        assertTrue(result is ParseDecision.IncomingPayment)
        val payment = result as ParseDecision.IncomingPayment
        assertEquals(BigDecimal("500.00"), payment.amount)
        assertEquals("PhonePe", payment.app.displayName)
        assertEquals("Rahul Sharma", payment.senderName)
    }

    @Test
    fun detectsGooglePayPaidYou() {
        val result = UpiNotificationParser.parse(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Ananya Verma paid you ₹1,250.50",
            text = "Credited to your linked bank account"
        )
        assertTrue(result is ParseDecision.IncomingPayment)
        val payment = result as ParseDecision.IncomingPayment
        assertEquals(BigDecimal("1250.50"), payment.amount)
        assertEquals("Google Pay", payment.app.displayName)
    }

    @Test
    fun rejectsOutgoingPaymentAsIncoming() {
        val result = UpiNotificationParser.parse(
            packageName = "net.one97.paytm",
            title = "Payment Successful",
            text = "You paid ₹750 to Metro Grocery Store"
        )
        assertTrue(result is ParseDecision.Ignored)
        assertEquals(IgnoreReason.OUTGOING_OR_DEBIT, (result as ParseDecision.Ignored).reason)
    }

    @Test
    fun rejectsOtpAndPinMessages() {
        val result = UpiNotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "Security Alert",
            text = "Your OTP is 482193. Do not share UPI PIN for ₹500 request."
        )
        assertTrue(result is ParseDecision.Ignored)
        assertEquals(IgnoreReason.SENSITIVE_CREDENTIAL, (result as ParseDecision.Ignored).reason)
    }

    @Test
    fun rejectsCollectRequest() {
        val result = UpiNotificationParser.parse(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Payment Request",
            text = "Vikram requested ₹300 from you. Approve to pay."
        )
        assertTrue(result is ParseDecision.Ignored)
        assertEquals(IgnoreReason.COLLECT_OR_PENDING, (result as ParseDecision.Ignored).reason)
    }

    @Test
    fun rejectsPromotionalCashback() {
        val result = UpiNotificationParser.parse(
            packageName = "net.one97.paytm",
            title = "Cashback unlocked!",
            text = "Win up to ₹100 cashback received on your scratch card"
        )
        assertTrue(result is ParseDecision.Ignored)
        assertEquals(IgnoreReason.PROMOTIONAL_OR_OFFER, (result as ParseDecision.Ignored).reason)
    }

    @Test
    fun refusesToGuessWhenMultipleConflictingAmountsAppear() {
        val result = UpiNotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "Received payment",
            text = "Received ₹200 or ₹350 adjustment confirmed"
        )
        assertTrue(result is ParseDecision.Ignored)
        assertEquals(IgnoreReason.UNCLEAR_OR_MISSING_AMOUNT, (result as ParseDecision.Ignored).reason)
    }

    @Test
    fun ignoresUnsupportedAppNotifications() {
        val result = UpiNotificationParser.parse(
            packageName = "com.random.messaging",
            title = "Payment received",
            text = "Received ₹999 from Friend"
        )
        assertTrue(result is ParseDecision.Ignored)
        assertEquals(IgnoreReason.UNSUPPORTED_APP, (result as ParseDecision.Ignored).reason)
    }
}
