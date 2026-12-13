plugins {
    alias(libs.plugins.tachi.android.benchmark)
}

android {
    namespace = "eu.kanade.tachiyomi.benchmark"
}

baselineProfile {
    // A managed device would download a large system image, and emulator numbers are meaningless.
    useConnectedDevices = true
}
