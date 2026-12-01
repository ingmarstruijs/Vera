package net.moonbaseone.vera.shared.speech

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ListenPhase {
    Recording,
    Transcribing,
}

/** Progress for a one-time speech pack download. */
sealed interface SpeechInstallUpdate {
    /** [fraction] is 0f..1f, or null when the file size is unknown. */
    data class Downloading(val fraction: Float?) : SpeechInstallUpdate

    /** [fraction] is 0f..1f of the archive that has been unpacked. */
    data class Unpacking(val fraction: Float) : SpeechInstallUpdate
}

/** No pack is downloading. Shared so interface defaults do not allocate a new flow per read. */
object IdleSpeechPackInstalls {
    val packs: StateFlow<Map<String, SpeechInstallUpdate>> = MutableStateFlow(emptyMap())
}

data class SpeechInstallStatus(
    val message: String,
    val progress: Float?,
    val working: Boolean,
)

fun SpeechInstallUpdate.installStatus(
    downloadingMessage: String,
    unpackingMessage: String,
): SpeechInstallStatus = when (this) {
    is SpeechInstallUpdate.Downloading ->
        SpeechInstallStatus(downloadingMessage, fraction, fraction == null)
    is SpeechInstallUpdate.Unpacking ->
        SpeechInstallStatus(unpackingMessage, fraction.coerceIn(0f, 1f), false)
}

/**
 * On-device speech-to-text (symptom logging).
 * Android uses Sherpa-ONNX Whisper. iOS is still a stub.
 */
interface SpeechToText {
    /**
     * Download and unpack progress for every speech pack, kept after the screen
     * that started the work is gone. Empty when nothing is installing.
     */
    val packInstalls: StateFlow<Map<String, SpeechInstallUpdate>>
        get() = IdleSpeechPackInstalls.packs

    suspend fun isAvailable(): Boolean

    /**
     * Downloads the recognition model when it is missing.
     * [onInstall] reports the download and the unpack step.
     * False means the caller should keep the local microphone recording.
     */
    suspend fun prepare(onInstall: (SpeechInstallUpdate) -> Unit = {}): Boolean = isAvailable()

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
     * Download and unpack progress for every speech pack, kept after the screen
     * that started the work is gone. Empty when nothing is installing.
     */
    val packInstalls: StateFlow<Map<String, SpeechInstallUpdate>>
        get() = IdleSpeechPackInstalls.packs

    /**
     * Speaks [text]. [onInstall] reports a voice download. A voice already on disk
     * produces no install updates.
     * Returns false when the voice could not be prepared.
     */
    suspend fun speak(
        text: String,
        localeTag: String = "nl-NL",
        onInstall: (SpeechInstallUpdate) -> Unit = {},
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
        onInstall: (SpeechInstallUpdate) -> Unit,
    ): Boolean {
        lastSpoken = text
        return true
    }

    override fun stop() = Unit
}
