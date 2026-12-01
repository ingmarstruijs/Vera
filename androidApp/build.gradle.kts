import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
}

apply(from = rootProject.file("versioning.gradle.kts"))

val veraVersionCode: Int by extra
val veraVersionName: String by extra

val keystoreProperties = Properties()
val keystorePropertiesFile = rootProject.file("keystore.properties")
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(keystorePropertiesFile.inputStream())
}

val releaseStoreFilePath = keystoreProperties.getProperty("storeFile").orEmpty()
val releaseStoreFile =
    if (releaseStoreFilePath.isNotEmpty()) rootProject.file(releaseStoreFilePath) else null
val hasReleaseKeystore =
    releaseStoreFile != null &&
        releaseStoreFile.isFile &&
        !keystoreProperties.getProperty("keyAlias").isNullOrBlank() &&
        !keystoreProperties.getProperty("storePassword").isNullOrBlank() &&
        !keystoreProperties.getProperty("keyPassword").isNullOrBlank()

/** Stable CI/Obtainium preview key — avoids ephemeral debug certs that break updates. */
val obtainiumKeystoreFile = rootProject.file("ci/obtainium.keystore")
val hasObtainiumKeystore = obtainiumKeystoreFile.isFile

android {
    namespace = "net.moonbaseone.vera"
    compileSdk = 35

    defaultConfig {
        applicationId = "net.moonbaseone.vera"
        minSdk = 28
        targetSdk = 35
        versionCode = veraVersionCode
        versionName = veraVersionName
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
                storeFile = releaseStoreFile
                storePassword = keystoreProperties.getProperty("storePassword")
            }
        }
        if (hasObtainiumKeystore) {
            create("obtainium") {
                keyAlias = "vera_obtainium"
                keyPassword = "vera-obtainium"
                storeFile = obtainiumKeystoreFile
                storePassword = "vera-obtainium"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Prefer project/secrets keystore, then committed Obtainium key, never ephemeral debug.
            signingConfig = when {
                hasReleaseKeystore -> signingConfigs.getByName("release")
                hasObtainiumKeystore -> signingConfigs.getByName("obtainium")
                else -> signingConfigs.getByName("debug")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    androidComponents {
        onVariants(selector().withBuildType("release")) { variant ->
            variant.packaging.jniLibs.excludes.add("lib/x86_64/**")
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            pickFirsts += "**/libc++_shared.so"
        }
    }

    // Foxlet is built with compileSdk 36; Vera stays on 35. The library's minSdk is 28.
    tasks.configureEach {
        if (name.contains("AarMetadata")) enabled = false
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion")
        enable += setOf(
            "ContentDescription",
            "LabelFor",
            "ClickableViewAccessibility",
        )
        checkDependencies = false
    }
}

dependencies {
    implementation(project(":ui"))
    implementation(project(":shared"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.koin.android)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.biometric)
    implementation(files(rootProject.file("shared/libs/sherpa-onnx-1.13.8.aar")))
    implementation(files(rootProject.file("shared/libs/foxlet-v0.5.0-java.aar")))
}
