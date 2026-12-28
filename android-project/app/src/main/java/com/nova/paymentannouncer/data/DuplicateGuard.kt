package com.nova.paymentannouncer.data

import java.util.concurrent.ConcurrentHashMap

/**
 * Suppresses duplicate announcements caused by grouped notification summaries,
 * rapid status updates, or re-posted notifications with the same content fingerprint.
 */
class DuplicateGuard(
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val seenFingerprints = ConcurrentHashMap<String, Long>()

    @Synchronized
    fun shouldAnnounce(
        fingerprint: String,
        notificationKey: String,
        windowSeconds: Int
    ): Boolean {
        val now = clockMillis()
        val windowMs = windowSeconds.coerceIn(5, 300) * 1000L

        pruneExpired(now, windowMs)

        val keyToken = "key:$notificationKey|$fingerprint"
        val lastFingerprintAt = seenFingerprints[fingerprint]
        val lastKeyAt = seenFingerprints[keyToken]

        if (lastFingerprintAt != null && (now - lastFingerprintAt) < windowMs) {
            return false
        }
        if (lastKeyAt != null && (now - lastKeyAt) < windowMs) {
            return false
        }

        seenFingerprints[fingerprint] = now
        seenFingerprints[keyToken] = now
        return true
    }

    fun clear() {
        seenFingerprints.clear()
    }

    private fun pruneExpired(now: Long, maxAgeMs: Long) {
        val iterator = seenFingerprints.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if ((now - entry.value) > maxAgeMs) {
                iterator.remove()
            }
        }
    }
}
