package net.moonbaseone.vera.shared.models

/** Paths inside an extracted Piper voice archive, relative to the archive root. */
data class VoiceLayout(
    val modelPath: String,
    val tokensPath: String,
    val dataDir: String,
)

/** Paths inside an extracted Whisper archive, relative to the archive root. */
data class WhisperLayout(
    val encoderPath: String,
    val decoderPath: String,
    val tokensPath: String,
)

/**
 * Locates Sherpa-ONNX files inside a downloaded archive without assuming one folder name.
 * [relativePaths] uses `/` separators and includes both files and directories.
 */
object SpeechArchiveLayout {
    fun voice(relativePaths: List<String>): VoiceLayout? {
        val model = relativePaths.firstOrNull { path ->
            path.endsWith(".onnx") && !path.contains("vocoder")
        } ?: return null
        val tokens = relativePaths.firstOrNull { it.endsWith("tokens.txt") } ?: return null
        val dataDir = espeakDir(relativePaths) ?: return null
        return VoiceLayout(modelPath = model, tokensPath = tokens, dataDir = dataDir)
    }

    fun whisper(relativePaths: List<String>): WhisperLayout? {
        val encoder = relativePaths.firstOrNull { path ->
            path.endsWith(".onnx") && path.contains("encoder")
        } ?: return null
        val decoder = relativePaths.firstOrNull { path ->
            path.endsWith(".onnx") && path.contains("decoder")
        } ?: return null
        val tokens = relativePaths.firstOrNull { path ->
            path.endsWith(".txt") && path.contains("tokens")
        } ?: return null
        return WhisperLayout(
            encoderPath = encoder,
            decoderPath = decoder,
            tokensPath = tokens,
        )
    }

    private fun espeakDir(paths: List<String>): String? {
        val nested = paths.firstOrNull { "espeak-ng-data/" in it }
        if (nested != null) {
            return nested.substringBefore("espeak-ng-data/") + "espeak-ng-data"
        }
        return paths.firstOrNull { it.endsWith("espeak-ng-data") }
    }
}
