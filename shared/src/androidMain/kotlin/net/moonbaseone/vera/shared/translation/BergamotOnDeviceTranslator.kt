package net.moonbaseone.vera.shared.translation

import android.content.Context
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.moonbaseone.vera.shared.failure.TranslationFailure
import net.moonbaseone.vera.shared.failure.TranslationModelNotDownloadedFailure

/**
 * Bergamot translation (Firefox Translations models, MPL-2.0) via Foxlet.
 * Models download from Mozilla's model index on first use and stay on device.
 * The native library is arm64-only and needs Android 9.
 */
class BergamotOnDeviceTranslator(
    context: Context,
) : OnDeviceTranslator {
    private val appContext = context.applicationContext
    private val gate = Mutex()
    private var client: Any? = null
    private var unavailable = false
    private val installed = mutableMapOf<String, Any>()

    override suspend fun isAvailable(): Boolean = canRun() && clientOrNull() != null

    override suspend fun isModelDownloaded(languageCode: String): Boolean {
        val hops = TranslationRoute.hopsFromDutch(languageCode) ?: return false
        if (hops.isEmpty()) return true
        if (clientOrNull() == null) return false
        return hops.all { hop -> modelFor(hop, allowDownload = false, onProgress = {}) != null }
    }

    override suspend fun downloadModel(
        languageCode: String,
        onProgress: (Float) -> Unit,
    ): Result<Unit> {
        val hops = TranslationRoute.hopsFromDutch(languageCode)
            ?: return Result.failure(TranslationFailure("Onbekende taalcode: $languageCode"))
        if (hops.isEmpty()) {
            onProgress(1f)
            return Result.success(Unit)
        }
        if (clientOrNull() == null) return Result.failure(unavailableFailure())
        val downloaded = loadModels(hops, allowDownload = true, onProgress = onProgress)
        if (downloaded == null) {
            return Result.failure(
                TranslationFailure("Taalmodel voor \"$languageCode\" downloaden mislukt"),
            )
        }
        onProgress(1f)
        return Result.success(Unit)
    }

    override suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): Result<String> {
        if (sourceLanguage == targetLanguage) return Result.success(text)
        val routeError = routeError(sourceLanguage, targetLanguage)
        if (routeError != null) return Result.failure(routeError)
        val hops = TranslationRoute.hopsFromDutch(targetLanguage).orEmpty()
        val foxlet = clientOrNull() ?: return Result.failure(unavailableFailure())
        val models = loadModels(hops, allowDownload = false, onProgress = {})
            ?: return Result.failure(
                TranslationModelNotDownloadedFailure(
                    "Taalmodel voor \"$targetLanguage\" niet gedownload.",
                ),
            )
        return runTranslation(foxlet, models, text)
    }

    private fun routeError(sourceLanguage: String, targetLanguage: String): TranslationFailure? {
        if (!sourceLanguage.equals("nl", ignoreCase = true)) {
            return TranslationFailure("Vertaling gaat uit van Nederlandse brontekst.")
        }
        if (TranslationRoute.hopsFromDutch(targetLanguage) == null) {
            return TranslationFailure("Onbekende doeltaal: $targetLanguage")
        }
        return null
    }

    private suspend fun loadModels(
        hops: List<TranslationHop>,
        allowDownload: Boolean,
        onProgress: (Float) -> Unit,
    ): List<Any>? {
        val models = ArrayList<Any>(hops.size)
        hops.forEachIndexed { index, hop ->
            val model = modelFor(hop, allowDownload) { fraction ->
                onProgress(((index + fraction) / hops.size).coerceIn(0f, 1f))
            } ?: return null
            models.add(model)
        }
        return models
    }

    private suspend fun runTranslation(foxlet: Any, models: List<Any>, text: String): Result<String> {
        return gate.withLock {
            try {
                val translated = when (models.size) {
                    1 -> FoxletBridge.translate(foxlet, models[0], text)
                    else -> FoxletBridge.translatePivot(foxlet, models[0], models[1], text)
                }
                Result.success(translated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(TranslationFailure(e.message ?: "Vertaling mislukt"))
        }
        }
    }

    private suspend fun modelFor(
        hop: TranslationHop,
        allowDownload: Boolean,
        onProgress: (Float) -> Unit,
    ): Any? {
        val key = "${hop.source}->${hop.target}"
        installed[key]?.let { return it }
        if (clientOrNull() == null) return null
        val model = try {
            gate.withLock {
                installed[key]?.let { return@withLock it }
                val foxlet = client ?: return@withLock null
                val prepared = try {
                    FoxletBridge.prepare(foxlet, hop.source, hop.target, allowDownload, onProgress)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    null
                }
                if (prepared != null) installed[key] = prepared
                prepared
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        return model
    }

    private suspend fun clientOrNull(): Any? {
        if (!canRun() || unavailable) return null
        client?.let { return it }
        return gate.withLock {
            if (unavailable) return@withLock null
            client ?: openClient()
        }
    }

    private suspend fun openClient(): Any? {
        val opened = try {
            FoxletBridge.open(appContext)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        if (opened == null) unavailable = true
        client = opened
        return opened
    }

    /**
     * Foxlet 0.5.0 calls `sequenceOf(element)`, which this app's Kotlin stdlib does not ship.
     * Entering the library then throws [NoSuchMethodError] and kills the process, including
     * the next launch when the chosen language is already saved.
     */
    private val runtimeCompatible: Boolean by lazy {
        try {
            Class.forName("kotlin.sequences.SequencesKt").getMethod("sequenceOf", Any::class.java)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun canRun(): Boolean =
        runtimeCompatible &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            Build.SUPPORTED_ABIS.any { it == "arm64-v8a" }

    private fun unavailableFailure(): TranslationFailure = TranslationFailure(
        "Op-apparaat vertaling draait op arm64-telefoons met Android 9 of nieuwer.",
    )
}
