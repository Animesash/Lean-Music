plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.leanmusic.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.leanmusic.app"
        minSdk = 26
        targetSdk = 35
        // CI overrides these from the git tag (see .github/workflows/android.yml).
        versionCode = (findProperty("appVersionCode") as String?)?.toIntOrNull() ?: 1
        versionName = (findProperty("appVersionName") as String?) ?: "1.0.0"
    }

    signingConfigs {
        // Optional release keystore supplied by GitHub Secrets in CI via the
        // LEAN_MUSIC_STORE_FILE / LEAN_MUSIC_STORE_PASSWORD / LEAN_MUSIC_KEY_ALIAS /
        // LEAN_MUSIC_KEY_PASSWORD environment variables. When they are absent the
        // release build falls back to the debug key so the APK stays installable.
        // No credentials are ever stored in the repository.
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
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
