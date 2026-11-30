package net.moonbaseone.vera.shared.models

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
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
    private val mutex = Mutex()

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
        onProgress: (Float) -> Unit = {},
    ): Boolean {
        if (isReady(archive)) {
            onProgress(1f)
            return true
        }
        return mutex.withLock {
            if (isReady(archive)) {
                onProgress(1f)
                return@withLock true
            }
            withContext(Dispatchers.IO) {
                install(archive, onProgress)
            }
        }
    }

    private suspend fun install(
        archive: SpeechModelArchive,
        onProgress: (Float) -> Unit,
    ): Boolean {
        val dir = directory(archive)
        val partial = File(root, "${archive.id}.tar.bz2.part")
        dir.deleteRecursively()
        root.mkdirs()
        val downloaded = download(archive, partial, onProgress)
        if (!downloaded) {
            partial.delete()
            return false
        }
        val extracted = runCatching { extractTarBz2(partial, dir) }.isSuccess
        partial.delete()
        if (!extracted || !layoutOk(archive, dir)) {
            dir.deleteRecursively()
            return false
        }
        File(dir, READY_MARKER).writeText(archive.sha256)
        onProgress(1f)
        return true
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
        onProgress: (Float) -> Unit,
    ): Boolean {
        val connection = openDownload(archive.url) ?: return false
        return try {
            val digest = copyBody(connection, dest, onProgress)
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
        onProgress: (Float) -> Unit,
    ): String {
        val total = connection.contentLengthLong.coerceAtLeast(0L)
        val digest = MessageDigest.getInstance("SHA-256")
        connection.inputStream.use { input ->
            writeHashed(input, dest, digest, total, onProgress)
        }
        return digest.digest().toHex()
    }

    private suspend fun writeHashed(
        input: java.io.InputStream,
        dest: File,
        digest: MessageDigest,
        total: Long,
        onProgress: (Float) -> Unit,
    ) {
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
                if (total > 0L) onProgress((readTotal.toFloat() / total).coerceIn(0f, 0.98f))
            }
        }
    }

    private fun extractTarBz2(archive: File, dest: File) {
        dest.mkdirs()
        val rootPath = dest.canonicalFile
        BZip2CompressorInputStream(archive.inputStream()).use { bzip ->
            TarArchiveInputStream(bzip).use { tar -> unpack(tar, dest, rootPath) }
        }
    }

    private fun unpack(tar: TarArchiveInputStream, dest: File, rootPath: File) {
        var entry = tar.nextEntry
        while (entry != null) {
            writeEntry(tar, dest, rootPath, entry.name, entry.isDirectory)
            entry = tar.nextEntry
        }
    }

    private fun writeEntry(
        tar: TarArchiveInputStream,
        dest: File,
        rootPath: File,
        name: String,
        directory: Boolean,
    ) {
        val out = File(dest, name).canonicalFile
        val inside = out.path == rootPath.path || out.path.startsWith(rootPath.path + File.separator)
        if (!inside) error("Archive entry escapes the model directory")
        if (directory) {
            out.mkdirs()
            return
        }
        out.parentFile?.mkdirs()
        FileOutputStream(out).use { tar.copyTo(it) }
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
