plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.tachi.android.compose)
    alias(libs.plugins.metro)
}

android {
    namespace = "eu.kanade.tachiyomi.feature.reader.shared"
}

dependencies {
    api(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.ui)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.compose.material.icons.core)
}
