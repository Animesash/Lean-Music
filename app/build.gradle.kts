plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    // Must come after the Android application plugin; reads google-services.json.
    id("com.google.gms.google-services")
}

android {
    namespace = "com.lean.music.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lean.music.app"
        minSdk = 26
        targetSdk = 35
        // Defaults live in gradle.properties (appVersionName / appVersionCode);
        // CI overrides versionName from the git tag for releases.
        versionCode = (findProperty("appVersionCode") as String?)?.toIntOrNull() ?: 1
        versionName = (findProperty("appVersionName") as String?) ?: "0.1.0-alpha"
    }

    signingConfigs {
        // Release identity for ALL releases: one keystore + one alias, values
        // come from GitHub Secrets via CI environment variables (see README).
        // Nothing is stored in the repository. When the variables are absent
        // the release build is produced UNSIGNED — it is never signed with
        // the debug key.
        val storePath = System.getenv("LEAN_MUSIC_STORE_FILE")
        if (!storePath.isNullOrEmpty()) {
            create("release") {
                this.storeFile = file(storePath)
                storePassword = System.getenv("LEAN_MUSIC_STORE_PASSWORD")
                keyAlias = System.getenv("LEAN_MUSIC_KEY_ALIAS")
                keyPassword = System.getenv("LEAN_MUSIC_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // Shrink + obfuscate to keep the distributed APK small; R8 rules
            // for Compose/Media3 ship inside their AARs (consumer rules).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // null when the keystore env vars are missing → unsigned output.
            signingConfig = signingConfigs.findByName("release")
        }
        // debug keeps its defaults (debuggable, debug signing) — used for
        // local development and for CI branch builds.
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        // Firebase / play-services measurement jars are compiled with a newer
        // Kotlin (metadata 2.4.0) than this project's compiler (2.0.21).
        // Skip the binary metadata version gate — we don't call their Kotlin
        // APIs directly, and this keeps every pinned version unchanged.
        freeCompilerArgs += "-Xskip-metadata-version-check"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    // AndroidViewModel / viewModelScope used by LeanMusicViewModel.
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // Local persistence for the first-launch onboarding flag.
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    // Album artwork: async loading + memory/disk cache for content:// URIs
    // only — fully offline, keeps list scrolling smooth.
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")

    // Firebase: BOM pins a consistent set; only Analytics is used for now.
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-analytics")
}
