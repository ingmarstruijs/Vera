package net.moonbaseone.vera.shared.translation

import android.content.Context
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.reflect.InvocationTargetException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Calls the Foxlet AAR without compiling against its Kotlin metadata.
 * That AAR is built with a newer Kotlin than Vera, so a direct import does not compile.
 */
internal object FoxletBridge {
    private const val PKG = "io.github.yinvoker.foxlet"

    suspend fun open(context: Context): Any {
        val created = callSuspend { cont ->
            val companion = Class.forName("$PKG.Foxlet").getField("Companion").get(null)
            val config = Class.forName("$PKG.FoxletConfig").getDeclaredConstructor().newInstance()
            val create = companion.javaClass.methods.first { method ->
                method.name == "create" &&
                    method.parameterTypes.getOrNull(1)?.name == "$PKG.FoxletConfig"
            }
            create.invoke(companion, context, config, cont)
        }
        return requireNotNull(created) { "Foxlet.create returned null" }
    }

    suspend fun prepare(
        client: Any,
        source: String,
        target: String,
        allowDownload: Boolean,
        onProgress: (Float) -> Unit,
    ): Any? {
        return try {
            callSuspend { cont ->
                val models = client.javaClass.getMethod("getModels").invoke(client)
                val pair = Class.forName("$PKG.LanguagePair")
                    .getConstructor(String::class.java, String::class.java)
                    .newInstance(source, target)
                val policyName = if (allowDownload) "LocalOrBundled" else "LocalOnly"
                val policy = Class.forName("$PKG.PreparePolicy").getField(policyName).get(null)
                val options = downloadOptions(client)
                val prepare = models.javaClass.methods.first { method ->
                    method.name == "prepare" && method.parameterTypes.size == 5
                }
                val progress = object : kotlin.jvm.functions.Function1<Any, Unit> {
                    override fun invoke(event: Any) {
                        onProgress(progressFraction(event))
                    }
                }
                prepare.invoke(models, pair, policy, options, progress, cont)
            }
        } catch (error: Exception) {
            if (isMissingModel(error)) null else throw error
        }
    }

    suspend fun translate(client: Any, model: Any, text: String): String {
        val translated = callSuspend { cont ->
            val translator = client.javaClass.getMethod("getTranslator").invoke(client)
            val plain = Class.forName("$PKG.TextFormat").getField("Plain").get(null)
            val method = translator.javaClass.methods.first { candidate ->
                candidate.name == "translate" &&
                    candidate.parameterTypes.size == 4 &&
                    candidate.parameterTypes[0] == String::class.java
            }
            method.invoke(translator, text, model, plain, cont)
        }
        return translated as String
    }

    suspend fun translatePivot(client: Any, first: Any, second: Any, text: String): String {
        val translated = callSuspend { cont ->
            val translator = client.javaClass.getMethod("getTranslator").invoke(client)
            val plain = Class.forName("$PKG.TextFormat").getField("Plain").get(null)
            val method = translator.javaClass.methods.first { candidate ->
                candidate.name == "translatePivot" && candidate.parameterTypes.size == 5
            }
            method.invoke(translator, text, first, second, plain, cont)
        }
        return translated as String
    }

    private fun downloadOptions(client: Any): Any {
        val config = client.javaClass.getMethod("getConfig").invoke(client)
        val models = config.javaClass.getMethod("getModels").invoke(config)
        return models.javaClass.getMethod("getDownloadOptions").invoke(models)
    }

    private fun progressFraction(event: Any): Float {
        val downloaded = event.javaClass.getMethod("getDownloadedBytes").invoke(event) as Long
        val total = event.javaClass.getMethod("getTotalBytes").invoke(event) as Long
        if (total <= 0L) return 0.05f
        return (downloaded.toFloat() / total).coerceIn(0f, 0.99f)
    }

    private fun isMissingModel(error: Throwable): Boolean {
        val cause = unwrap(error)
        return cause.javaClass.name.endsWith("ModelNotInstalledException")
    }

    private fun unwrap(error: Throwable): Throwable = when (error) {
        is InvocationTargetException -> error.cause ?: error
        else -> error
    }

    private suspend fun callSuspend(invoke: (kotlin.coroutines.Continuation<Any?>) -> Any?): Any? {
        return suspendCancellableCoroutine { cont ->
            try {
                val raw = invoke(cont)
                if (raw !== kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED) {
                    cont.resume(raw)
                }
            } catch (error: InvocationTargetException) {
                cont.resumeWithException(error.cause ?: error)
            } catch (error: Exception) {
                cont.resumeWithException(error)
            }
        }
    }
}
