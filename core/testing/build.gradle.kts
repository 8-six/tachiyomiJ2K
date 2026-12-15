plugins {
    alias(libs.plugins.tachi.kotlin.jvm)
}

dependencies {
    api(platform(libs.junit.bom))
    api(libs.junit.jupiter)
    api(libs.kotlinx.coroutines.test)
}
