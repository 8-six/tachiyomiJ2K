// The kotlin-dsl plugin and its Kotlin artifacts are resolved here before buildSrc's own repositories.
pluginManagement {
    repositories {
        // Google's mirror of Maven Central: CI runners get HTTP 429 from repo.maven.apache.org
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        gradlePluginPortal()
    }
}
