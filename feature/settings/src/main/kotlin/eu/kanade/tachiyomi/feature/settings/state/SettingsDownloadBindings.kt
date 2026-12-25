package eu.kanade.tachiyomi.feature.settings.state

import android.provider.DocumentsContract
import androidx.core.net.toUri
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.local.SafTreeLabel

/** The preferences of the Downloads page. */
internal class SettingsDownloadBindings(
    private val preferences: Preferences,
) {
    private val toggles: Map<SettingsDownloadToggle, Preference<Boolean>> =
        with(preferences) {
            mapOf(
                SettingsDownloadToggle.ONLY_OVER_WIFI to downloadOnlyOverWifi(),
                SettingsDownloadToggle.SAVE_AS_CBZ to saveChaptersAsCBZ(),
                SettingsDownloadToggle.SPLIT_TALL_IMAGES to splitTallImages(),
                SettingsDownloadToggle.REMOVE_WHEN_MARKED_READ to removeAfterMarkedAsRead(),
                SettingsDownloadToggle.REMOVE_BOOKMARKED to removeBookmarkedChapters(),
                SettingsDownloadToggle.DOWNLOAD_NEW to downloadNewChapters(),
            )
        }

    private val choices: Map<SettingsDownloadChoice, Preference<Int>> =
        with(preferences) {
            mapOf(
                SettingsDownloadChoice.CONCURRENT_SOURCES to numberOfConcurrentSourceDownloads(),
                SettingsDownloadChoice.CONCURRENT_PAGES to numberOfConcurrentPageDownloads(),
                SettingsDownloadChoice.REMOVE_AFTER_READ to removeAfterReadSlots(),
                SettingsDownloadChoice.DOWNLOAD_AHEAD to autoDownloadWhileReading(),
                SettingsDownloadChoice.DELETE_REMOVED to deleteRemovedChapters(),
            )
        }

    // The location row only shows the folder; the download storage page changes it, so it is not bound here.
    val bound: List<Preference<*>> =
        toggles.values +
            choices.values +
            listOf(preferences.removeExcludeCategories(), preferences.downloadNewChaptersInCategories())

    /** The categories row of download new chapters also holds the excluded categories. */
    val linked: Map<String, Preference<*>> =
        mapOf(preferences.downloadNewChaptersInCategories().key() to preferences.excludeCategoriesInDownloadNew())

    /** Changes [bound] does not cover that the page still shows. */
    val watched: List<Preference<*>> = listOf(preferences.downloadsDirectory())

    fun load(): SettingsDownloadState =
        SettingsDownloadState(
            toggles = toggles.mapValues { (_, preference) -> preference.get() },
            choices = choices.mapValues { (_, preference) -> preference.get() },
            location = downloadLocation(preferences.downloadsDirectory().get()),
            removeExcludedCategories = preferences.removeExcludeCategories().get(),
            downloadNewCategories = preferences.downloadNewChaptersInCategories().get(),
            downloadNewCategoriesExcluded = preferences.excludeCategoriesInDownloadNew().get(),
        )

    fun persist(event: SettingsEvent.Downloads) {
        when (event) {
            is SettingsEvent.DownloadToggleChanged -> {
                toggles.getValue(event.toggle).set(event.isEnabled)
            }

            is SettingsEvent.DownloadChoiceChanged -> {
                choices.getValue(event.choice).set(event.value)
            }

            is SettingsEvent.RemoveExcludedCategoriesChanged -> {
                preferences.removeExcludeCategories().set(event.values)
            }

            is SettingsEvent.DownloadNewCategoriesChanged -> {
                preferences.downloadNewChaptersInCategories().set(event.included - event.excluded)
                preferences.excludeCategoriesInDownloadNew().set(event.excluded)
            }
        }
    }
}

/** A folder picked with the system's folder picker, which the app keeps write access to. */
internal fun isTreeLocation(stored: String): Boolean {
    val uri = stored.toUri()

    return uri.scheme == "content" && DocumentsContract.isTreeUri(uri)
}

/**
 * J2K shows the folder's path rather than its URI: a storage tree reads as its path on the volume
 * (`TachiyomiJ2K/downloads`), a file URI as its path.
 */
internal fun readableLocation(stored: String): String {
    val uri = stored.toUri()

    return when {
        uri.scheme == "content" && DocumentsContract.isTreeUri(uri) -> {
            treeName(
                DocumentsContract.getTreeDocumentId(uri),
            )
        }

        uri.scheme == "file" -> {
            uri.path ?: stored
        }

        else -> {
            stored
        }
    }
}

private fun treeName(documentId: String): String =
    SafTreeLabel
        .parse(documentId)
        ?.displayName
        .orEmpty()
        .ifEmpty { documentId }

// Only a picked folder holds downloads. J2K's default path is not one, and they then stay in the app's own storage.
private fun downloadLocation(stored: String): String = if (isTreeLocation(stored)) readableLocation(stored) else ""
