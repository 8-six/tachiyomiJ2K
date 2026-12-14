import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode

plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "eu.kanade.tachiyomi.source.api"

    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }

    lint {
        // The transitive androidx.preference dependency ships an obsolete lifecycle lint check.
        disable += "ObsoleteLintCustomCheck"
    }
}

kotlin {
    compilerOptions {
        // Extensions compiled against extension-lib expect JVM default interface methods and DefaultImpls.
        jvmDefault.set(JvmDefaultMode.ENABLE)
    }
}

dependencies {
    api(libs.androidx.preference)
    api(libs.injekt)
    api(libs.jsoup)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
    api(libs.kotlinx.serialization.json.okio)
    api(libs.okhttp)
    api(libs.okio)
    api(libs.rxjava)

    implementation(libs.quickjs.kt.android)
    testImplementation(libs.quickjs.kt.jvm)
    testImplementation(libs.kotlinx.coroutines.test)
}

configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    exclude(group = "io.github.dokar3", module = "quickjs-kt-android")
}
