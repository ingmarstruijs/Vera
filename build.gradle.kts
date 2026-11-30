import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import java.io.ByteArrayOutputStream
import java.net.URI
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.detekt)
}

allprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")

    configure<DetektExtension> {
        buildUponDefaultConfig = true
        allRules = false
        config.setFrom(files("${rootProject.projectDir}/config/detekt/detekt.yml"))
        baseline = file("${rootProject.projectDir}/config/detekt/baseline.xml")
        parallel = true
        // Include KMP source sets (default layout only sees src/main).
        source.setFrom(
            files(
                "src/main/kotlin",
                "src/main/java",
                "src/commonMain/kotlin",
                "src/androidMain/kotlin",
                "src/iosMain/kotlin",
                "src/commonTest/kotlin",
            ),
        )
    }

    tasks.withType<Detekt>().configureEach {
        jvmTarget = "17"
        exclude("**/build/**")
        exclude("**/generated/**")
        reports {
            html.required.set(true)
            xml.required.set(false)
            txt.required.set(false)
            sarif.required.set(false)
            md.required.set(false)
        }
    }
}

/**
 * Pins the open speech and translation AARs. They are not committed; a fresh
 * checkout downloads these exact GitHub release files once.
 */
fun ensureVendorAar(name: String, url: String, sha256Hex: String) {
    val dest = file("shared/libs/$name")
    val expected = sha256Hex.lowercase()
    if (dest.isFile && sha256Of(dest) == expected) return
    dest.parentFile.mkdirs()
    val partial = file("shared/libs/$name.part")
    if (partial.exists()) partial.delete()
    URI(url).toURL().openStream().use { input ->
        partial.outputStream().use { input.copyTo(it) }
    }
    val actual = sha256Of(partial)
    if (actual != expected) {
        partial.delete()
        error("Checksum mismatch for $name")
    }
    if (dest.exists()) dest.delete()
    if (!partial.renameTo(dest)) error("Could not store $name")
}

/**
 * Writes `name` without `*.kotlin_module` as `name` with `-java` before `.aar`.
 * The original file is kept so the release checksum still matches.
 */
fun stripKotlinModule(name: String) {
    val source = file("shared/libs/$name")
    val dest = file("shared/libs/${name.removeSuffix(".aar")}-java.aar")
    if (dest.isFile && dest.lastModified() >= source.lastModified()) return
    val partial = file("shared/libs/$name.java.part")
    if (partial.exists()) partial.delete()
    ZipFile(source).use { aar ->
        ZipOutputStream(partial.outputStream()).use { out ->
            val entries = aar.entries()
            while (entries.hasMoreElements()) {
                writeAarEntry(aar, entries.nextElement(), out)
            }
        }
    }
    if (dest.exists()) dest.delete()
    if (!partial.renameTo(dest)) error("Could not store ${dest.name}")
}

fun writeAarEntry(aar: ZipFile, entry: ZipEntry, out: ZipOutputStream) {
    val next = ZipEntry(entry.name)
    next.time = entry.time
    out.putNextEntry(next)
    val bytes = aar.getInputStream(entry).use { it.readBytes() }
    if (entry.name == "classes.jar") {
        out.write(withoutKotlinModule(bytes))
    } else {
        out.write(bytes)
    }
    out.closeEntry()
}

fun withoutKotlinModule(jarBytes: ByteArray): ByteArray {
    val output = ByteArrayOutputStream()
    ZipInputStream(jarBytes.inputStream()).use { input ->
        ZipOutputStream(output).use { jar ->
            while (true) {
                val entry = input.nextEntry ?: break
                if (entry.name.endsWith(".kotlin_module")) continue
                val next = ZipEntry(entry.name)
                jar.putNextEntry(next)
                input.copyTo(jar)
                jar.closeEntry()
            }
        }
    }
    return output.toByteArray()
}

fun sha256Of(file: java.io.File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

ensureVendorAar(
    name = "foxlet-v0.5.0.aar",
    url = "https://github.com/yinvoke/foxlet-translate/releases/download/v0.5.0/foxlet-v0.5.0.aar",
    sha256Hex = "5dbb384907d69c2aba129fd15dba30dda94ede0fa556dc6a167d041ee479ec0e",
)
// Foxlet 0.5 is compiled with Kotlin metadata 2.4. Vera stays on 2.1, and the
// translator calls Foxlet by reflection, so the Kotlin module file is removed
// from the copy that Gradle compiles against. The checksummed AAR stays intact.
stripKotlinModule("foxlet-v0.5.0.aar")
// 1.13.8 still turns Piper text into sound with the espeak data in the voice pack.
// 2.0 ignores that data and returns silence unless the app phonemizes first.
ensureVendorAar(
    name = "sherpa-onnx-1.13.8.aar",
    url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.13.8/sherpa-onnx-1.13.8.aar",
    sha256Hex = "633c24321e06b1fe79feafa03ea16cbc0f8a286641e2da3559bac91bdb13bd96",
)
