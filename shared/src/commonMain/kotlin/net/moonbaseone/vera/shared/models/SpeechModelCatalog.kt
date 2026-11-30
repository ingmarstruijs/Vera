package net.moonbaseone.vera.shared.models

/**
 * On-device speech packs. Archives are pinned Sherpa-ONNX releases on GitHub
 * (not Hugging Face), with SHA-256 of those exact files.
 *
 * Voices:
 * - nl: Piper `nl_BE-nathalie` (CC0). Belgian Dutch, the openly licensed voice
 *   published as a Sherpa archive.
 * - de: Piper `de_DE-thorsten` (Thorsten-Voice, CC0).
 * - fr: Piper `fr_FR-siwis` (SIWIS, CC BY 4.0). The archive includes its model card.
 * - en: Piper `en_US-ljspeech` (LJ Speech, public domain).
 * Recognition: OpenAI Whisper tiny (MIT), multilingual, run with language `nl`.
 */
data class SpeechModelArchive(
    val id: String,
    val url: String,
    val sha256: String,
)

object SpeechModelCatalog {
    private const val TtsBase =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/"
    private const val AsrBase =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/"

    val dutchVoice = archive(
        id = "voice-nl",
        file = "vits-piper-nl_BE-nathalie-medium.tar.bz2",
        sha256 = "c7484313abea395243e872196bc75181c07aad8120b8a61e0f6f4b3863b6a7c8",
    )
    val germanVoice = archive(
        id = "voice-de",
        file = "vits-piper-de_DE-thorsten-medium.tar.bz2",
        sha256 = "50487d9c95fdf2191f31d2588569381063ba1591dcd4c7d4bdd30f12b2191714",
    )
    val frenchVoice = archive(
        id = "voice-fr",
        file = "vits-piper-fr_FR-siwis-medium.tar.bz2",
        sha256 = "375909aa30842b3a4efa10b1beb1d761af792960ae6873b4d53889f96c66195b",
    )
    val englishVoice = archive(
        id = "voice-en",
        file = "vits-piper-en_US-ljspeech-medium.tar.bz2",
        sha256 = "3dfb4b759d8be032a4903a9538d128b0fda2a06ab1de6cbc2d93a97e2dd83dba",
    )
    val whisperTiny = SpeechModelArchive(
        id = "whisper-tiny",
        url = AsrBase + "sherpa-onnx-whisper-tiny.tar.bz2",
        sha256 = "c46116994e539aa165266d96b325252728429c12535eb9d8b6a2b10f129e66b1",
    )

    fun voiceFor(localeTag: String): SpeechModelArchive = when (localeTag.lowercase().substringBefore('-')) {
        "de" -> germanVoice
        "fr" -> frenchVoice
        "en" -> englishVoice
        else -> dutchVoice
    }

    private fun archive(id: String, file: String, sha256: String) = SpeechModelArchive(
        id = id,
        url = TtsBase + file,
        sha256 = sha256,
    )
}
