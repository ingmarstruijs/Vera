package net.moonbaseone.vera.shared.translation

/** One directional Bergamot model. Dutch to German and French go through English. */
data class TranslationHop(
    val source: String,
    val target: String,
)

object TranslationRoute {
    /**
     * Hops that translate Dutch into [targetLanguage].
     * Empty when the target is already Dutch. Null when Vera has no route.
     */
    fun hopsFromDutch(targetLanguage: String): List<TranslationHop>? {
        return when (targetLanguage.lowercase().substringBefore('-')) {
            "nl" -> emptyList()
            "en" -> listOf(TranslationHop("nl", "en"))
            "de" -> listOf(TranslationHop("nl", "en"), TranslationHop("en", "de"))
            "fr" -> listOf(TranslationHop("nl", "en"), TranslationHop("en", "fr"))
            else -> null
        }
    }
}
