plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp") version "2.3.16"
}

android {
    namespace = "com.vaultcop.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.vaultcop.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Room (100% Offline)
    val roomVersion = "2.8.5"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore (Temas y Preferencias)
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // WorkManager (Recordatorios offline de préstamos)
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Biometría (Huella / Rostro)
    implementation("androidx.biometric:biometric:1.1.0")
}