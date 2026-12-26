plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.kreativekoala.cleanup"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kreativekoala.smartspace"
        minSdk = 26
        targetSdk = 36
        versionCode = 26
        versionName = "1.1.17"
        // Exit and check-in questions (feedback/ExitFeedback.kt): the per-app key for the lifecycle server. Blank = nothing is sent.
        // Release: ORG_GRADLE_PROJECT_exitFeedbackKey="$(security find-generic-password -s LIFECYCLE_KEY_SMARTSPACE -a app-lifecycle -w)"
        buildConfigField("String", "EXIT_FEEDBACK_KEY", "\"${(project.findProperty("exitFeedbackKey") as String?) ?: ""}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            // Credentials live outside the repo, in ~/.gradle/gradle.properties:
            // ANDROID_UPLOAD_STORE_FILE, ANDROID_UPLOAD_STORE_PASSWORD, ANDROID_UPLOAD_KEY_ALIAS, ANDROID_UPLOAD_KEY_PASSWORD
            val uploadStore = providers.gradleProperty("ANDROID_UPLOAD_STORE_FILE").orNull
            if (uploadStore != null) {
                storeFile = file(uploadStore)
                storePassword = providers.gradleProperty("ANDROID_UPLOAD_STORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("ANDROID_UPLOAD_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("ANDROID_UPLOAD_KEY_PASSWORD").get()
            } else if (gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }) {
                throw GradleException("Release signing needs ANDROID_UPLOAD_* in ~/.gradle/gradle.properties (see build.gradle.kts).")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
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
        buildConfig = true
    }

    // Keep every language in the bundle so the in-app language picker (and the Android 13+ per-app language setting) can
    // switch to a language other than the phone's languages without falling back to English. With language splits on,
    // Play delivers only the phone's languages.
    bundle {
        language {
            enableSplit = false
        }
    }
}

dependencies {
    // UserSignalKit: the exit and check-in questions (feedback/ExitFeedback.kt)
    implementation(project(":usersignal"))
    // Compose BOM
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    debugImplementation(libs.compose.ui.tooling)

    // AppCompat (for per-app language support)
    implementation(libs.appcompat)

    // Activity & Lifecycle
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    // Navigation
    implementation(libs.navigation.compose)

    // Hilt DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // DataStore
    implementation(libs.datastore.preferences)

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // Image Loading
    implementation(libs.coil.compose)
    implementation(libs.coil.video)

    // Media3 (Video Compression)
    implementation(libs.media3.transformer)
    implementation(libs.media3.effect)
    implementation(libs.media3.common)

    // WorkManager
    implementation(libs.work.runtime)
    implementation(libs.hilt.work)

    // Google Play Billing
    implementation(libs.billing)

    // Coroutines
    implementation(libs.coroutines.android)

    // Biometric
    implementation(libs.biometric)

    // Security
    implementation(libs.security.crypto)

    // Glance Widgets
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)

    // Google Sign-In
    implementation(libs.google.signin)

    // Play In-App Review, through the shared RatingKit library
    implementation(project(":ratingkit"))
    implementation(project(":enjoy"))
    implementation(project(":whatsnew"))

    // Splash Screen
    implementation(libs.splashscreen)

    // Core KTX
    implementation(libs.core.ktx)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.test.core)
    androidTestImplementation(libs.junit.ext)
    androidTestImplementation(libs.espresso)
    androidTestImplementation(composeBom)
    androidTestImplementation(libs.compose.ui.test)
    debugImplementation(libs.compose.ui.test.manifest)
}

// A release bundle without the exit-feedback key would ship the questions switched off: refuse to build it.
val exitFeedbackKeyForRelease = (project.findProperty("exitFeedbackKey") as String?).orEmpty()
tasks.matching { it.name == "bundleRelease" }.configureEach {
    doFirst {
        if (exitFeedbackKeyForRelease.isBlank()) throw GradleException("exitFeedbackKey is not set (Keychain LIFECYCLE_KEY_SMARTSPACE, account app-lifecycle)")
    }
}
