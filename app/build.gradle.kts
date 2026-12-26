plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.saemusic.app"
    // Compile against Android 12 APIs for maximum compatibility with the user's device.
    compileSdk = 32
    defaultConfig {
        applicationId = "com.saemusic.app"
        minSdk = 23
        targetSdk = 32
        versionCode = 3
        versionName = "1.0.2"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
