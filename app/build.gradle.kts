plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Set STATS_KEYSTORE and STATS_KEYSTORE_PASSWORD to sign with a stable key, so that a new
// APK installs over the old one and keeps its data. Without them the local debug key is used.
val keystorePath: String? = System.getenv("STATS_KEYSTORE")

android {
    namespace = "io.github.smowheer.stats"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.smowheer.stats"
        minSdk = 26
        targetSdk = 36
        versionCode = 18
        versionName = "0.17"
    }

    signingConfigs {
        if (keystorePath != null) {
            create("stable") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("STATS_KEYSTORE_PASSWORD")
                keyAlias = "stats"
                keyPassword = System.getenv("STATS_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (keystorePath != null) "stable" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
}
