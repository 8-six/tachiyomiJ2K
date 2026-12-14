plugins {
    alias(libs.plugins.tachi.kotlin.jvm)
}

dependencies {
    api(projects.core.domain)
    api(projects.core.database)
    api(libs.kotlinx.coroutines.core)
    implementation(libs.sqldelight.coroutines)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.sqldelight.sqlite.driver)
}
