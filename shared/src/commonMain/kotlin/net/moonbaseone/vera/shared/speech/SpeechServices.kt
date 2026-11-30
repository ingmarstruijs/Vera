package net.moonbaseone.vera.shared.speech

enum class ListenPhase {
    Recording,
    Transcribing,
}

/**
 * On-device speech-to-text (symptom logging).
 * Android uses Sherpa-ONNX Whisper. iOS is still a stub.
 */
interface SpeechToText {
    suspend fun isAvailable(): Boolean

    /**
     * Downloads the recognition model when it is missing.
     * [onProgress] receives 0f..1f while bytes are coming in.
     * False means the caller should keep the local microphone recording.
     */
    suspend fun prepare(onProgress: (Float) -> Unit = {}): Boolean = isAvailable()

    /**
     * Starts a recognition session. Implementations may deliver partial updates
     * via [onPartial]; the returned [Result] is the final utterance (or failure).
     * [onPhase] reports recording versus the later transcription step.
     */
    suspend fun listen(
        localeTag: String = "nl-NL",
        onPartial: (String) -> Unit = {},
        onPhase: (ListenPhase) -> Unit = {},
    ): Result<String>

    fun stop()
    fun cancel()
}

/** On-device text-to-speech (appointment notes read-aloud). Android uses a Piper voice. */
interface TextToSpeech {
    /**
     * Speaks [text]. [onProgress] receives 0f..1f while the voice pack downloads.
     * Returns false when the voice could not be prepared.
     */
    suspend fun speak(
        text: String,
        localeTag: String = "nl-NL",
        onProgress: (Float) -> Unit = {},
    ): Boolean

    fun stop()
}

class FakeSpeechToText(
    private val available: Boolean = true,
    private val transcript: String = "Vermoeidheid en lichte misselijkheid.",
) : SpeechToText {
    var listenCalls: Int = 0
        private set

    override suspend fun isAvailable(): Boolean = available

    override suspend fun listen(
        localeTag: String,
        onPartial: (String) -> Unit,
        onPhase: (ListenPhase) -> Unit,
    ): Result<String> {
        listenCalls++
        onPhase(ListenPhase.Recording)
        onPartial(transcript)
        return Result.success(transcript)
    }

    override fun stop() = Unit
    override fun cancel() = Unit
}

class FakeTextToSpeech : TextToSpeech {
    var lastSpoken: String? = null
        private set

    override suspend fun speak(
        text: String,
        localeTag: String,
        onProgress: (Float) -> Unit,
    ): Boolean {
        lastSpoken = text
        onProgress(1f)
        return true
    }

    override fun stop() = Unit
}
