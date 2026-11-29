plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val generatedGuitarAssets = layout.buildDirectory.dir("generated/nylon-guitar-assets")

android {
    namespace = "com.example.nylonguitar"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.nylonguitar"
        minSdk = 23
        targetSdk = 34
        versionCode = 2
        versionName = "2.0"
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

    // Only the prepared SoundPool assets are packaged. The original source OGGs
    // remain in src/main/assets/guitar and are never modified by the build.
    sourceSets.getByName("main").assets.setSrcDirs(listOf(generatedGuitarAssets.get().asFile))

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

tasks.register<Exec>("prepareGuitarAudio") {
    val sourceAssets = layout.projectDirectory.dir("src/main/assets/guitar").asFile
    val outputAssets = generatedGuitarAssets.get().dir("guitar").asFile
    inputs.dir(sourceAssets)
    outputs.dir(generatedGuitarAssets)
    commandLine(
        "python3",
        rootProject.file("scripts/prepare_audio.py").absolutePath,
        "--source", sourceAssets.absolutePath,
        "--output", outputAssets.absolutePath
    )
}

tasks.named("preBuild").configure {
    dependsOn("prepareGuitarAudio")
}
