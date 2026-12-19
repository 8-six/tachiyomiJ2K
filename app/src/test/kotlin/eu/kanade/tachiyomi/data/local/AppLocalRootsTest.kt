package eu.kanade.tachiyomi.data.local

import android.app.Application
import android.content.Context
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.browse.state.LocalFolderAccess
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val GRANTED = "content://com.android.externalstorage.documents/tree/primary%3AManga"
private const val LOST = "content://com.android.externalstorage.documents/tree/primary%3AOld"

@RunWith(RobolectricTestRunner::class)
class AppLocalRootsTest {
    private val application = RuntimeEnvironment.getApplication() as Application

    private val preferences =
        Preferences(
            AndroidPreferenceStore(application.getSharedPreferences("local-roots", Context.MODE_PRIVATE)),
            PreferenceDefaults(),
        )

    private val access =
        object : LocalFolderAccess {
            override fun grantedTrees() = setOf(GRANTED)

            override fun keep(uri: String) = true

            override fun release(uri: String) = Unit

            override fun documentId(uri: String) =
                uri.substringAfterLast("tree/").replace(oldValue = "%3A", newValue = ":")
        }

    private val roots =
        AppLocalRoots(
            application = application,
            preferences = preferences,
            access = access,
            cache = DocumentTreeCache(application),
        )

    @Test
    fun `only picked folders that keep their grant are read, in the order they were added`() {
        preferences.localSourceFolders().set("$LOST\n$GRANTED")

        val trees = roots.trees().map { it.location }

        assertEquals(
            listOf("$GRANTED/document/primary%3AManga"),
            trees,
        )
    }

    @Test
    fun `the app's own local folders stay the fallback`() {
        preferences.localSourceFolders().set("")

        assertEquals(emptyList<String>(), roots.trees().map { it.location })
        assertEquals(AppLocalRoots.diskDirectories(application), roots.directories())
        assertEquals(application.filesDir.resolve("local"), roots.directories().last())
    }
}
