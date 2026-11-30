package net.moonbaseone.vera.shared.translation

import net.moonbaseone.vera.shared.failure.TranslationFailure
import net.moonbaseone.vera.shared.failure.TranslationModelNotDownloadedFailure

/**
 * iOS stub until Bergamot is linked on the Apple host.
 * Dutch glossary still shows; download and translate report a clear failure.
 */
class IosOnDeviceTranslator : OnDeviceTranslator {
    override suspend fun isAvailable(): Boolean = false

    override suspend fun isModelDownloaded(languageCode: String): Boolean = false

    override suspend fun downloadModel(
        languageCode: String,
        onProgress: (Float) -> Unit,
    ): Result<Unit> = Result.failure(
        TranslationFailure(
            "Op-apparaat vertaling op iOS is nog niet gekoppeld.",
        ),
    )

    override suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): Result<String> {
        if (sourceLanguage == targetLanguage) return Result.success(text)
        return Result.failure(
            TranslationModelNotDownloadedFailure(
                "Op-apparaat vertaling op iOS is nog niet gekoppeld.",
            ),
        )
    }
}
