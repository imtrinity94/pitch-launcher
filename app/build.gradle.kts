plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.imtrinity94.pitch"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.imtrinity94.pitch"
        minSdk = 26
        targetSdk = 36
        versionCode = 18
        versionName = "0.8.6-test"
    }

    // The release key lives outside the repo. GitHub Actions hands it over through these variables;
    // without them the build still works and signs with your own Android debug key.
    val keyFile = System.getenv("PITCH_KEY_FILE")?.takeIf { it.isNotBlank() }
    signingConfigs {
        if (keyFile != null) create("pitch") {
            storeFile = file(keyFile)
            storeType = "PKCS12"
            storePassword = System.getenv("PITCH_KEY_PASSWORD")
            keyAlias = "pitch"
            keyPassword = System.getenv("PITCH_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (keyFile != null) "pitch" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    lint { checkReleaseBuilds = false }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    testImplementation("junit:junit:4.13.2")
}
