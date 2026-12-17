import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import dev.detekt.gradle.extensions.FailOnSeverity
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jlleitschuh.gradle.ktlint.KtlintExtension
import org.jlleitschuh.gradle.ktlint.reporter.ReporterType

internal fun Project.configureQuality(composeRules: Boolean = false) {
    pluginManager.apply("org.jlleitschuh.gradle.ktlint")
    pluginManager.apply("dev.detekt")

    extensions.configure<KtlintExtension> {
        version.set(libs.version("ktlint"))
        ignoreFailures.set(false)
        reporters {
            reporter(ReporterType.PLAIN)
        }
        filter {
            exclude { it.file.path.contains("/build/") }
        }
    }

    val rootDir = isolated.rootProject.projectDirectory

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig.set(true)
        allRules.set(true)
        parallel.set(false)
        failOnSeverity.set(FailOnSeverity.Info)
        config.setFrom(rootDir.file("config/detekt/detekt.yml"))

        if (composeRules) {
            config.from(rootDir.file("config/detekt/compose.yml"))
        }
    }

    // SQLDelight generates sources under build/ that the source set includes, and the team cannot change them.
    tasks.withType<Detekt>().configureEach {
        exclude { it.file.path.contains("/build/generated/") }
    }

    dependencies {
        add("ktlintRuleset", project(":tools:ktlint-rules"))

        if (composeRules) {
            add("detektPlugins", libs.library("compose-rules-detekt"))
        }
    }
}
