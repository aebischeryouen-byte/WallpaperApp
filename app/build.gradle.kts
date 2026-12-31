plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// GitHub builds count from 100, so they always install over the first test builds.
val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toInt()?.plus(100) ?: (System.getenv("BUILD_NUMBER") ?: "1").toInt()

// gradle bundleRelease -Pplay: the version for the Play Store, with its own id, a secret key and no location in the background.
val play = project.hasProperty("play")

android {
    namespace = "ch.youen.stmoritz"
    compileSdk = 36

    defaultConfig {
        applicationId = if (play) "ch.youen.pixelpanorama" else "ch.youen.stmoritz"
        minSdk = 29
        targetSdk = 36
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"
    }

    // One fixed key, so every new APK installs over the old one.
    signingConfigs {
        create("shared") {
            storeFile = file("../signing/app.keystore")
            storePassword = "stmoritz"
            keyAlias = "app"
            keyPassword = "stmoritz"
        }
        if (play) create("play") {
            storeFile = file(System.getenv("PLAY_KEYSTORE") ?: "missing.keystore")
            storePassword = System.getenv("PLAY_STORE_PASSWORD")
            keyAlias = System.getenv("PLAY_KEY_ALIAS")
            keyPassword = System.getenv("PLAY_KEY_PASSWORD")
        }
    }

    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("shared") }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (play) "play" else "shared")
        }
    }

    if (play) sourceSets.getByName("release").manifest.srcFile("src/play/AndroidManifest.xml")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.android.billingclient:billing:8.3.0")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
