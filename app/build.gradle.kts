plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// GitHub builds count from 100, so they always install over the first test builds.
val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toInt()?.plus(100) ?: (System.getenv("BUILD_NUMBER") ?: "1").toInt()

android {
    namespace = "ch.youen.stmoritz"
    compileSdk = 35

    defaultConfig {
        applicationId = "ch.youen.stmoritz"
        minSdk = 29
        targetSdk = 35
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"
    }

    buildFeatures { buildConfig = true }

    // Two apps from one code: Pro with all places, Free with a choice of them. They can be installed side by side.
    flavorDimensions += "edition"
    productFlavors {
        create("pro") { dimension = "edition"; buildConfigField("boolean", "FREE", "false") }
        create("free") { dimension = "edition"; applicationIdSuffix = ".free"; buildConfigField("boolean", "FREE", "true") }
    }

    // One fixed key, so every new APK installs over the old one.
    signingConfigs {
        create("shared") {
            storeFile = file("../signing/app.keystore")
            storePassword = "stmoritz"
            keyAlias = "app"
            keyPassword = "stmoritz"
        }
    }

    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("shared") }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shared")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
}
