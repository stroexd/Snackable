plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "app.snackable"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "app.snackable"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    // Release key comes from env vars (CI secrets) or ~/.gradle/gradle.properties, never from the repo.
    // Without them the release APK is simply built unsigned.
    fun secret(name: String) = providers.environmentVariable(name).orElse(providers.gradleProperty(name)).orNull
    val releaseKey = secret("SNACKABLE_KEYSTORE")?.let { path ->
        signingConfigs.create("release") {
            storeFile = file(path)
            storePassword = secret("SNACKABLE_KEYSTORE_PASSWORD")
            keyAlias = secret("SNACKABLE_KEY_ALIAS")
            keyPassword = secret("SNACKABLE_KEY_PASSWORD")
        }
    }

    buildTypes {
        // Debug installs next to the real app (own id, own label): testing never replaces it or its recipes.
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            manifestPlaceholders["appLabel"] = "Snackable Debug"
        }
        release {
            manifestPlaceholders["appLabel"] = "Snackable"
            signingConfig = releaseKey
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // Size: no kotlin-reflect metadata or coroutine debug probes needed at runtime; only de/en library strings.
    packaging { resources.excludes += listOf("/META-INF/**", "/kotlin/**", "DebugProbesKt.bin") }
    androidResources { localeFilters += listOf("de", "en") }
    dependenciesInfo { includeInApk = false; includeInBundle = false }
    testOptions.unitTests.isIncludeAndroidResources = true // Robolectric needs merged resources/manifest
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core) // the 13 icons; no longer transitive since material3 1.4
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    debugImplementation(libs.compose.ui.test.manifest) // test activity for createComposeRule; debug only, not in release
}

roborazzi { outputDir.set(rootProject.file("docs/screenshots")) }
