plugins {
    alias(libs.plugins.tachi.android.application)
    alias(libs.plugins.tachi.android.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.metro)
}

// Release signing comes from the environment only. Without it, release builds are unsigned
// and nightly builds fall back to the local debug key. Never commit a keystore.
val keystorePath: Provider<String> = providers.environmentVariable("ANDROID_KEYSTORE_PATH")

android {
    namespace = "eu.kanade.tachiyomi"

    defaultConfig {
        applicationId = "eu.kanade.tachiyomi"
        versionCode =
            providers
                .environmentVariable("TACHI_VERSION_CODE")
                .orElse("1")
                .get()
                .toInt()
        versionName = providers.environmentVariable("TACHI_VERSION_NAME").orElse("0.1.0").get()
    }

    signingConfigs {
        if (keystorePath.isPresent) {
            create("release") {
                storeFile = file(keystorePath.get())
                storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }

        create("nightly") {
            initWith(getByName("release"))
            applicationIdSuffix = ".nightly"
            versionNameSuffix = "-nightly"
            matchingFallbacks += "release"
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
            isUniversalApk = true
        }
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/*.version", "DebugProbesKt.bin")
    }
}

baselineProfile {
    // Profiles are generated on demand on a device; see AGENTS.md, "Performance".
    automaticGenerationDuringBuild = false
    mergeIntoMain = true
}

dependencies {
    implementation(projects.core.designsystem)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.serialization.core)

    baselineProfile(projects.benchmark)

    testImplementation(libs.kotlinx.coroutines.test)
}
