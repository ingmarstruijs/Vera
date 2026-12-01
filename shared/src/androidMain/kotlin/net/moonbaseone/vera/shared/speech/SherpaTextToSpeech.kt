package net.moonbaseone.vera.shared.speech

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import net.moonbaseone.vera.shared.models.SpeechModelArchive
import net.moonbaseone.vera.shared.models.SpeechModelCatalog
import net.moonbaseone.vera.shared.models.SpeechModelStore
import net.moonbaseone.vera.shared.models.VoiceLayout
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Piper voices through Sherpa-ONNX. The matching voice is downloaded on first use.
 * Playback does not use the Android TTS engine, so it works without Google TTS.
 */
class SherpaTextToSpeech(
    private val models: SpeechModelStore,
) : TextToSpeech {
    override val packInstalls: StateFlow<Map<String, SpeechInstallUpdate>>
        get() = models.installs

    private val stopRequested = AtomicBoolean(false)
    private var track: AudioTrack? = null
    private var engine: OfflineTts? = null
    private var engineArchiveId: String? = null

    override suspend fun speak(
        text: String,
        localeTag: String,
        onInstall: (SpeechInstallUpdate) -> Unit,
    ): Boolean {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return true
        stopRequested.set(false)
        val archive = SpeechModelCatalog.voiceFor(localeTag)
        val layout = preparedVoice(archive, onInstall) ?: return stopRequested.get()
        return speakPrepared(archive, layout, cleaned)
    }

    private suspend fun preparedVoice(
        archive: SpeechModelArchive,
        onInstall: (SpeechInstallUpdate) -> Unit,
    ): VoiceLayout? {
        val ready = models.ensure(archive, onInstall)
        if (!ready || stopRequested.get()) return null
        return models.voiceLayout(archive)
    }

    private suspend fun speakPrepared(
        archive: SpeechModelArchive,
        layout: VoiceLayout,
        text: String,
    ): Boolean {
        val samples = generate(archive, layout, text) ?: return false
        if (stopRequested.get()) return true
        if (samples.isEmpty()) return false
        return play(concat(samples), SAMPLE_RATE_HINT)
    }

    private suspend fun generate(
        archive: SpeechModelArchive,
        layout: VoiceLayout,
        text: String,
    ): List<FloatArray>? = withContext(Dispatchers.Default) {
        val tts = engineFor(archive.id, models.directory(archive), layout) ?: return@withContext null
        SpokenScript.chunks(text).mapNotNull { piece ->
            if (stopRequested.get()) null
            else tts.generate(piece, 0, SPEECH_SPEED).samples
        }
    }

    override fun stop() {
        stopRequested.set(true)
        val current = track
        track = null
        releaseTrack(current)
    }

    private fun engineFor(archiveId: String, root: File, layout: VoiceLayout): OfflineTts? {
        if (engineArchiveId == archiveId && engine != null) return engine
        engine?.release()
        engine = null
        val created = runCatching {
            OfflineTts(
                assetManager = null,
                config = OfflineTtsConfig(
                    model = OfflineTtsModelConfig(
                        vits = OfflineTtsVitsModelConfig(
                            model = File(root, layout.modelPath).path,
                            tokens = File(root, layout.tokensPath).path,
                            dataDir = File(root, layout.dataDir).path,
                        ),
                        numThreads = 2,
                    ),
                ),
            )
        }.getOrNull()
        engine = created
        engineArchiveId = if (created == null) null else archiveId
        return created
    }

    private suspend fun play(samples: FloatArray, fallbackRate: Int): Boolean {
        val rate = engine?.sampleRate()?.takeIf { it > 0 } ?: fallbackRate
        val pcm = ShortArray(samples.size) { index ->
            (samples[index].coerceIn(-1f, 1f) * MAX_PCM).toInt().toShort()
        }
        if (pcm.isEmpty()) return false
        val min = AudioTrack.getMinBufferSize(
            rate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (min <= 0) return false
        val player = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(min.coerceAtLeast(rate * 2))
            .build()
        if (player.state != AudioTrack.STATE_INITIALIZED) {
            player.release()
            return false
        }
        track = player
        player.play()
        val written = writePcm(player, pcm)
        waitUntilPlayed(player, written, rate)
        releaseTrack(player)
        if (track === player) track = null
        return written > 0
    }

    private suspend fun writePcm(player: AudioTrack, pcm: ShortArray): Int {
        var offset = 0
        var open = true
        while (open && offset < pcm.size && !stopRequested.get()) {
            val wrote = player.write(
                pcm,
                offset,
                minOf(WRITE_CHUNK, pcm.size - offset),
                AudioTrack.WRITE_BLOCKING,
            )
            if (wrote > 0) offset += wrote else open = false
        }
        return offset
    }

    private suspend fun waitUntilPlayed(player: AudioTrack, frames: Int, rate: Int) {
        if (frames <= 0) return
        val deadline = SystemClock.elapsedRealtime() + (frames * 1000L / rate) + 400L
        var pending = true
        while (pending && !stopRequested.get() && player.playState == AudioTrack.PLAYSTATE_PLAYING) {
            val finished = player.playbackHeadPosition >= frames
            val timedOut = SystemClock.elapsedRealtime() >= deadline
            pending = !finished && !timedOut
            if (pending) delay(40)
        }
    }

    private fun concat(parts: List<FloatArray>): FloatArray {
        val total = parts.sumOf { it.size }
        val out = FloatArray(total)
        var offset = 0
        for (part in parts) {
            part.copyInto(out, offset)
            offset += part.size
        }
        return out
    }

    private fun releaseTrack(player: AudioTrack?) {
        if (player == null) return
        runCatching { player.pause() }
        runCatching { player.flush() }
        runCatching { player.release() }
    }

    private companion object {
        const val SPEECH_SPEED = 0.9f
        const val MAX_PCM = 32767f
        const val SAMPLE_RATE_HINT = 22050
        const val WRITE_CHUNK = 4096
    }
}
