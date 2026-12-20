plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.dersnabzi.mobil"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dersnabzi.mobil"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // Kamera
    val kamera = "1.4.2"
    implementation("androidx.camera:camera-core:$kamera")
    implementation("androidx.camera:camera-camera2:$kamera")
    implementation("androidx.camera:camera-lifecycle:$kamera")
    implementation("androidx.camera:camera-view:$kamera")

    // Yüz algılama (model uygulamanın içinde gelir, internet gerekmez)
    implementation("com.google.mlkit:face-detection:16.1.7")

    testImplementation("junit:junit:4.13.2")
}
