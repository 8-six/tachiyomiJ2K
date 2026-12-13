import kotlinx.benchmark.gradle.BenchmarksExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.allopen.gradle.AllOpenExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/**
 * JMH microbenchmarks through kotlinx-benchmark, in a separate `benchmark` source set.
 * Nothing here is part of `check` or `assemble`. Run `./gradlew :module:benchmark` or `smokeBenchmark`.
 */
class JvmBenchmarkConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.allopen")
            pluginManager.apply("org.jetbrains.kotlinx.benchmark")

            extensions.configure<AllOpenExtension> {
                annotation("org.openjdk.jmh.annotations.State")
            }

            val sourceSets = extensions.getByType<SourceSetContainer>()
            val main = sourceSets.getByName("main")
            sourceSets.create("benchmark")

            extensions.configure<KotlinJvmProjectExtension> {
                val compilations = this.target.compilations
                compilations.getByName("benchmark").associateWith(compilations.getByName("main"))
            }

            dependencies {
                add("benchmarkImplementation", main.output)
                add("benchmarkImplementation", libs.library("kotlinx-benchmark-runtime"))
            }

            configurations.getByName("benchmarkImplementation").extendsFrom(configurations.getByName("implementation"))

            extensions.configure<BenchmarksExtension> {
                targets.register("benchmark")
                configurations.named("main") {
                    warmups = WARMUPS
                    iterations = ITERATIONS
                    iterationTime = 1
                    iterationTimeUnit = "s"
                }
                configurations.register("smoke") {
                    warmups = 1
                    iterations = 2
                    iterationTime = SMOKE_ITERATION_MS
                    iterationTimeUnit = "ms"
                }
            }
        }
    }

    private companion object {
        const val WARMUPS = 3
        const val ITERATIONS = 5
        const val SMOKE_ITERATION_MS = 300L
    }
}
