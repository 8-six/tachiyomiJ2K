plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.tachi.android.compose)
    alias(libs.plugins.metro)
}

android {
    namespace = "eu.kanade.tachiyomi.feature.library"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(projects.core.backup)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(projects.core.preferences)
    implementation(projects.core.ui)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.coil.compose)
    implementation(libs.compose.material.icons.core)
    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.sqldelight.sqlite.driver)
}

// Roborazzi captures of one test class come out blank after another class ran in the same JVM.
tasks.withType<Test>().configureEach {
    forkEvery = 1
}
