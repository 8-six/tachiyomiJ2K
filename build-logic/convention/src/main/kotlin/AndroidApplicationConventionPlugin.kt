import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("androidx.baselineprofile")

            extensions.configure<ApplicationExtension> {
                configureAndroid(this)
                defaultConfig.targetSdk = Sdk.TARGET
            }

            configureQuality()
            registerApkSizeCheck()
            registerLifecycleTasks(
                detekt = ANDROID_DETEKT_TASKS,
                lint = "lintDebug",
                unitTest = "testDebugUnitTest",
            )
        }
    }

    private fun Project.registerApkSizeCheck() {
        val budget = providers.gradleProperty("tachi.apkSizeBudgetKiB").map(String::toLong)

        extensions.configure<ApplicationAndroidComponentsExtension> {
            onVariants(selector().withBuildType("release")) { variant ->
                val name = variant.name.replaceFirstChar(Char::titlecase)

                tasks.register<ApkSizeCheckTask>("check${name}ApkSize") {
                    group = "verification"
                    description = "Fails when an APK of the ${variant.name} variant is larger than tachi.apkSizeBudgetKiB."
                    apkDirectory.set(variant.artifacts.get(SingleArtifact.APK))
                    budgetKiB.set(budget)
                    report.set(layout.buildDirectory.file("reports/apk-size/${variant.name}.txt"))
                }
            }
        }
    }
}
