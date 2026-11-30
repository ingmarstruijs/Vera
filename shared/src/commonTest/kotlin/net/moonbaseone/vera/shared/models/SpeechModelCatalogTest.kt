package net.moonbaseone.vera.shared.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SpeechModelCatalogTest {
    @Test
    fun archives_comeFromSherpaGitHubReleases() {
        val packs = listOf(
            SpeechModelCatalog.dutchVoice,
            SpeechModelCatalog.germanVoice,
            SpeechModelCatalog.frenchVoice,
            SpeechModelCatalog.englishVoice,
            SpeechModelCatalog.whisperTiny,
        )
        packs.forEach { pack ->
            assertTrue(pack.url.startsWith("https://github.com/k2-fsa/sherpa-onnx/releases/download/"))
            assertEquals(64, pack.sha256.length)
        }
    }

    @Test
    fun voiceFor_mapsAppLanguages() {
        assertEquals("voice-nl", SpeechModelCatalog.voiceFor("nl-NL").id)
        assertEquals("voice-de", SpeechModelCatalog.voiceFor("de-DE").id)
        assertEquals("voice-fr", SpeechModelCatalog.voiceFor("fr-FR").id)
        assertEquals("voice-en", SpeechModelCatalog.voiceFor("en-US").id)
    }
}
