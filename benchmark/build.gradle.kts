plugins {
    alias(libs.plugins.tachi.android.benchmark)
}

android {
    namespace = "eu.kanade.tachiyomi.benchmark"
}

baselineProfile {
    // Use a real device connected through adb. No Gradle managed device: it needs a large system image.
    useConnectedDevices = true
}
