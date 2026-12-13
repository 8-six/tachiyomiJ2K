import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Fails when any APK in [apkDirectory] is larger than [budgetKiB]. The universal APK is the largest. */
@CacheableTask
abstract class ApkSizeCheckTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val apkDirectory: DirectoryProperty

    @get:Input
    abstract val budgetKiB: Property<Long>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val apks = apkDirectory.get().asFile.listFiles { file -> file.extension == "apk" }.orEmpty().sortedBy { it.name }

        if (apks.isEmpty()) {
            throw GradleException("No APK found in ${apkDirectory.get().asFile}.")
        }

        val budget = budgetKiB.get()
        val lines = apks.map { apk -> "${apk.name}: ${apk.length() / BYTES_PER_KIB} KiB (budget $budget KiB)" }
        report.get().asFile.writeText(lines.joinToString(separator = "\n", postfix = "\n"))
        lines.forEach { logger.lifecycle(it) }

        val overBudget = apks.filter { it.length() / BYTES_PER_KIB > budget }

        if (overBudget.isNotEmpty()) {
            throw GradleException(
                "APK size budget exceeded: ${overBudget.joinToString { it.name }}. " +
                    "Shrink the APK or raise tachi.apkSizeBudgetKiB and record why in docs/performance.md.",
            )
        }
    }

    private companion object {
        const val BYTES_PER_KIB = 1024
    }
}
