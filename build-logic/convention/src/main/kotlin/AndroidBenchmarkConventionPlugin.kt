import com.android.build.api.dsl.TestExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Macrobenchmark and baseline profile producer module. Runs only on a device, on demand. */
class AndroidBenchmarkConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.test")
            pluginManager.apply("androidx.baselineprofile")

            extensions.configure<TestExtension> {
                configureAndroid(this, unitTests = false)
                defaultConfig.targetSdk = Sdk.TARGET
                defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                targetProjectPath = ":app"
                experimentalProperties["android.experimental.self-instrumenting"] = true
            }

            dependencies {
                add("implementation", libs.library("androidx-benchmark-macro-junit4"))
                add("implementation", libs.library("androidx-test-ext-junit"))
                add("implementation", libs.library("androidx-test-uiautomator"))
            }

            configureQuality()
            registerLifecycleTasks(lint = null, unitTest = null)
        }
    }
}
