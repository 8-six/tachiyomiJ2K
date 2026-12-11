plugins {
    `kotlin-dsl`
}
repositories {
    // Google's mirror of Maven Central: CI runners get HTTP 429 from repo.maven.apache.org
    maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
    mavenCentral()
}
