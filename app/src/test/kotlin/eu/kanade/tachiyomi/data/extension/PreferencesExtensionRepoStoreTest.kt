package eu.kanade.tachiyomi.data.extension

import android.content.Context
import android.content.SharedPreferences
import android.os.Looper
import eu.kanade.tachiyomi.extension.RepoMetadata
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PreferencesExtensionRepoStoreTest {
    private val preferences: SharedPreferences =
        RuntimeEnvironment.getApplication().getSharedPreferences("repo-store-test", Context.MODE_PRIVATE)

    private fun store() = PreferencesExtensionRepoStore(preferences, Json)

    @Test
    fun `the default list holds only the Keiyoushi pointer`() {
        assertEquals(listOf(PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL), store().enabledRepos())
        assertEquals(
            "https://github.com/keiyoushi/extensions/raw/repo/repo.json",
            PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL,
        )
    }

    @Test
    fun `removing the default repository leaves an empty list that survives a restart`() {
        store().remove(PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL)

        assertTrue(store().repos().isEmpty())
        assertTrue(store().enabledRepos().isEmpty())
    }

    @Test
    fun `an added repository is kept after the default`() {
        val isNew = store().add("https://example.org/index.min.json")

        assertTrue(isNew)
        assertEquals(
            listOf(PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL, "https://example.org/index.min.json"),
            store().enabledRepos(),
        )
    }

    @Test
    fun `adding a listed repository changes nothing`() {
        assertFalse(store().add(PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL))
        assertEquals(1, store().repos().size)
    }

    @Test
    fun `a disabled repository is not fetched but stays listed`() {
        store().setEnabled(PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL, isEnabled = false)

        assertTrue(store().enabledRepos().isEmpty())
        assertEquals(
            listOf(StoredRepo(PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL, isEnabled = false)),
            store().repos(),
        )
    }

    @Test
    fun `replacing a repository keeps its enabled state and moves its metadata`() {
        val old = PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL
        val metadata = RepoMetadata(name = "Keiyoushi", website = "https://keiyoushi.github.io")

        store().saveMetadata(old, metadata)
        store().setEnabled(old, isEnabled = false)
        store().replaceRepo(oldUrl = old, newUrl = "https://example.org/index.min.json")

        assertEquals(listOf(StoredRepo("https://example.org/index.min.json", isEnabled = false)), store().repos())
        assertEquals(metadata, store().metadata()["https://example.org/index.min.json"])
        assertNull(store().metadata()[old])
    }

    @Test
    fun `replacing a repository by a listed one keeps one entry`() {
        store().add("https://example.org/index.min.json")
        store().replaceRepo(
            oldUrl = PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL,
            newUrl = "https://example.org/index.min.json",
        )

        assertEquals(listOf("https://example.org/index.min.json"), store().enabledRepos())
    }

    @Test
    fun `replacing a missing repository changes nothing`() {
        store().replaceRepo(oldUrl = "https://missing.example/repo.json", newUrl = "https://example.org/index.min.json")

        assertEquals(listOf(PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL), store().enabledRepos())
    }

    @Test
    fun `removing a repository removes its metadata`() {
        store()
            .saveMetadata(
                PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL,
                RepoMetadata(name = "Keiyoushi", website = "https://k.example"),
            )
        store().remove(PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL)

        assertNull(store().metadata()[PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL])
    }

    @Test
    fun `unreadable stored data falls back to the defaults`() {
        preferences
            .edit()
            .putString("repos", "not json")
            .putString("metadata", "{")
            .commit()

        assertEquals(listOf(PreferencesExtensionRepoStore.KEIYOUSHI_REPO_URL), store().enabledRepos())
        assertNull(store().metadata()["anything"])
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun `changes emit at once and after every write`() =
        runTest {
            val store = store()
            val seen = mutableListOf<Unit>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { store.changes().collect { seen += it } }

            store.add("https://example.org/index.min.json")
            store.saveMetadata("https://example.org/index.min.json", RepoMetadata(name = "Example", website = ""))
            shadowOf(Looper.getMainLooper()).idle()
            job.cancel()

            assertEquals(3, seen.size)
            assertEquals("Example", store.metadata()["https://example.org/index.min.json"]?.name)
        }
}
