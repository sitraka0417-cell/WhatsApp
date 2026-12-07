plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "mg.waarchive"
    compileSdk = 34

    defaultConfig {
        applicationId = "mg.waarchive"
        minSdk = 24
        targetSdk = 34
        // Mitombo isaky ny build ao amin'ny GitHub (ilaina mba ho "update" ny APK vaovao)
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "1." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }

    // Keystore raikitra ao anaty repo (app/release.jks): mitovy foana ny signature isaky ny build
    signingConfigs {
        create("release") {
            storeFile = file("release.jks")
            storePassword = "waarchive"
            keyAlias = "wa"
            keyPassword = "waarchive"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core:1.13.1")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
}
