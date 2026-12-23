import com.android.build.api.dsl.CommonExtension
import io.github.takahirom.roborazzi.RoborazziExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
            pluginManager.apply("io.github.takahirom.roborazzi")

            val android = extensions.getByType<CommonExtension>()
            android.buildFeatures.compose = true
            android.testOptions.unitTests.isIncludeAndroidResources = true

            // The shared Robolectric setup is a package config, so a module's own robolectric.properties adds to it.
            val robolectric = isolated.rootProject.projectDirectory.dir("config/robolectric")
            val unitTest = android.sourceSets.getByName("test")
            unitTest.java.directories.add(robolectric.dir("java").asFile.path)
            unitTest.resources.directories.add(robolectric.dir("resources").asFile.path)

            val reports = layout.buildDirectory.dir("compose/reports")
            val metrics = layout.buildDirectory.dir("compose/metrics")
            val reportsEnabled = providers.gradleProperty("tachi.composeReports").orNull == "true"

            extensions.configure<ComposeCompilerGradlePluginExtension> {
                stabilityConfigurationFiles.add(isolated.rootProject.projectDirectory.file("config/compose-stability.conf"))

                // Off by default: reports change the compiler arguments, so normal builds stay untouched.
                if (reportsEnabled) {
                    reportsDestination.set(reports)
                    metricsDestination.set(metrics)
                }
            }

            if (reportsEnabled) {
                // An incremental compile writes reports only for the files it recompiled. Compile in full,
                // and declare the reports as outputs so the build cache restores them.
                tasks.withType<KotlinCompile>().configureEach {
                    incremental = false
                    outputs.dir(reports)
                    outputs.dir(metrics)
                }
            }

            extensions.configure<RoborazziExtension> {
                outputDir.set(layout.projectDirectory.dir("src/test/screenshots"))
            }

            val stabilityCheck =
                tasks.register<ComposeStabilityCheckTask>("checkComposeStability") {
                    group = "verification"
                    description = "Fails when a *Screen or *Content composable has an unstable parameter."
                    dependsOn(tasks.withType<KotlinCompile>().matching { compile -> "Test" !in compile.name })
                    enabledByProperty.set(reportsEnabled)
                    reportDirectory.set(reports)
                    result.set(layout.buildDirectory.file("reports/compose-stability.txt"))
                }

            // The compilation of the tests writes its report over the one of the screens, so it waits for the check.
            tasks.withType<KotlinCompile>().matching { compile -> "Test" in compile.name }.configureEach {
                mustRunAfter(stabilityCheck)
            }

            dependencies {
                val bom = platform(libs.library("compose-bom"))
                add("implementation", bom)
                add("implementation", libs.library("compose-ui"))
                add("implementation", libs.library("compose-material3"))
                add("implementation", libs.library("compose-ui-tooling-preview"))
                add("debugImplementation", libs.library("compose-ui-tooling"))
                add("debugImplementation", libs.library("compose-ui-test-manifest"))
                add("lintChecks", libs.library("compose-lint-checks"))

                add("testImplementation", bom)
                add("testImplementation", libs.library("compose-ui-test-junit4"))
                add("testImplementation", libs.library("robolectric"))
                add("testImplementation", libs.library("roborazzi"))
                add("testImplementation", libs.library("roborazzi-compose"))
                add("testImplementation", libs.library("junit4"))
                add("testRuntimeOnly", libs.library("junit-vintage-engine"))
            }

            configureQuality(composeRules = true)
        }
    }
}
