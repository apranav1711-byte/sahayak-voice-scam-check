plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sahayak.scamguard"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.sahayak.scamguard"
        minSdk = 26
        targetSdk = 34
        versionCode = 7
        versionName = "2.1.0"
    }

    sourceSets["main"].assets.srcDir("../../public/locales")

    sourceSets["main"].assets.srcDir("../../tools/whisper/assets")
    packaging.jniLibs.useLegacyPackaging = true
    packaging.jniLibs.excludes += setOf("**/libsherpa-onnx-c-api.so","**/libsherpa-onnx-cxx-api.so")
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(files("../../tools/whisper/sherpa.aar"))
    testImplementation("junit:junit:4.13.2")
}
