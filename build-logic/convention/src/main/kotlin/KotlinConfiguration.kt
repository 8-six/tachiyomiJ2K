import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

internal val BYTECODE_VERSION: JavaVersion = JavaVersion.VERSION_17

internal fun Project.configureKotlin() {
    extensions.configure<KotlinProjectExtension> {
        jvmToolchain(Sdk.TOOLCHAIN)
    }

    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            allWarningsAsErrors.set(true)
        }
    }
}

// JVM modules only: AGP rejects --release because it sets up the Android bootclasspath itself.
internal fun Project.configureJvmRelease() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions.freeCompilerArgs.add("-Xjdk-release=17")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(BYTECODE_VERSION.majorVersion.toInt())
    }
}
