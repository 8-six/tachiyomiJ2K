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
    ":microbenchmark",
)
