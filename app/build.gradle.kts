plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.tns_tango"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.tns_tango"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // --- AKTIFKAN VIEWBINDING DI SINI ---
    buildFeatures {
        viewBinding = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)

    // CameraX untuk dokumentasi foto kegiatan panen.
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.core.ktx)
    // QR Code: ZXing untuk membuat, ML Kit untuk memindai.
    implementation(libs.zxing.core)
    implementation(libs.mlkit.barcode)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}