plugins {
    alias(libs.plugins.tachi.kotlin.jvm)
    alias(libs.plugins.tachi.sqldelight)
}

dependencies {
    testImplementation(libs.sqldelight.sqlite.driver)
}
