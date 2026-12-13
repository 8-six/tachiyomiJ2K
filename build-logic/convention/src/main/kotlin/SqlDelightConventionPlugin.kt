import app.cash.sqldelight.gradle.SqlDelightExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * SQLDelight for `:core:database`. No module applies it yet.
 * Before the first use, add `alias(libs.plugins.sqldelight) apply false` to the root build script.
 */
class SqlDelightConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("app.cash.sqldelight")

            extensions.configure<SqlDelightExtension> {
                databases.register("TachiDatabase") {
                    packageName.set("eu.kanade.tachiyomi.core.database")
                    schemaOutputDirectory.set(layout.projectDirectory.dir("src/main/sqldelight/databases"))
                    verifyMigrations.set(true)
                    generateAsync.set(false)
                }
            }
        }
    }
}
