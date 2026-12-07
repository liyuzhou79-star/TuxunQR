plugins {
    id("com.android.application")
    // AGP 9 has Kotlin built in: applying
    // org.jetbrains.kotlin.android is rejected outright
    // ("Cannot add extension with name 'kotlin'") — only the
    // Compose compiler plugin stays (CI run 47560254267).
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.tuxunqr.android"
    // BOM 2026.11.01 (Compose 1.13) requires compileSdk 37.1:
    // AGP 8.6.1 + compileSdk 35 failed CI config phase (run
    // 47558898390), and API 37.1 needs AGP >= 9.3.1, so AGP and
    // the Gradle wrapper move with it (Beta M2E proven combo).
    // Kotlin stays 2.2.21, targetSdk stays 35 (no behaviour change).
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.tuxunqr.android"
        minSdk = 29
        targetSdk = 35
        versionCode = 299
        versionName = "1.0.298"
        resConfigs("en", "zh", "zh-rCN", "zh-rTW", "zh-rHK")
    }

    // Pinned signing for every build: the keystore committed at
    // tools/test-signing.keystore is a throwaway TEST key (alias
    // "tuxuntest"). Pinning it explicitly means every CI build is
    // signed with the same certificate, so versions can always be
    // installed over each other. The CI workflow asserts the built
    // APK's certificate SHA-256 against this key's fingerprint.
    signingConfigs {
        create("testPin") {
            storeFile = rootProject.file("tools/test-signing.keystore")
            storePassword = "tuxunqr"
            keyAlias = "tuxuntest"
            keyPassword = "tuxunqr"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("testPin")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("testPin")
        }
    }

    // Deliverable APKs are per-ABI so the arm64 build can be shipped
    // on its own.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // AGP 9 built-in Kotlin: kotlinOptions is gone with the
    // kotlin-android plugin — use the kotlin compilerOptions
    // block AGP itself registers (CI run 47560254267).
    kotlin {
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "DebugProbesKt.bin"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    // LocalLifecycleOwner for Compose (standard camera binding owner).
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // CameraX for the live preview + frame analysis.
    val cameraX = "1.3.4"
    implementation("androidx.camera:camera-core:$cameraX")
    implementation("androidx.camera:camera-camera2:$cameraX")
    implementation("androidx.camera:camera-lifecycle:$cameraX")
    implementation("androidx.camera:camera-view:$cameraX")

    // ZXing core only: decoder + encoder + result parsers, all local.
    implementation("com.google.zxing:core:3.5.3")

    // zxing-cpp 3.0.2 (v1.0.111): the native reader, primary
    // decode engine with the Java ZXing chain as fallback.
    // Since v1.0.173 the Android wrapper is built in-house
    // from the pinned sources instead of the published AAR
    // (its JNI format-name table cannot carry the GS1 DataBar
    // variant formats; docs/ZXING_BUILD.md): the wrapper's
    // single Kotlin file is vendored under src/main/java/
    // zxingcpp/ and the .so is compiled by
    // tools/build-zxing-native.sh into src/main/jniLibs/
    // before the Gradle build, so there is no dependency here
    // anymore. The wrapper only touches long-stable CameraX
    // API surface (ImageProxy), covered by the pinned 1.3.4
    // above.

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    // Real org.json for JVM unit tests (the android.jar stub throws);
    // test-only, never shipped in the APK.
    testImplementation("org.json:json:20210307")
}
