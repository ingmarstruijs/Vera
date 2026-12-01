package net.moonbaseone.vera.shared.models

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import net.moonbaseone.vera.shared.speech.SpeechInstallUpdate
import java.util.concurrent.ConcurrentHashMap
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Downloads and unpacks Sherpa speech archives into app storage.
 * A pack counts as ready only after the checksum matches and the expected files are present.
 */
class SpeechModelStore(
    context: Context,
) {
    private val root = File(context.filesDir, "vera-speech")
    private val gates = ConcurrentHashMap<String, Mutex>()
    private val jobs = ConcurrentHashMap<String, Deferred<Boolean>>()

    /** Outlives the screen that started a download, so leaving the page does not abort it. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _installs = MutableStateFlow<Map<String, SpeechInstallUpdate>>(emptyMap())

    /** Latest step per archive id. Missing when that pack is not installing. */
    val installs: StateFlow<Map<String, SpeechInstallUpdate>> = _installs.asStateFlow()

    fun isReady(archive: SpeechModelArchive): Boolean {
        val dir = directory(archive)
        if (!File(dir, READY_MARKER).isFile) return false
        val paths = relativePaths(dir)
        return when (archive.id) {
            SpeechModelCatalog.whisperTiny.id -> SpeechArchiveLayout.whisper(paths) != null
            else -> SpeechArchiveLayout.voice(paths) != null
        }
    }

    fun directory(archive: SpeechModelArchive): File = File(root, archive.id)

    fun voiceLayout(archive: SpeechModelArchive): VoiceLayout? =
        SpeechArchiveLayout.voice(relativePaths(directory(archive)))

    fun whisperLayout(archive: SpeechModelArchive): WhisperLayout? =
        SpeechArchiveLayout.whisper(relativePaths(directory(archive)))

    suspend fun ensure(
        archive: SpeechModelArchive,
        onInstall: (SpeechInstallUpdate) -> Unit = {},
    ): Boolean {
        if (isReady(archive)) return true
        val deferred = begin(archive)
        return coroutineScope {
            val forward = launch {
                installs.collect { map ->
                    map[archive.id]?.let(onInstall)
                }
            }
            try {
                deferred.await()
            } finally {
                forward.cancel()
            }
        }
    }

    private fun begin(archive: SpeechModelArchive): Deferred<Boolean> = synchronized(jobs) {
        val existing = jobs[archive.id]
        if (existing != null && existing.isActive) return existing
        val created = scope.async {
            if (isReady(archive)) true else installTracked(archive)
        }
        jobs[archive.id] = created
        created.invokeOnCompletion {
            synchronized(jobs) {
                if (jobs[archive.id] === created) jobs.remove(archive.id)
            }
        }
        created
    }

    private suspend fun installTracked(archive: SpeechModelArchive): Boolean =
        try {
            gate(archive.id).withLock {
                if (isReady(archive)) return@withLock true
                withContext(Dispatchers.IO) {
                    install(archive) { update -> publish(archive.id, update) }
                }
            }
        } finally {
            clear(archive.id)
        }

    private fun publish(id: String, update: SpeechInstallUpdate) {
        _installs.update { current -> current + (id to update) }
    }

    private fun clear(id: String) {
        _installs.update { current -> current - id }
    }

    private fun gate(id: String): Mutex = gates.getOrPut(id) { Mutex() }

    private suspend fun install(
        archive: SpeechModelArchive,
        onInstall: (SpeechInstallUpdate) -> Unit,
    ): Boolean {
        val dir = directory(archive)
        val partial = File(root, "${archive.id}.tar.bz2.part")
        dir.deleteRecursively()
        root.mkdirs()
        try {
            val downloaded = download(archive, partial, onInstall)
            if (!downloaded) {
                partial.delete()
                return false
            }
            val extracted = try {
                extractTarBz2(partial, dir, onInstall)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            partial.delete()
            if (!extracted || !layoutOk(archive, dir)) {
                dir.deleteRecursively()
                return false
            }
            File(dir, READY_MARKER).writeText(archive.sha256)
            return true
        } catch (e: CancellationException) {
            partial.delete()
            if (!isReady(archive)) dir.deleteRecursively()
            throw e
        }
    }

    private fun layoutOk(archive: SpeechModelArchive, dir: File): Boolean {
        val paths = relativePaths(dir)
        return if (archive.id == SpeechModelCatalog.whisperTiny.id) {
            SpeechArchiveLayout.whisper(paths) != null
        } else {
            SpeechArchiveLayout.voice(paths) != null
        }
    }

    private suspend fun download(
        archive: SpeechModelArchive,
        dest: File,
        onInstall: (SpeechInstallUpdate) -> Unit,
    ): Boolean {
        val connection = openDownload(archive.url) ?: return false
        return try {
            val digest = copyBody(connection, dest, onInstall)
            digest == archive.sha256.lowercase()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        } finally {
            connection.disconnect()
        }
    }

    private fun openDownload(startUrl: String): HttpURLConnection? {
        var url = startUrl
        var hop = 0
        while (hop < 5) {
            val connection = connect(url) ?: return null
            val code = connection.responseCode
            if (code in 200..299) return connection
            val next = redirectTarget(url, connection)
            connection.disconnect()
            if (next == null) return null
            url = next
            hop += 1
        }
        return null
    }

    private fun connect(url: String): HttpURLConnection? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 30_000
            readTimeout = 180_000
            setRequestProperty("User-Agent", "Vera/1.0 (Android)")
            setRequestProperty("Accept", "*/*")
        }
        connection.connect()
        return connection
    }

    private fun redirectTarget(currentUrl: String, connection: HttpURLConnection): String? {
        val code = connection.responseCode
        if (code !in 300..399) return null
        val location = connection.getHeaderField("Location") ?: return null
        val next = if (location.startsWith("https://")) {
            location
        } else if (location.startsWith("/")) {
            URL(URL(currentUrl), location).toString()
        } else {
            return null
        }
        return if (next.startsWith("https://")) next else null
    }

    private suspend fun copyBody(
        connection: HttpURLConnection,
        dest: File,
        onInstall: (SpeechInstallUpdate) -> Unit,
    ): String {
        val total = connection.contentLengthLong.coerceAtLeast(0L)
        val digest = MessageDigest.getInstance("SHA-256")
        connection.inputStream.use { input ->
            writeHashed(input, dest, digest, total, onInstall)
        }
        return digest.digest().toHex()
    }

    private suspend fun writeHashed(
        input: java.io.InputStream,
        dest: File,
        digest: MessageDigest,
        total: Long,
        onInstall: (SpeechInstallUpdate) -> Unit,
    ) {
        if (total <= 0L) onInstall(SpeechInstallUpdate.Downloading(null))
        FileOutputStream(dest).use { output ->
            val buffer = ByteArray(16 * 1024)
            var readTotal = 0L
            while (true) {
                yield()
                val n = input.read(buffer)
                if (n < 0) break
                output.write(buffer, 0, n)
                digest.update(buffer, 0, n)
                readTotal += n
                if (total > 0L) {
                    onInstall(SpeechInstallUpdate.Downloading((readTotal.toFloat() / total).coerceIn(0f, 1f)))
                }
            }
        }
    }

    private suspend fun extractTarBz2(
        archive: File,
        dest: File,
        onInstall: (SpeechInstallUpdate) -> Unit,
    ) {
        dest.mkdirs()
        val rootPath = dest.canonicalFile
        val total = archive.length().coerceAtLeast(1L)
        var lastPercent = -1
        BZip2CompressorInputStream(archive.inputStream()).use { bzip ->
            val report = {
                val percent = ((bzip.bytesRead * 100) / total).toInt().coerceIn(0, 100)
                if (percent != lastPercent) {
                    lastPercent = percent
                    onInstall(SpeechInstallUpdate.Unpacking(percent / 100f))
                }
            }
            report()
            TarArchiveInputStream(bzip).use { tar -> unpack(tar, dest, rootPath, report) }
            onInstall(SpeechInstallUpdate.Unpacking(1f))
        }
    }

    private suspend fun unpack(
        tar: TarArchiveInputStream,
        dest: File,
        rootPath: File,
        onProgress: () -> Unit,
    ) {
        var entry = tar.nextEntry
        while (entry != null) {
            yield()
            writeEntry(tar, dest, rootPath, entry.name, entry.isDirectory, onProgress)
            entry = tar.nextEntry
        }
    }

    private suspend fun writeEntry(
        tar: TarArchiveInputStream,
        dest: File,
        rootPath: File,
        name: String,
        directory: Boolean,
        onProgress: () -> Unit,
    ) {
        val out = File(dest, name).canonicalFile
        val inside = out.path == rootPath.path || out.path.startsWith(rootPath.path + File.separator)
        if (!inside) error("Archive entry escapes the model directory")
        if (directory) {
            out.mkdirs()
            onProgress()
            return
        }
        out.parentFile?.mkdirs()
        copyEntry(tar, out, onProgress)
    }

    private suspend fun copyEntry(
        tar: TarArchiveInputStream,
        out: File,
        onProgress: () -> Unit,
    ) {
        FileOutputStream(out).use { output ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                yield()
                val n = tar.read(buffer)
                if (n < 0) break
                output.write(buffer, 0, n)
                onProgress()
            }
        }
    }

    private fun relativePaths(dir: File): List<String> {
        if (!dir.isDirectory) return emptyList()
        return dir.walkTopDown().map { file ->
            file.relativeTo(dir).invariantSeparatorsPath
        }.toList()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private companion object {
        const val READY_MARKER = ".vera-ready"
    }
}
