import org.gradle.api.Project

internal val ANDROID_DETEKT_TASKS = listOf("detektDebug", "detektDebugUnitTest")

// `check` runs lint and tests for every variant. These cover the debug variant only.
// The plain `detekt` task skips every rule that needs type resolution, such as the coroutines rules.
internal fun Project.registerLifecycleTasks(
    detekt: List<String>,
    lint: String?,
    unitTest: String?,
) {
    tasks.register("quality") {
        group = "verification"
        description = "ktlint, detekt and Android Lint (debug) for this module."
        dependsOn("ktlintCheck")
        dependsOn(detekt)
        lint?.let { dependsOn(it) }
    }

    tasks.register("unitTest") {
        group = "verification"
        description = "JVM unit tests (debug variant) for this module."
        unitTest?.let { dependsOn(it) }
    }
}
