package eu.kanade.tachiyomi.data.backup

import android.content.Context
import eu.kanade.tachiyomi.core.backup.BackupPreferenceStore
import eu.kanade.tachiyomi.core.backup.BackupSourcePreferenceProvider
import eu.kanade.tachiyomi.core.preferences.sourcePreferenceStore
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.preferenceKey

class AndroidBackupSourcePreferenceProvider(
    private val context: Context,
    private val sources: SourceRegistry,
) : BackupSourcePreferenceProvider {
    override fun stores(): Map<String, BackupPreferenceStore> {
        val stores = linkedMapOf<String, BackupPreferenceStore>()

        for (source in sources.sources) {
            if (source is ConfigurableSource) {
                val sourceKey = source.preferenceKey()

                if (sourceKey !in stores) {
                    stores[sourceKey] = storeFor(sourceKey)
                }
            }
        }

        return stores
    }

    /**
     * Source preference files use `source_<sourceId>` as their name. Other keys could point at app or
     * plugin preference files, so only valid source keys may be restored even when the source is absent.
     */
    override fun store(sourceKey: String): BackupPreferenceStore? =
        if (SOURCE_KEY.matches(sourceKey)) storeFor(sourceKey) else null

    private fun storeFor(sourceKey: String): BackupPreferenceStore =
        AndroidBackupPreferenceStore(context.sourcePreferenceStore(sourceKey))

    private companion object {
        val SOURCE_KEY = Regex("""source_\d+""")
    }
}
