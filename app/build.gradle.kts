plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// Origin of the backend that holds the Coingecko key. Never a key, only a URL.
// Override per build: ./gradlew assembleDebug -Pscanbefore.proxyUrl=https://api.example.com
val proxyBaseUrl: String = (project.findProperty("scanbefore.proxyUrl") as String?)
    ?: "http://10.0.2.2:8787"

android {
    namespace = "com.scanbefore"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.scanbefore"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "PROXY_BASE_URL", "\"$proxyBaseUrl\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Real phones are arm64 (Seeker included); x86_64 keeps modern emulators
        // working. Dropping 32-bit x86 removes ~6 MB of unused ML Kit native code.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Camera QR scanning
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode)

    // Backend + on-chain reads
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.android)

    // Solana Mobile Wallet Adapter (MWA 2.0 client).
    //
    // 2.0.8 publishes `clientlib` and `clientlib-ktx` with the *same* manifest
    // namespace, and AGP 9 refuses to merge two libraries that claim one
    // namespace. `tools/patch-mwa-aar.sh` re-packages `clientlib` with a
    // distinct namespace; we swap the Maven artifact for that file and restate
    // the two dependencies the local file would otherwise lose.
    implementation(libs.mwa.clientlib) {
        exclude(group = "com.solanamobile", module = "mobile-wallet-adapter-clientlib")
    }
    implementation(files("libs/mobile-wallet-adapter-clientlib-2.0.8-namespaced.aar"))
    implementation("com.solanamobile:mobile-wallet-adapter-common:2.0.8")
    implementation("com.neovisionaries:nv-websocket-client:2.14")

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

/**
 * Guard for the track rule "the Coingecko key must not be in the APK".
 *
 * Runs tools/verify_no_key.py over the built APK: it scans every entry for the
 * API-key header names and for the literal key from the environment. A hit
 * fails the build.
 *
 *   ./gradlew verifyNoCoingeckoKey
 */
val verifyNoCoingeckoKey by tasks.registering(Exec::class) {
    group = "verification"
    description = "Fails if Coingecko key material appears anywhere in the debug APK."
    dependsOn("assembleDebug")

    val apk = layout.buildDirectory.file("outputs/apk/debug/app-debug.apk")
    inputs.file(apk).withPropertyName("apk").optional()
    commandLine(
        "python3",
        rootProject.layout.projectDirectory.file("tools/verify_no_key.py").asFile.absolutePath,
        apk.get().asFile.absolutePath,
    )
}

tasks.named("check") { dependsOn(verifyNoCoingeckoKey) }
