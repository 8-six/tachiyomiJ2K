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

// Add a module here only when its folder has code. See AGENTS.md, "Modules".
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
    ":core:testing",
    ":feature:library",
    ":feature:manga",
    ":feature:migration",
    ":feature:reader:manga",
    ":feature:reader:novel",
    ":feature:reader:shared",
    ":feature:webview",
    ":microbenchmark",
    ":source-api",
    ":source-local",
    ":source-novel-plugins",
    ":tools:ktlint-rules",
)
