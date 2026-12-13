import org.gradle.api.Project

/**
 * Two lifecycle tasks in every module, so one command covers all modules without the slow
 * all-variant `check`: `./gradlew quality unitTest`.
 */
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
