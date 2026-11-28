plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.nylonguitar"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.nylonguitar"
        minSdk = 23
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

    androidResources {
        noCompress += "ogg"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}
