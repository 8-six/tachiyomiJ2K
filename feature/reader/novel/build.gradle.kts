plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.tachi.android.compose)
    alias(libs.plugins.metro)
}

android {
    namespace = "eu.kanade.tachiyomi.feature.reader.novel"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(projects.feature.reader.shared)
    implementation(projects.core.designsystem)
    implementation(projects.core.novel)
    implementation(projects.core.preferences)
    implementation(projects.core.ui)
    implementation(libs.compose.material.icons.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.coil.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.sqldelight.sqlite.driver)
}
