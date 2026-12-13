import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

/** Settings that every Android module shares: SDK levels, bytecode, build features, lint and tests. */
internal fun Project.configureAndroid(
    android: CommonExtension,
    unitTests: Boolean = true,
) {
    android.compileSdk = Sdk.COMPILE
    // AndroidX Compose 1.13 needs the 37.1 minor SDK.
    android.compileSdkMinor = Sdk.COMPILE_MINOR
    android.defaultConfig.minSdk = Sdk.MIN

    android.compileOptions.apply {
        sourceCompatibility = BYTECODE_VERSION
        targetCompatibility = BYTECODE_VERSION
    }

    // Turn off every build feature that no module uses. Each one adds tasks to every variant.
    android.buildFeatures.apply {
        aidl = false
        buildConfig = false
        resValues = false
        shaders = false
    }

    android.lint.apply {
        abortOnError = true
        warningsAsErrors = true
        checkDependencies = false
        // lintVital would run lint again inside assembleRelease. CI runs lintDebug instead.
        checkReleaseBuilds = false
        // Network-based version checks make the build depend on the day it runs. Renovate owns updates.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }

    configureKotlin()

    if (unitTests) {
        configureJUnitPlatform()
    }
}

/** JUnit Jupiter for plain tests. The vintage engine runs the JUnit 4 based Robolectric tests. */
internal fun Project.configureJUnitPlatform() {
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        maxParallelForks = 1
        failOnNoDiscoveredTests.set(false)
    }

    dependencies {
        add("testImplementation", platform(libs.library("junit-bom")))
        add("testImplementation", libs.library("junit-jupiter"))
        add("testRuntimeOnly", libs.library("junit-platform-launcher"))
    }
}
