import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Reads the Compose compiler reports (`*-composables.txt`) and fails when a screen-level composable,
 * a function named `*Screen` or `*Content`, has an unstable parameter. ViewModel parameters are
 * allowed: only `*Screen` functions take a ViewModel, and they pass plain state down to `*Content`.
 */
@CacheableTask
abstract class ComposeStabilityCheckTask : DefaultTask() {
    @get:Input
    abstract val enabledByProperty: Property<Boolean>

    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val reportDirectory: DirectoryProperty

    @get:OutputFile
    abstract val result: RegularFileProperty

    @TaskAction
    fun check() {
        if (!enabledByProperty.get()) {
            throw GradleException("Run with -Ptachi.composeReports=true. Normal builds do not write Compose reports.")
        }

        val reports = reportDirectory.get().asFileTree.matching { include("**/*-composables.txt") }.files

        if (reports.isEmpty()) {
            throw GradleException("No Compose compiler reports in ${reportDirectory.get().asFile}.")
        }

        val problems = reports.flatMap { findUnstableScreenParameters(it.readText()) }.sorted()
        result.get().asFile.writeText(problems.joinToString(separator = "\n", postfix = "\n"))

        if (problems.isNotEmpty()) {
            throw GradleException(
                "Screen-level composables with unstable parameters:\n" + problems.joinToString("\n") +
                    "\nMake the type immutable, or add it to config/compose-stability.conf if it is stable.",
            )
        }
    }

    private companion object {
        val FUNCTION = Regex("""fun (?:[\w.]+\.)?(\w+(?:Screen|Content))\(\n(.*?)\n\)""", RegexOption.DOT_MATCHES_ALL)
        val UNSTABLE = Regex("""^\s*unstable (\w+): (\S+)""")

        fun findUnstableScreenParameters(report: String): List<String> =
            FUNCTION.findAll(report).flatMap { function ->
                val name = function.groupValues[1]

                function.groupValues[2].lineSequence()
                    .mapNotNull { UNSTABLE.find(it) }
                    .filterNot { it.groupValues[2].removeSuffix("?").endsWith("ViewModel") }
                    .map { "$name(${it.groupValues[1]}: ${it.groupValues[2]})" }
            }.toList()
    }
}
