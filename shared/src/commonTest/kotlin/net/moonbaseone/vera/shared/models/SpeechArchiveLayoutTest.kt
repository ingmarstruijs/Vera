package net.moonbaseone.vera.shared.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpeechArchiveLayoutTest {
    @Test
    fun voice_findsOnnxTokensAndEspeak() {
        val layout = SpeechArchiveLayout.voice(
            listOf(
                "vits-piper-nl/en_US-ljspeech-medium.onnx",
                "vits-piper-nl/tokens.txt",
                "vits-piper-nl/espeak-ng-data/phondata",
                "vits-piper-nl/MODEL_CARD",
            ),
        )
        assertNotNull(layout)
        assertEquals("vits-piper-nl/tokens.txt", layout.tokensPath)
        assertEquals("vits-piper-nl/espeak-ng-data", layout.dataDir)
    }

    @Test
    fun voice_missingEspeak_isNull() {
        assertNull(
            SpeechArchiveLayout.voice(
                listOf("model.onnx", "tokens.txt"),
            ),
        )
    }

    @Test
    fun whisper_findsEncoderDecoderTokens() {
        val layout = SpeechArchiveLayout.whisper(
            listOf(
                "sherpa-onnx-whisper-tiny/tiny-encoder.int8.onnx",
                "sherpa-onnx-whisper-tiny/tiny-decoder.int8.onnx",
                "sherpa-onnx-whisper-tiny/tiny-tokens.txt",
            ),
        )
        assertNotNull(layout)
        assertTrue(layout.encoderPath.contains("encoder"))
        assertTrue(layout.decoderPath.contains("decoder"))
    }
}
