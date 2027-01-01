// For a machine where Maven Central answers 429 and JitPack is blocked. tools/cloud/setup.sh puts it in ~/.gradle/init.d.

val central = uri("https://maven-central.storage-download.googleapis.com/maven2/")
val injekt = File(gradle.gradleUserHomeDir, "injekt")

fun RepositoryHandler.redirect() =
    withType<MavenArtifactRepository>().configureEach {
        when (url.host) {
            "repo.maven.apache.org" -> url = central
            "jitpack.io" -> if (injekt.exists()) url = injekt.toURI()
        }
    }

beforeSettings {
    pluginManagement.repositories.redirect()
    dependencyResolutionManagement.repositories.redirect()
}
