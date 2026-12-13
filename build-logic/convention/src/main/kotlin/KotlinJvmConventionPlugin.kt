import org.gradle.api.Plugin
import org.gradle.api.Project

class KotlinJvmConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            configureKotlin()
            configureJvmRelease()
            configureJUnitPlatform()
            configureQuality()
            registerLifecycleTasks(detekt = listOf("detektMain", "detektTest"), lint = null, unitTest = "test")
        }
    }
}
