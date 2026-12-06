import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Fase 17: kunci versi transitif agar build reproduksibel (disepakati
// sejak setelah Fase 10; sebelumnya 0 .lockfile di repo). Hasilkan dengan
// `./gradlew --write-locks` lalu commit `app/gradle.lockfile`.
dependencyLocking {
    lockAllConfigurations()
}

// G3-B: kunci basemap CARTO (gratis, per-customer) dibaca dari
// local.properties (gitignored) — JANGAN hardcode nilainya di sini.
// Bila kunci tidak ada, BuildConfig.CARTO_API_KEY = "" dan peta
// menampilkan notice CARTO (perilaku terdokumentasi, bukan bug).
// CI: injeksikan dari GitHub secret CARTO_API_KEY ke local.properties
// saat build (langkah workflow terpisah — push-files tidak menyentuh
// .github/workflows/*). Cara mendapatkan kunci: minta gratis via
// https://carto.com/basemaps/apikey/ (email, tanpa akun/kartu).
val cartoApiKey: String = run {
    val props = Properties()
    val propsFile = rootProject.file("local.properties")
    if (propsFile.exists()) propsFile.inputStream().use { props.load(it) }
    (props.getProperty("CARTO_API_KEY") ?: "").trim()
        .replace("\\", "\\\\").replace("\"", "\\\"")
}

android {
    namespace = "com.harimu.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.harimu.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        // G3-B: kunci CARTO diteruskan ke BuildConfig (bukan ke source).
        buildConfigField("String", "CARTO_API_KEY", "\"$cartoApiKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Rilis hanya ditandatangani bila keystore sungguhan tersedia; clone bersih tetap bisa
    // membangun debug (Gradle memakai debug keystore bawaan) dan release tanpa tanda tangan.
    // Isi keystore.properties di root (JANGAN di-commit) atau set env HARIMU_KEYSTORE_*.
    val releaseKeystoreProps = Properties().apply {
        val propsFile = rootProject.file("keystore.properties")
        if (propsFile.exists()) propsFile.inputStream().use { load(it) }
    }
    val releaseStorePath = releaseKeystoreProps.getProperty("storeFile")
        ?: System.getenv("HARIMU_KEYSTORE_FILE")

    signingConfigs {
        create("debugConfig") {
            storeFile = file("$rootDir/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (!releaseStorePath.isNullOrBlank()) {
            create("releaseConfig") {
                storeFile = rootProject.file(releaseStorePath)
                storePassword = releaseKeystoreProps.getProperty("storePassword")
                    ?: System.getenv("HARIMU_KEYSTORE_PASSWORD")
                keyAlias = releaseKeystoreProps.getProperty("keyAlias") ?: System.getenv("HARIMU_KEY_ALIAS")
                keyPassword = releaseKeystoreProps.getProperty("keyPassword")
                    ?: System.getenv("HARIMU_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // debug.keystore dibuat oleh pipeline Harness (generate_debug_keystore)
            // dan oleh langkah Generate debug keystore di android-ci.yml; bila
            // berkas itu tidak ada (mis. CI tanpa langkah tersebut), pakai
            // signing debug bawaan AGP agar validateSigningDebug tidak gagal.
            signingConfig = if (file("$rootDir/debug.keystore").exists()) {
                signingConfigs.getByName("debugConfig")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("releaseConfig")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    bundle {
        abi { enableSplit = true }
        density { enableSplit = true }
        language { enableSplit = false }
    }

    val taskNames = gradle.startParameter.taskNames
    val isBundleTask = taskNames.any { it.contains("bundle", ignoreCase = true) }
    val isReleaseApkTask = taskNames.any { it.contains("assembleRelease", ignoreCase = true) }
    splits {
        abi {
            isEnable = !isBundleTask && (isReleaseApkTask || project.hasProperty("abiSplits"))
            reset()
            include("arm64-v8a", "x86_64")
            isUniversalApk = true
        }
    }

    sourceSets {
        getByName("test") {
            assets.directories.add("src/androidTest/assets")
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Isolasi JVM per kelas tes: suite berjalan dalam satu JVM tanpa forkEvery,
                // dan state bersama Robolectric antar kelas (DB Room "harimu.db" yang tidak
                // pernah ditutup, scheduler/looper bersama) dapat membuat komposisi berhenti
                // mendarat ("wedge") setelah kelas-kelas awal — kegagalan 51/374 di CI iter-16
                // dan lokal yang sama persis, sementara forkEvery=1 menghasilkan 6/374 (5
                // diagnostik sengaja + 1 nyata) tanpa wedge sama sekali. Biaya: run lebih lama.
                it.forkEvery = 1
                val appUserM2 = file("/home/appuser/.m2/repository")
                if (appUserM2.exists() && System.getProperty("robolectric.dependency.repo.url") == null) {
                    it.systemProperty("robolectric.dependency.repo.url", appUserM2.toURI().toString())
                    it.systemProperty("robolectric.dependency.repo.id", "local-m2")
                }
            }
        }
    }
}

ksp {
    // Schema Room diekspor supaya migrasi versi berikutnya bisa ditulis & diuji.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.window.size)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.effect)
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui.compose)
    implementation(libs.ffmpeg.kit.full)
    implementation(libs.mlkit.face.detection)
    // belum diverifikasi, bergantung hasil CI
    implementation(libs.mlkit.subject.segmentation)
    implementation(libs.androidx.exifinterface)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    // G3-B: peta interaktif (MapLibre Native Android, OpenGL ES, BSD-2-Clause).
    implementation(libs.maplibre.android.sdk.opengl)
    implementation(libs.androidx.paging.compose)
    implementation(libs.pdfbox.android)
    implementation(libs.bouncycastle.bcprov)
    implementation(libs.bouncycastle.bcpkix)
    implementation(libs.tesseract4android)
    implementation(libs.androidsvg)
    implementation(libs.commons.compress)
    implementation(libs.xz)
    implementation(libs.junrar)
    implementation(libs.zip4j)
    implementation(libs.zxing.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.work.testing)

    // Dependensi androidTest (iter 18): tanpa ini compileDebugAndroidTestKotlin
    // gagal dengan 188 "Unresolved reference" (androidx.test.ext.junit.runners,
    // org.junit.*) dan job instrumented di android-ci.yml tidak pernah bisa jalan.
    // Versi diambil dari katalog yang sama dengan testImplementation (tanpa
    // runner/rules — tidak ada impor yang memakainya).
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    // runner (iter 19): dibutuhkan saat runtime oleh testInstrumentationRunner
    // (AndroidJUnitRunner) meski tidak ada impor yang memakainya — tanpa ini
    // connectedDebugAndroidTest crash ClassNotFoundException di emulator.
    androidTestImplementation(libs.androidx.test.runner)
}
