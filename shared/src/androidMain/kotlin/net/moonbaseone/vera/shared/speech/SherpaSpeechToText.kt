package net.moonbaseone.vera.shared.speech

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import net.moonbaseone.vera.shared.models.SpeechModelCatalog
import net.moonbaseone.vera.shared.models.SpeechModelStore
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Offline Whisper recognition through Sherpa-ONNX.
 * [isAvailable] is true only after the model is on disk, so "Hoe het gaat" keeps
 * the microphone recording when the pack has not been downloaded yet.
 */
class SherpaSpeechToText(
    private val models: SpeechModelStore,
) : SpeechToText {
    override val packInstalls: StateFlow<Map<String, SpeechInstallUpdate>>
        get() = models.installs

    private val stopRequested = AtomicBoolean(false)
    private val cancelRequested = AtomicBoolean(false)
    private var recognizer: OfflineRecognizer? = null

    override suspend fun isAvailable(): Boolean = models.isReady(SpeechModelCatalog.whisperTiny)

    override suspend fun prepare(onInstall: (SpeechInstallUpdate) -> Unit): Boolean =
        models.ensure(SpeechModelCatalog.whisperTiny, onInstall)

    override suspend fun listen(
        localeTag: String,
        onPartial: (String) -> Unit,
        onPhase: (ListenPhase) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        stopRequested.set(false)
        cancelRequested.set(false)
        if (!models.isReady(SpeechModelCatalog.whisperTiny)) {
            return@withContext Result.failure(
                IllegalStateException("Spraakmodel niet gedownload"),
            )
        }
        val engine = recognizer()
            ?: return@withContext Result.failure(
                IllegalStateException("Spraakherkenning kon niet starten"),
            )
        onPhase(ListenPhase.Recording)
        val recorded = record()
        if (cancelRequested.get()) return@withContext Result.success("")
        if (recorded.isEmpty()) return@withContext Result.success("")
        onPhase(ListenPhase.Transcribing)
        val language = localeTag.lowercase().substringBefore('-').ifBlank { "nl" }
        val text = transcribe(engine, recorded, language)
        onPartial(text)
        Result.success(text)
    }

    override fun stop() {
        stopRequested.set(true)
    }

    override fun cancel() {
        cancelRequested.set(true)
        stopRequested.set(true)
    }

    private fun recognizer(): OfflineRecognizer? {
        recognizer?.let { return it }
        val archive = SpeechModelCatalog.whisperTiny
        val layout = models.whisperLayout(archive) ?: return null
        val root = models.directory(archive)
        val created = runCatching {
            OfflineRecognizer(
                assetManager = null,
                config = OfflineRecognizerConfig(
                    featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
                    modelConfig = OfflineModelConfig(
                        whisper = OfflineWhisperModelConfig(
                            encoder = File(root, layout.encoderPath).path,
                            decoder = File(root, layout.decoderPath).path,
                            language = "nl",
                            task = "transcribe",
                        ),
                        tokens = File(root, layout.tokensPath).path,
                        modelType = "whisper",
                        numThreads = 2,
                    ),
                ),
            )
        }.getOrNull()
        recognizer = created
        return created
    }

    private suspend fun record(): FloatArray = suspendCancellableCoroutine { cont ->
        val min = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (min <= 0) {
            cont.resume(FloatArray(0))
            return@suspendCancellableCoroutine
        }
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                min * 2,
            )
        } catch (_: SecurityException) {
            cont.resume(FloatArray(0))
            return@suspendCancellableCoroutine
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            cont.resume(FloatArray(0))
            return@suspendCancellableCoroutine
        }
        val chunks = ArrayList<ShortArray>()
        val finished = AtomicBoolean(false)
        fun finish() {
            if (!finished.compareAndSet(false, true)) return
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
            if (cont.isActive) cont.resume(shortsToFloat(chunks))
        }
        cont.invokeOnCancellation { stopRequested.set(true) }
        recorder.startRecording()
        val buffer = ShortArray(min)
        var total = 0
        while (!stopRequested.get() && total < MAX_SAMPLES) {
            val read = recorder.read(buffer, 0, buffer.size)
            if (read < 0) break
            if (read > 0) {
                chunks.add(buffer.copyOf(read))
                total += read
            }
        }
        finish()
    }

    private fun transcribe(
        engine: OfflineRecognizer,
        samples: FloatArray,
        language: String,
    ): String {
        val stream = engine.createStream()
        return try {
            stream.setOption("language", language)
            stream.acceptWaveform(samples, SAMPLE_RATE)
            engine.decode(stream)
            engine.getResult(stream).text.trim()
        } finally {
            stream.release()
        }
    }

    private fun shortsToFloat(chunks: List<ShortArray>): FloatArray {
        val total = chunks.sumOf { it.size }
        val out = FloatArray(total)
        var offset = 0
        for (chunk in chunks) {
            for (sample in chunk) {
                out[offset] = sample / PCM_SCALE
                offset += 1
            }
        }
        return out
    }

    private companion object {
        const val SAMPLE_RATE = 16000
        const val PCM_SCALE = 32768f
        const val MAX_SAMPLES = SAMPLE_RATE * 60
    }
}
