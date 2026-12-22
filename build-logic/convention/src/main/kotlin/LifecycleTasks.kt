import org.gradle.api.Project

internal val ANDROID_DETEKT_TASKS = listOf("detektDebug", "detektDebugUnitTest")

// `check` runs lint and tests for every variant. These cover the debug variant only.
// The plain `detekt` task skips every rule that needs type resolution, such as the coroutines rules.
internal fun Project.registerLifecycleTasks(
    detekt: List<String>,
    lint: String?,
    unitTest: String?,
) {
    // The same detekt tasks as `quality`, so CI can run them on a machine of their own. `detektMain` would add every
    // variant of an Android module.
    tasks.register("typedDetekt") {
        group = "verification"
        description = "detekt with type resolution for this module."
        dependsOn(detekt)
    }

    tasks.register("quality") {
        group = "verification"
        description = "ktlint, detekt and Android Lint (debug) for this module."
        dependsOn("ktlintCheck")
        dependsOn("typedDetekt")
        lint?.let { dependsOn(it) }
    }

    tasks.register("unitTest") {
        group = "verification"
        description = "JVM unit tests (debug variant) for this module."
        unitTest?.let { dependsOn(it) }
    }
}
