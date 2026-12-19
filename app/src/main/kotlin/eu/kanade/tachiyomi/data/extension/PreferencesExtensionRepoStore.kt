package eu.kanade.tachiyomi.data.extension

import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import eu.kanade.tachiyomi.extension.ExtensionRepoStore
import eu.kanade.tachiyomi.extension.RepoMetadata
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Keeps the repository list and the repository metadata in [preferences], as JSON.
 *
 * A list that was never saved is the default list. A list the user emptied stays empty: the key exists with `[]`.
 */
class PreferencesExtensionRepoStore(
    private val preferences: SharedPreferences,
    private val json: Json,
) : ExtensionRepoStore {
    private val lock = Any()

    private val reposSerializer = ListSerializer(StoredRepo.serializer())
    private val metadataSerializer = MapSerializer(String.serializer(), RepoMetadata.serializer())

    private val storedRepos: List<StoredRepo>
        get() = read(REPOS_KEY, reposSerializer, DEFAULT_REPOS)

    private val storedMetadata: Map<String, RepoMetadata>
        get() = read(METADATA_KEY, metadataSerializer, emptyMap())

    fun repos(): List<StoredRepo> = synchronized(lock) { storedRepos }

    fun metadata(): Map<String, RepoMetadata> = synchronized(lock) { storedMetadata }

    /** Emits at once and after every change of the list or the metadata, a restored backup's included. */
    fun changes(): Flow<Unit> =
        callbackFlow {
            val listener =
                SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    if (key == REPOS_KEY || key == METADATA_KEY || key == null) trySend(Unit)
                }

            preferences.registerOnSharedPreferenceChangeListener(listener)
            trySend(Unit)
            awaitClose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
        }.conflate()

    /** False when [url] is already in the list. */
    fun add(url: String): Boolean =
        synchronized(lock) {
            val repos = storedRepos
            val isNew = repos.none { it.url == url }

            if (isNew) {
                write(REPOS_KEY, reposSerializer, repos + StoredRepo(url))
            }

            isNew
        }

    fun remove(url: String) {
        synchronized(lock) {
            write(REPOS_KEY, reposSerializer, storedRepos.filterNot { it.url == url })
            write(METADATA_KEY, metadataSerializer, storedMetadata - url)
        }
    }

    fun setEnabled(
        url: String,
        isEnabled: Boolean,
    ) {
        synchronized(lock) {
            write(
                REPOS_KEY,
                reposSerializer,
                storedRepos.map { if (it.url == url) it.copy(isEnabled = isEnabled) else it },
            )
        }
    }

    override fun enabledRepos(): List<String> = repos().filter { it.isEnabled }.map { it.url }

    override fun replaceRepo(
        oldUrl: String,
        newUrl: String,
    ) {
        synchronized(lock) {
            val repos = storedRepos

            if (repos.any { it.url == oldUrl }) {
                // A pointer can lead to a repository that is already listed: keep one entry, not two.
                val replaced = repos.map { if (it.url == oldUrl) it.copy(url = newUrl) else it }

                write(REPOS_KEY, reposSerializer, replaced.distinctBy { it.url })
                write(METADATA_KEY, metadataSerializer, storedMetadata.renamed(oldUrl, newUrl))
            }
        }
    }

    override fun saveMetadata(
        indexUrl: String,
        metadata: RepoMetadata,
    ) {
        synchronized(lock) {
            write(METADATA_KEY, metadataSerializer, storedMetadata + (indexUrl to metadata))
        }
    }

    // A damaged value must not stop the app from listing repositories. The next write replaces it.
    private fun <T> read(
        key: String,
        serializer: KSerializer<T>,
        fallback: T,
    ): T {
        val stored = preferences.getString(key, null) ?: return fallback

        return try {
            json.decodeFromString(serializer, stored)
        } catch (e: SerializationException) {
            Log.w(TAG, "Ignoring unreadable extension repository preferences", e)
            fallback
        }
    }

    private fun <T> write(
        key: String,
        serializer: KSerializer<T>,
        value: T,
    ) {
        preferences.edit { putString(key, json.encodeToString(serializer, value)) }
    }

    companion object {
        const val PREFERENCES_NAME = "extension_repos"

        /** The pointer Keiyoushi publishes; the index it names is followed and stored by the repository client. */
        const val KEIYOUSHI_REPO_URL = "https://github.com/keiyoushi/extensions/raw/repo/repo.json"

        private const val REPOS_KEY = "repos"
        private const val METADATA_KEY = "metadata"
        private const val TAG = "ExtensionRepoStore"
        private val DEFAULT_REPOS = listOf(StoredRepo(KEIYOUSHI_REPO_URL))
    }
}

private fun Map<String, RepoMetadata>.renamed(
    oldUrl: String,
    newUrl: String,
): Map<String, RepoMetadata> {
    val moved = this[oldUrl]

    return if (moved == null) this else this - oldUrl + (newUrl to (this[newUrl] ?: moved))
}
