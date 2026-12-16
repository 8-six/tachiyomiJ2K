package eu.kanade.tachiyomi.core.preferences

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SourcePreferencesTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.sourcePreferenceStore("source_1").clear()
        context.sourcePreferenceStore("source_2").clear()
        AndroidPreferenceStore(context).clear()
    }

    @Test
    fun `source preference stores use one private file per key`() {
        val first = context.sourcePreferenceStore("source_1")
        val second = context.sourcePreferenceStore("source_2")
        val main = AndroidPreferenceStore(context)

        first.getInt("page", 0).set(7)
        second.getInt("page", 0).set(9)

        assertEquals(7, first.getInt("page", 0).get())
        assertEquals(9, second.getInt("page", 0).get())
        assertEquals(0, main.getInt("page", 0).get())
        assertEquals(7, AndroidPreferenceStore(context.sourcePreferences("source_1")).getInt("page", 0).get())
        assertFalse(context.sourcePreferences("source_1") === context.sourcePreferences("source_2"))
    }

    @Test
    fun `source snapshots capture and restore per source file`() {
        val first = context.sourcePreferenceStore("source_1")
        val second = context.sourcePreferenceStore("source_2")

        first.getBoolean("flag", false).set(true)
        first.getString(key = "token", defaultValue = "").set("secret")
        first.getString(key = Preference.privateKey("token"), defaultValue = "").set("private")
        second.getString(key = "token", defaultValue = "").set("other")

        val snapshot = PreferenceSnapshot.capture(first, includePrivate = false)

        first.clear()
        first.getString(key = "token", defaultValue = "").set("hidden")

        val report = snapshot.restoreTo(first)

        assertEquals(setOf("flag", "token"), report.restoredKeys)
        assertEquals(true, first.getBoolean("flag", false).get())
        assertEquals("secret", first.getString(key = "token", defaultValue = "").get())
        assertFalse(first.getAll().containsKey(Preference.privateKey("token")))
        assertEquals("other", second.getString(key = "token", defaultValue = "").get())
    }
}
