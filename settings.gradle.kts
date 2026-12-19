pluginManagement {
    includeBuild("build-logic")

    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Google's mirror of Maven Central: no 429 rate limit on CI runners. Central stays as the fallback.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS

    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Google's mirror of Maven Central: no 429 rate limit on CI runners. Central stays as the fallback.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        // Injekt is published only on JitPack. Extensions resolve it at runtime from the host.
        maven("https://jitpack.io") {
            content {
                includeGroup("com.github.mihonapp")
            }
        }
    }
}

rootProject.name = "tachi"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// Add a module here only when its folder has code. See docs/rules/architecture.md, "Modules".
include(
    ":app",
    ":benchmark",
    ":core:backup",
    ":core:data",
    ":core:database",
    ":core:designsystem",
    ":core:domain",
    ":core:download",
    ":core:extension",
    ":core:network",
    ":core:novel",
    ":core:preferences",
    ":core:testing",
    ":core:track",
    ":core:ui",
    ":feature:browse",
    ":feature:downloads",
    ":feature:extensions",
    ":feature:library",
    ":feature:manga",
    ":feature:migration",
    ":feature:more",
    ":feature:reader:manga",
    ":feature:reader:novel",
    ":feature:reader:shared",
    ":feature:recents",
    ":feature:settings",
    ":feature:tracking",
    ":feature:webview",
    ":microbenchmark",
    ":source-api",
    ":source-local",
    ":source-novel-plugins",
    ":tools:ktlint-rules",
    ":updater",
)
