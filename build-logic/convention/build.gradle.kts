plugins {
    `kotlin-dsl`
}

group = "eu.kanade.tachiyomi.buildlogic"

kotlin {
    jvmToolchain(21)
}

// compileOnly: the root build script loads the plugins, so each one exists once per build.
dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
    compileOnly(libs.kotlin.allopen.gradle.plugin)
    compileOnly(libs.baselineprofile.gradle.plugin)
    compileOnly(libs.kotlinx.benchmark.gradle.plugin)
    compileOnly(libs.roborazzi.gradle.plugin)
    compileOnly(libs.ktlint.gradle.plugin)
    compileOnly(libs.detekt.gradle.plugin)
    // Add SQLDelight to the root plugins block when the first module applies tachi.sqldelight.
    compileOnly(libs.sqldelight.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "tachi.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }

        register("androidLibrary") {
            id = "tachi.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }

        register("androidCompose") {
            id = "tachi.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }

        register("androidBenchmark") {
            id = "tachi.android.benchmark"
            implementationClass = "AndroidBenchmarkConventionPlugin"
        }

        register("kotlinJvm") {
            id = "tachi.kotlin.jvm"
            implementationClass = "KotlinJvmConventionPlugin"
        }

        register("jvmBenchmark") {
            id = "tachi.jvm.benchmark"
            implementationClass = "JvmBenchmarkConventionPlugin"
        }

        register("sqldelight") {
            id = "tachi.sqldelight"
            implementationClass = "SqlDelightConventionPlugin"
        }
    }
}
