pluginManagement {
    repositories {
        // Google's mirror of Maven Central: CI runners get HTTP 429 from repo.maven.apache.org
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        gradlePluginPortal()
        mavenCentral()
        google()
        maven { url=uri("https://jitpack.io") }
    }
}

rootProject.name = "tachiyomiJ2K"
include(":app")
