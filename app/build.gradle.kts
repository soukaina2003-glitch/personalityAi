plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.appsoukaina_jabar"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.appsoukaina_jabar"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.play.services.location)
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    // ML Kit & CameraX pour le Scan de visage
    implementation("com.google.mlkit:face-detection:16.1.7")
    implementation("androidx.camera:camera-camera2:1.6.0")
    implementation("androidx.camera:camera-lifecycle:1.6.0")
    implementation("androidx.camera:camera-view:1.6.0")
    
    // Guava for ListenableFuture (used by CameraX)
    implementation(libs.guava)

    // Pour les requêtes réseau (Ollama)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // PostgreSQL JDBC Driver - Attention: l'utilisation directe de JDBC sur Android est déconseillée
    implementation(libs.postgresql)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
