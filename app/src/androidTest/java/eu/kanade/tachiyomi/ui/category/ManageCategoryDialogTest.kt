package eu.kanade.tachiyomi.ui.category

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Resources
import android.widget.Button
import androidx.test.platform.app.InstrumentationRegistry
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Category
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.ui.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.UUID

class ManageCategoryDialogTest {
    @Test
    fun invalidNamesKeepDialogOpenAndValidNameSaves() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val targetContext = instrumentation.targetContext
        val id = UUID.randomUUID().toString()
        val dbFile = File(targetContext.cacheDir, "category-$id.db")
        val preferenceName = "category-$id"
        val isolated =
            object : ContextWrapper(targetContext) {
                override fun getApplicationContext(): Context = this

                override fun getResources(): Resources = targetContext.resources

                override fun getDatabasePath(name: String): File = dbFile

                override fun getSharedPreferences(
                    name: String?,
                    mode: Int,
                ): SharedPreferences = targetContext.getSharedPreferences(preferenceName, mode)
            }
        val db = DatabaseHelper(isolated)
        val preferences = PreferencesHelper(isolated)
        val duplicate = "duplicate-$id"
        val valid = "valid-$id"
        var activity: Activity? = null
        val dialog = ManageCategoryDialog(null) { }

        fun replaceDelegate(
            name: String,
            value: Any,
        ) {
            ManageCategoryDialog::class.java.getDeclaredField("${name}\$delegate").apply {
                isAccessible = true
                set(dialog, lazyOf(value))
            }
        }
        try {
            db.insertCategory(Category.create(duplicate)).executeAsBlocking()
            val launched =
                instrumentation.startActivitySync(
                    Intent(targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            activity = launched
            replaceDelegate("db", db)
            replaceDelegate("preferences", preferences)
            instrumentation.runOnMainSync { dialog.show(launched) }
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync {
                val save =
                    dialog.binding.root.rootView
                        .findViewById<Button>(android.R.id.button1)
                save.performClick()
                assertTrue(dialog.binding.root.isAttachedToWindow)
                assertEquals(
                    launched.getString(R.string.category_cannot_be_blank),
                    dialog.binding.categoryTextLayout.error
                        .toString(),
                )

                dialog.binding.title.setText(duplicate)
                save.performClick()
                assertTrue(dialog.binding.root.isAttachedToWindow)
                assertEquals(
                    launched.getString(R.string.category_with_name_exists),
                    dialog.binding.categoryTextLayout.error
                        .toString(),
                )
                assertEquals(
                    duplicate,
                    dialog.binding.title.text
                        .toString(),
                )

                dialog.binding.title.setText(valid)
                save.performClick()
            }
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync { assertFalse(dialog.binding.root.isAttachedToWindow) }
            assertTrue(db.getCategories().executeAsBlocking().any { it.name == valid })
        } finally {
            instrumentation.runOnMainSync { activity?.finish() }
            db.openHelper.close()
            listOf(dbFile, File("${dbFile.path}-wal"), File("${dbFile.path}-shm")).forEach { it.delete() }
            targetContext.deleteSharedPreferences(preferenceName)
        }
    }
}
