plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.tachi.android.compose)
}

android {
    namespace = "eu.kanade.tachiyomi.core.designsystem"
}

dependencies {
    implementation(libs.material.color.utilities)
}
