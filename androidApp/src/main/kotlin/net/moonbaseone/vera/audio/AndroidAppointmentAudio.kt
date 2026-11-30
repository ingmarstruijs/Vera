package net.moonbaseone.vera.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import java.util.concurrent.CountDownLatch
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.moonbaseone.vera.shared.pocket.AppointmentAudioPlayer
import net.moonbaseone.vera.shared.pocket.AppointmentAudioRecorder
import java.io.File

class AndroidAppointmentAudioRecorder(
    private val context: Context,
) : AppointmentAudioRecorder {
    private var recorder: MediaRecorder? = null
    private var currentPath: String? = null

    override fun isAvailable(): Boolean = true

    override fun isRecording(): Boolean = recorder != null

    override suspend fun start(appointmentId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            stopInternal()
            val dir = File(context.filesDir, "appointment_recordings").apply { mkdirs() }
            val file = File(dir, "$appointmentId-${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            currentPath = file.absolutePath
            file.absolutePath
        }
    }

    override suspend fun stop(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val path = currentPath ?: error("Not recording")
            stopInternal()
            path
        }
    }

    override fun deleteFile(path: String): Boolean {
        return try {
            if (path.isBlank() || path.startsWith("fake://")) return true
            File(path).delete()
        } catch (_: Exception) {
            false
        }
    }

    private fun stopInternal() {
        try {
            recorder?.apply {
                stop()
                reset()
                release()
            }
        } catch (_: Exception) {
        } finally {
            recorder = null
        }
    }
}

class AndroidAppointmentAudioPlayer : AppointmentAudioPlayer {
    private val audioThread = HandlerThread("vera-appointment-playback").apply { start() }
    private val handler = Handler(audioThread.looper)
    private var player: MediaPlayer? = null

    override fun isAvailable(): Boolean = true

    override suspend fun prepare(path: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching { onPlayer { open(path) } }
    }

    override fun play(): Boolean = runCatching {
        onPlayer {
            val mp = player ?: return@onPlayer false
            if (!mp.isPlaying) mp.start()
            true
        }
    }.getOrDefault(false)

    override fun pause() {
        runCatching { onPlayer { if (player?.isPlaying == true) player?.pause() } }
    }

    override fun stop() {
        runCatching {
            onPlayer {
                player?.let { mp ->
                    if (mp.isPlaying) mp.pause()
                    mp.seekTo(0)
                }
            }
        }
    }

    override fun seekTo(positionMs: Long) {
        runCatching {
            onPlayer {
                val mp = player ?: return@onPlayer
                val clamped = positionMs.toInt().coerceIn(0, mp.duration.coerceAtLeast(0))
                mp.seekTo(clamped)
            }
        }
    }

    override fun seekBy(deltaMs: Long) {
        seekTo(getPositionMs() + deltaMs)
    }

    override fun getPositionMs(): Long = runCatching {
        onPlayer { player?.currentPosition?.toLong() ?: 0L }
    }.getOrDefault(0L)

    override fun getDurationMs(): Long = runCatching {
        onPlayer { player?.duration?.toLong()?.coerceAtLeast(0L) ?: 0L }
    }.getOrDefault(0L)

    override fun isPlaying(): Boolean = runCatching {
        onPlayer { player?.isPlaying == true }
    }.getOrDefault(false)

    override suspend fun play(path: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            prepare(path).getOrThrow()
            if (!play()) error("Playback failed")
            while (isPlaying()) {
                delay(100)
            }
            stop()
            releasePlayer()
        }
    }

    private fun open(path: String): Long {
        releaseOnThread()
        val mp = MediaPlayer()
        mp.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        mp.setDataSource(path)
        mp.prepare()
        player = mp
        return mp.duration.toLong().coerceAtLeast(0L)
    }

    private fun releasePlayer() {
        onPlayer { releaseOnThread() }
    }

    private fun releaseOnThread() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        } finally {
            player = null
        }
    }

    private fun <T> onPlayer(block: () -> T): T {
        if (Looper.myLooper() == audioThread.looper) return block()
        val box = arrayOfNulls<Any>(1)
        val failure = arrayOfNulls<Throwable>(1)
        val latch = CountDownLatch(1)
        handler.post {
            try {
                box[0] = block()
            } catch (error: Throwable) {
                failure[0] = error
            } finally {
                latch.countDown()
            }
        }
        latch.await()
        failure[0]?.let { throw it }
        @Suppress("UNCHECKED_CAST")
        return box[0] as T
    }
}
