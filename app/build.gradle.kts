plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.pixfix.pixscan"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pixfix.pixscan"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "2.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Google ML Kit Document Scanner SDK (Official free CamScanner-grade engine)
    implementation("com.google.android.gms:play-services-mlkit-document-scanner:16.0.0")
    // On-device OCR (Image to Text) via Google Play Services dynamic model
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.2")
    // On-device QR & Barcode scanner (zero camera permission needed)
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")

    // Optional AdMob monetization — uncomment once you create your AdMob App ID
    // implementation("com.google.android.gms:play-services-ads:23.6.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
