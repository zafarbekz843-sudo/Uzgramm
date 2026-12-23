plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.uzgram.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.uzgram.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }
    buildFeatures { compose = true; buildConfig = true }
    defaultConfig {
        val apiId = (System.getenv("TELEGRAM_API_ID") ?: "").replace("\\", "\\\\").replace("\"", "\\\"")
        val apiHash = (System.getenv("TELEGRAM_API_HASH") ?: "").replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "TELEGRAM_API_ID", "\"$apiId\"")
        buildConfigField("String", "TELEGRAM_API_HASH", "\"$apiHash\"")
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    packaging { jniLibs { useLegacyPackaging = true } }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.annotation:annotation:1.9.1")
    // Prebuilt TDLib AAR: native JNI + Java API, no local C++/NDK compilation.
    implementation("io.github.tdlib-android:core:0.1.3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
