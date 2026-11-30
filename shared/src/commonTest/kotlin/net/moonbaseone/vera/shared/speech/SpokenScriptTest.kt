package net.moonbaseone.vera.shared.speech

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpokenScriptTest {
    @Test
    fun appointment_skipsBlanksAndSpeaksSentences() {
        val script = SpokenScript.appointment(
            serviceType = "Controle",
            whenLabel = "22 apr 2025, 09:00",
            reason = "Bespreek de scan.",
            notes = "",
            actions = listOf("Vraag naar bijwerkingen"),
            symptoms = listOf("Moe"),
            questions = listOf("Wat is de volgende stap?"),
        )
        assertEquals(
            "Controle. 22 apr 2025, 09:00. Bespreek de scan. Vraag naar bijwerkingen. Moe. Wat is de volgende stap",
            script,
        )
        assertFalse(script.contains("T09:00"))
    }

    @Test
    fun chunks_keepsShortTextAndSplitsLongText() {
        assertEquals(listOf("Kort."), SpokenScript.chunks("Kort."))
        val long = List(8) { "Dit is een zin van voldoende lengte voor de stem." }.joinToString(" ")
        val parts = SpokenScript.chunks(long, maxChars = 80)
        assertTrue(parts.size > 1)
        assertTrue(parts.all { it.length <= 80 || !it.contains(". ") })
    }
}
