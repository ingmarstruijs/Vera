package net.moonbaseone.vera.shared.translation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TranslationRouteTest {
    @Test
    fun dutch_needsNoModel() {
        assertEquals(emptyList(), TranslationRoute.hopsFromDutch("nl"))
    }

    @Test
    fun english_isDirect() {
        assertEquals(listOf(TranslationHop("nl", "en")), TranslationRoute.hopsFromDutch("en"))
    }

    @Test
    fun germanAndFrench_pivotThroughEnglish() {
        assertEquals(
            listOf(TranslationHop("nl", "en"), TranslationHop("en", "de")),
            TranslationRoute.hopsFromDutch("de"),
        )
        assertEquals(
            listOf(TranslationHop("nl", "en"), TranslationHop("en", "fr")),
            TranslationRoute.hopsFromDutch("fr-FR"),
        )
    }

    @Test
    fun unknownLanguage_hasNoRoute() {
        assertNull(TranslationRoute.hopsFromDutch("ar"))
        assertTrue(TranslationRoute.hopsFromDutch("de")!!.all { it.source == "nl" || it.source == "en" })
    }
}
