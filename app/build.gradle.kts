plugins {
    alias(libs.plugins.tachi.android.application)
    alias(libs.plugins.tachi.android.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.metro)
    alias(libs.plugins.aboutlibraries)
}

aboutLibraries {
    // The generated definitions must be reproducible offline: no remote license or funding lookups.
    offlineMode = true
    collect {
        fetchRemoteLicense = false
        fetchRemoteFunding = false
    }
}

val keystorePath: Provider<String> = providers.environmentVariable("ANDROID_KEYSTORE_PATH")

// J2K's About "Build time", as yyyy-MM-dd'T'HH:mm'Z' in UTC. CI sets it for release and nightly builds; a clock read
// here would change BuildConfig on every run and defeat the build and configuration caches.
val buildTime: String = providers.environmentVariable("TACHI_BUILD_TIME").orElse("").get()

val trackerSecrets =
    listOf(
        "KITSU_CLIENT_ID" to "TACHI_KITSU_CLIENT_ID",
        "KITSU_CLIENT_SECRET" to "TACHI_KITSU_CLIENT_SECRET",
        "SHIKIMORI_CLIENT_ID" to "TACHI_SHIKIMORI_CLIENT_ID",
        "SHIKIMORI_CLIENT_SECRET" to "TACHI_SHIKIMORI_CLIENT_SECRET",
        "BANGUMI_CLIENT_ID" to "TACHI_BANGUMI_CLIENT_ID",
        "BANGUMI_CLIENT_SECRET" to "TACHI_BANGUMI_CLIENT_SECRET",
        "HIKKA_CLIENT_ID" to "TACHI_HIKKA_CLIENT_ID",
        "HIKKA_CLIENT_SECRET" to "TACHI_HIKKA_CLIENT_SECRET",
        "COMMIT_SHA" to "TACHI_COMMIT_SHA",
    )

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

        // Tracker OAuth clients come from the build's environment, never from the source; empty turns the login off.
        trackerSecrets.forEach { (field, variable) ->
            buildConfigField("String", field, "\"${providers.environmentVariable(variable).orElse("").get()}\"")
        }
    }

    buildFeatures {
        buildConfig = true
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
            // Fixed, so debug builds stay cacheable; About hides the row when it is empty.
            buildConfigField("String", "BUILD_TIME", "\"\"")
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
            buildConfigField("String", "BUILD_TIME", "\"$buildTime\"")
        }

        // Benchmark build with Compose slices in perfetto traces; never shipped.
        create("tracing") {
            initWith(getByName("release"))
            applicationIdSuffix = ".debug"
            matchingFallbacks += "release"
            signingConfig = signingConfigs.getByName("debug")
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

    bundle {
        language {
            enableSplit = false
        }
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/*.version", "DebugProbesKt.bin")
    }
}

// The motion tests record the screens for tools/motion/record.sh, which names the folder. Other runs leave them out.
val motionOutput: Provider<String> = providers.gradleProperty("tachi.motion.output")

tasks.withType<Test>().configureEach {
    if (motionOutput.isPresent) {
        systemProperty("tachi.motion.output", motionOutput.get())
        // The names of the downloaded chapters have accents, which a computer without a locale refuses.
        environment("LC_ALL", "C.UTF-8")
        outputs.upToDateWhen { false }
        maxParallelForks = 3
    } else {
        exclude("eu/kanade/tachiyomi/motion/**")
    }
}

baselineProfile {
    automaticGenerationDuringBuild = false
    mergeIntoMain = true
}

dependencies {
    "tracingImplementation"(libs.compose.runtime.tracing)
    implementation(projects.core.designsystem)
    implementation(projects.core.download)
    implementation(projects.core.extension)
    implementation(projects.core.network)
    implementation(projects.core.novel)
    implementation(projects.core.ui)
    implementation(projects.core.preferences)
    implementation(projects.feature.browse)
    implementation(projects.feature.downloads)
    implementation(projects.feature.extensions)
    implementation(projects.feature.library)
    implementation(projects.feature.manga)
    implementation(projects.feature.migration)
    implementation(projects.feature.more)
    implementation(libs.aboutlibraries.compose.m3)
    implementation(projects.feature.reader.manga)
    implementation(projects.feature.reader.novel)
    implementation(projects.feature.reader.shared)
    implementation(projects.feature.recents)
    implementation(projects.feature.settings)
    implementation(projects.feature.tracking)
    implementation(projects.feature.webview)
    implementation(projects.sourceLocal)
    implementation(projects.updater)

    // Extensions call it through the app class loader; the app itself does not.
    runtimeOnly(libs.imagedecoder)

    implementation(libs.sqldelight.android.driver)
    implementation(libs.coil.compose)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.work.runtime)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.serialization.protobuf)

    baselineProfile(projects.benchmark)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.glance.appwidget.testing)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.robolectric)
    testImplementation(libs.sqldelight.sqlite.driver)
}
