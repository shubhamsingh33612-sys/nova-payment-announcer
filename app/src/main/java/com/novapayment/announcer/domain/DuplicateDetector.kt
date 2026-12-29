package com.novapayment.announcer.domain

import com.novapayment.announcer.data.PaymentAlertRecord

object DuplicateDetector {

    fun isDuplicate(
        candidateSignature: String,
        candidateTimestampMs: Long,
        existing: List<PaymentAlertRecord>,
        windowSeconds: Int
    ): Boolean {
        val windowMs = windowSeconds.coerceAtLeast(5) * 1000L
        return existing.any { record ->
            record.signature == candidateSignature &&
                kotlin.math.abs(candidateTimestampMs - record.timestampMs) <= windowMs
        }
    }
}
