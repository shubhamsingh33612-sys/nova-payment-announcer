package com.novapayment.announcer.domain

import com.novapayment.announcer.data.VoiceDescriptor
import com.novapayment.announcer.data.VoiceGender

data class VoiceMatchResult(
    val voice: VoiceDescriptor?,
    val status: Status,
    val detectedGender: VoiceGender,
    val reason: String
) {
    enum class Status { MATCHED, MISSING_LANGUAGE, MISSING_GENDER }
}

/**
 * Strict TTS voice matcher checking explicit Voice.features gender metadata and
 * known Android Google TTS / OEM identifiers. Never silently falls back to the
 * opposite gender when Male or Female is explicitly requested.
 */
object VoiceSelector {

    private val femaleTokens = Regex("\\b(female|woman|girl|feminine|gender=female|swara|neerja|heera|kalpana|aditi|raveena|priya|veena|samantha|victoria|karen|zira|aria|jenny)\\b")
    private val maleTokens = Regex("\\b(male|man|boy|masculine|gender=male|madhur|prabhat|hemant|ravi|rishi|arjun|aarav|kabir|david|mark|daniel|george|alex|guy)\\b")
    private val googleHindiFemaleIds = Regex("hi-in-x-(hia|hif)")
    private val googleHindiMaleIds = Regex("hi-in-x-(hib|hid|hie)")

    fun detectGender(voice: VoiceDescriptor): VoiceGender {
        val featureText = voice.features.joinToString(" ").lowercase()
        val label = "${voice.name} $featureText".lowercase()

        if (femaleTokens.containsMatchIn(label) || googleHindiFemaleIds.containsMatchIn(label)) {
            return VoiceGender.FEMALE
        }
        if (maleTokens.containsMatchIn(label) || googleHindiMaleIds.containsMatchIn(label)) {
            return VoiceGender.MALE
        }
        return VoiceGender.AUTO
    }

    fun selectStrict(
        available: List<VoiceDescriptor>,
        languagePrefix: String,
        preferredVoiceName: String,
        preferredGender: VoiceGender
    ): VoiceMatchResult {
        val langLabel = if (languagePrefix.equals("hi", ignoreCase = true)) "Hindi" else "English"
        if (available.isEmpty()) {
            return VoiceMatchResult(
                voice = null,
                status = VoiceMatchResult.Status.MISSING_LANGUAGE,
                detectedGender = VoiceGender.AUTO,
                reason = "No $langLabel TTS voices are available. Please install a $langLabel voice pack."
            )
        }

        if (preferredVoiceName.isNotBlank()) {
            val exact = available.firstOrNull { it.name == preferredVoiceName }
            if (exact != null) {
                val langOk = exact.languageTag.lowercase().startsWith(languagePrefix.lowercase())
                val detected = detectGender(exact)
                if (!langOk) {
                    return VoiceMatchResult(
                        voice = null,
                        status = VoiceMatchResult.Status.MISSING_LANGUAGE,
                        detectedGender = detected,
                        reason = "Selected voice ${exact.name} is not compatible with $langLabel."
                    )
                }
                if (preferredGender != VoiceGender.AUTO &&
                    detected != VoiceGender.AUTO &&
                    detected != preferredGender
                ) {
                    return VoiceMatchResult(
                        voice = null,
                        status = VoiceMatchResult.Status.MISSING_GENDER,
                        detectedGender = detected,
                        reason = "Selected voice ${exact.name} is ${detected.label}, not ${preferredGender.label}. Choose a ${preferredGender.label} $langLabel voice or switch to Auto."
                    )
                }
                return VoiceMatchResult(
                    voice = exact,
                    status = VoiceMatchResult.Status.MATCHED,
                    detectedGender = detected,
                    reason = "Applied selected $langLabel voice ${exact.name}."
                )
            }
        }

        val matchingLang = available.filter {
            it.languageTag.lowercase().startsWith(languagePrefix.lowercase())
        }
        if (matchingLang.isEmpty()) {
            return VoiceMatchResult(
                voice = null,
                status = VoiceMatchResult.Status.MISSING_LANGUAGE,
                detectedGender = VoiceGender.AUTO,
                reason = "No $langLabel TTS voice is installed on this device."
            )
        }

        if (preferredGender != VoiceGender.AUTO) {
            val genderMatch = matchingLang.firstOrNull { detectGender(it) == preferredGender }
            if (genderMatch == null) {
                return VoiceMatchResult(
                    voice = null,
                    status = VoiceMatchResult.Status.MISSING_GENDER,
                    detectedGender = VoiceGender.AUTO,
                    reason = "No ${preferredGender.label} $langLabel voice is installed. Install one in Android TTS settings or switch to Auto."
                )
            }
            return VoiceMatchResult(
                voice = genderMatch,
                status = VoiceMatchResult.Status.MATCHED,
                detectedGender = preferredGender,
                reason = "Applied ${preferredGender.label} $langLabel voice ${genderMatch.name}."
            )
        }

        val preferredLocal = matchingLang.firstOrNull { !it.isNetworkRequired } ?: matchingLang.first()
        return VoiceMatchResult(
            voice = preferredLocal,
            status = VoiceMatchResult.Status.MATCHED,
            detectedGender = detectGender(preferredLocal),
            reason = "Applied $langLabel voice ${preferredLocal.name}."
        )
    }
}
