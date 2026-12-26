plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.saemusic.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.saemusic.app"
        minSdk = 23
        // Keep target SDK compatible with Android 12 devices.
        targetSdk = 32
        versionCode = 2
        versionName = "1.0.1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
