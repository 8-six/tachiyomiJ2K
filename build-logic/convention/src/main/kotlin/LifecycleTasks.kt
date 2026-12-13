import org.gradle.api.Project

// `check` runs lint and tests for every variant. These cover the debug variant only.
internal fun Project.registerLifecycleTasks(lint: String?, unitTest: String?) {
    tasks.register("quality") {
        group = "verification"
        description = "ktlint, detekt and Android Lint (debug) for this module."
        dependsOn("ktlintCheck", "detekt")
        lint?.let { dependsOn(it) }
    }

    tasks.register("unitTest") {
        group = "verification"
        description = "JVM unit tests (debug variant) for this module."
        unitTest?.let { dependsOn(it) }
    }
}
