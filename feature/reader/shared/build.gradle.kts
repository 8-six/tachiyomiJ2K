plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.tachi.android.compose)
}

android {
    namespace = "eu.kanade.tachiyomi.feature.reader.shared"
}

dependencies {
    api(projects.core.data)
}
