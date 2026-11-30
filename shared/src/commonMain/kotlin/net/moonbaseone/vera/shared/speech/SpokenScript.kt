package net.moonbaseone.vera.shared.speech

import net.moonbaseone.vera.shared.i18n.AppLocale
import net.moonbaseone.vera.shared.i18n.StringCatalog

/** BCP-47 tag for the on-device voice that matches the active UI language. */
fun activeSpeechTag(): String = when (StringCatalog.activeLocale) {
    AppLocale.NL -> "nl-NL"
    AppLocale.EN -> "en-US"
    AppLocale.DE -> "de-DE"
    AppLocale.FR -> "fr-FR"
}

/**
 * Turns appointment fields into short sentences a local voice can read.
 * Dates should already be display text, not raw ISO-8601.
 */
object SpokenScript {
    fun appointment(
        serviceType: String,
        whenLabel: String,
        reason: String,
        notes: String,
        actions: List<String>,
        symptoms: List<String>,
        questions: List<String>,
    ): String = (
        listOf(serviceType, whenLabel, reason, notes) + actions + symptoms + questions
        )
        .map { it.trim().trimEnd('.', '!', '?', ' ') }
        .filter { it.isNotEmpty() }
        .joinToString(separator = ". ")

    /** Splits long read-aloud text so the voice engine is not handed one huge string. */
    fun chunks(text: String, maxChars: Int = 420): List<String> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return emptyList()
        if (cleaned.length <= maxChars) return listOf(cleaned)
        val sentences = cleaned.split(Regex("""(?<=[.!?])\s+"""))
        val out = ArrayList<String>()
        val current = StringBuilder()
        for (sentence in sentences) {
            val piece = sentence.trim()
            if (piece.isEmpty()) continue
            val overflow = current.isNotEmpty() && current.length + piece.length + 1 > maxChars
            if (overflow) {
                out.add(current.toString())
                current.clear()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(piece)
        }
        if (current.isNotEmpty()) out.add(current.toString())
        return out
    }
}
