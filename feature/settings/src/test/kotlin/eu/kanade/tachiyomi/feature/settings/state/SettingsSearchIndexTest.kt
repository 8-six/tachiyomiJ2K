package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class SettingsSearchIndexTest {
    private val resources = RuntimeEnvironment.getApplication().resources

    @Test
    fun `the index holds every section and every row with a title`() {
        val index = settingsSearchIndex(resources)
        val sections = SETTINGS_SECTION_GROUPS.flatten().map { it.section }

        assertEquals(sections.toSet(), index.filter { it.key == null }.map { it.section }.toSet())
        assertEquals(SettingsItems.all.map { it.key }, index.mapNotNull { it.key })
        assertTrue(index.all { it.title.isNotBlank() && it.breadcrumb.isNotBlank() })
    }

    @Test
    fun `row keys are unique and each one is a stored preference or an action`() {
        val shared = RuntimeEnvironment.getApplication().getSharedPreferences("index", Context.MODE_PRIVATE)
        val bindings = SettingsPreferenceBindings(Preferences(AndroidPreferenceStore(shared), PreferenceDefaults()))
        val keys = SettingsItems.all.map { it.key }

        assertEquals(keys.size, keys.toSet().size)
        // The Advanced page's own view model holds its network values, so the shared bindings leave them out.
        assertEquals(keys.toSet() - SettingsItems.actionKeys - SettingsAdvancedItems.storedKeys, bindings.keys)
    }

    @Test
    fun `search finds the webhook rows under library global updates`() {
        val index = settingsSearchIndex(resources)

        listOf(
            "send new chapters" to SettingsItems.webhook,
            "webhook url" to SettingsItems.webhookUrl,
        ).forEach { (query, item) ->
            val hit = index.search(query).first()

            assertEquals(item.key, hit.key)
            assertEquals(SettingsSection.LIBRARY, hit.section)
            assertEquals("Library > Global updates", hit.breadcrumb)
        }
    }

    @Test
    @Config(qualifiers = "pt-rBR", fontScale = 0.85f)
    fun `the portuguese index finds the webhook rows`() {
        val index = settingsSearchIndex(resources)

        listOf(
            "envia novos capitulos" to SettingsItems.webhook,
            "url do webhook" to SettingsItems.webhookUrl,
        ).forEach { (query, item) ->
            val hit = index.search(query).first()

            assertEquals(item.key, hit.key)
            assertEquals("Biblioteca > Atualizações globais", hit.breadcrumb)
        }
    }

    @Test
    fun `search finds the suggestion rows under suggestions`() {
        val index = settingsSearchIndex(resources)

        listOf(
            "show suggestions on the manga page" to SettingsBrowseItems.showMangaSuggestions,
            "find suggestions with" to SettingsBrowseItems.mangaSuggestionsSource,
            "pre-load tracker covers" to SettingsBrowseItems.precacheCoverChoices,
            "show related manga" to SettingsBrowseItems.showRelatedManga,
        ).forEach { (query, item) ->
            val hit = index.search(query).first()

            assertEquals(item.key, hit.key)
            assertEquals(SettingsSection.LIBRARY, hit.section)
            assertEquals("Library > Suggestions", hit.breadcrumb)
        }
    }

    @Test
    @Config(qualifiers = "pt-rBR", fontScale = 0.85f)
    fun `the portuguese index finds the suggestion rows`() {
        val index = settingsSearchIndex(resources)

        listOf(
            "mostrar sugestoes na pagina" to SettingsBrowseItems.showMangaSuggestions,
            "encontrar sugestoes com" to SettingsBrowseItems.mangaSuggestionsSource,
            "pre-carregar capas" to SettingsBrowseItems.precacheCoverChoices,
            "mostrar series relacionadas" to SettingsBrowseItems.showRelatedManga,
        ).forEach { (query, item) ->
            val hit = index.search(query).first()

            assertEquals(item.key, hit.key)
            assertEquals("Biblioteca > Sugestões", hit.breadcrumb)
        }
    }

    @Test
    fun `search finds the source category rows under global search`() {
        val index = settingsSearchIndex(resources)

        listOf(
            "source categories" to SettingsBrowseItems.sourceCategories,
            "global search category" to SettingsBrowseItems.globalSearchSourceCategory,
        ).forEach { (query, item) ->
            val hit = index.search(query).first()

            assertEquals(item.key, hit.key)
            assertEquals("Sources and downloads > Sources > Global search", hit.breadcrumb)
        }
    }

    @Test
    fun `search finds the migration rows under migration`() {
        val index = settingsSearchIndex(resources)

        listOf(
            "source migration" to SettingsBrowseItems.sourceMigration,
            "skip pre-migration" to SettingsBrowseItems.skipPreMigration,
            "match pinned sources" to SettingsBrowseItems.matchPinnedSources,
            "match enabled sources" to SettingsBrowseItems.matchEnabledSources,
        ).forEach { (query, item) ->
            val hit = index.search(query).first()

            assertEquals(item.key, hit.key)
            assertEquals(SettingsSection.SOURCES, hit.section)
            assertEquals("Sources and downloads > Sources > Migration", hit.breadcrumb)
        }
    }

    @Test
    @Config(qualifiers = "pt-rBR", fontScale = 0.85f)
    fun `the portuguese index finds the migration rows`() {
        val index = settingsSearchIndex(resources)

        listOf(
            "migracao de fonte" to SettingsBrowseItems.sourceMigration,
            "pular pre-migracao" to SettingsBrowseItems.skipPreMigration,
            "fontes fixadas" to SettingsBrowseItems.matchPinnedSources,
            "fontes ativadas" to SettingsBrowseItems.matchEnabledSources,
        ).forEach { (query, item) ->
            val hit = index.search(query).first()

            assertEquals(item.key, hit.key)
            assertEquals("Fontes e downloads > Fontes > Migração", hit.breadcrumb)
        }
    }

    @Test
    fun `a row in a category shows section and category`() {
        val hit = settingsSearchIndex(resources).single { it.key == SettingsItems.seriesShortcuts.key }

        assertEquals(SettingsSection.APPEARANCE, hit.section)
        assertEquals(
            resources.getString(
                R.string.search_breadcrumb,
                resources.getString(R.string.settings_appearance),
                resources.getString(R.string.app_shortcuts),
            ),
            hit.breadcrumb,
        )
    }

    @Test
    fun `a novel row shows section, tab and category`() {
        val hit = settingsSearchIndex(resources).single { it.key == SettingsNovelItems.textSize.key }

        assertEquals(SettingsSection.READER, hit.section)
        assertEquals("Reading > Novel > Text", hit.breadcrumb)
    }

    @Test
    fun `a title both reader tabs have tells the tabs apart`() {
        val hits = settingsSearchIndex(resources).search("keep screen on")

        assertEquals(
            setOf("Reading > Manga > Display", "Reading > Novel > Reading mode and screen"),
            hits.map { it.breadcrumb }.toSet(),
        )
    }

    @Test
    @Config(qualifiers = "pt-rBR", fontScale = 0.85f)
    fun `the portuguese breadcrumb names the novel tab`() {
        val hit = settingsSearchIndex(resources).search("altura da linha").first()

        assertEquals(SettingsNovelItems.lineHeight.key, hit.key)
        assertEquals("Leitura > Novel > Texto", hit.breadcrumb)
    }

    @Test
    @Config(qualifiers = "pt-rBR", fontScale = 0.85f)
    fun `the portuguese index finds portuguese titles`() {
        val hits = settingsSearchIndex(resources).search(resources.getString(R.string.date_format))

        assertEquals(SettingsItems.dateFormat.key, hits.first().key)
    }

    @Test
    fun `search finds the advanced data rows`() {
        val index = settingsSearchIndex(resources)

        listOf(
            "clear history of non-library" to SettingsAdvancedItems.clearDatabase,
            "refresh library covers" to SettingsAdvancedItems.refreshCovers,
            "refresh library metadata" to SettingsAdvancedItems.refreshMetadata,
            "dump crash logs" to SettingsAdvancedItems.dumpCrashLogs,
            "debug info" to SettingsAdvancedItems.debugInfo,
        ).forEach { (query, item) ->
            val hit = index.search(query).first()

            assertEquals(item.key, hit.key)
            assertEquals(SettingsSection.ADVANCED, hit.section)
            assertEquals(resources.getString(R.string.settings_advanced), hit.breadcrumb)
        }
    }

    @Test
    fun `search finds the storage rows under backup and storage`() {
        val index = settingsSearchIndex(resources)

        listOf(
            "chapter cache" to SettingsBackupItems.clearChapterCache,
            "clean up downloaded chapters" to SettingsBackupItems.cleanDownloadedChapters,
            "storage usage" to SettingsBackupItems.storageUsage,
            "download cache" to SettingsBackupItems.refreshDownloads,
        ).forEach { (query, item) ->
            val hit = index.search(query).first()

            assertEquals(item.key, hit.key)
            assertEquals(SettingsSection.BACKUP, hit.section)
            assertEquals("Backup and storage > Storage", hit.breadcrumb)
        }
    }

    @Test
    @Config(qualifiers = "pt-rBR", fontScale = 0.85f)
    fun `the portuguese index finds the storage rows`() {
        val index = settingsSearchIndex(resources)

        assertEquals(SettingsBackupItems.clearChapterCache.key, index.search("limpar cache de capitulo").first().key)
        assertEquals(
            SettingsBackupItems.cleanDownloadedChapters.key,
            index.search("limpar capitulos baixados").first().key,
        )
    }

    @Test
    fun `searching for the dark theme finds the mode and pure black`() {
        val keys = settingsSearchIndex(resources).search("dark theme").mapNotNull { it.key }

        assertTrue(SettingsItems.nightMode.key in keys)
        assertTrue(SettingsItems.amoled.key in keys)
    }

    @Test
    @Config(qualifiers = "pt-rBR", fontScale = 0.85f)
    fun `the portuguese index finds the debug rows`() {
        val index = settingsSearchIndex(resources)

        assertEquals(SettingsAdvancedItems.debugInfo.key, index.search("informacoes de depuracao").first().key)
        assertEquals(SettingsAdvancedItems.dumpCrashLogs.key, index.search("registros de travamentos").first().key)
    }

    @Test
    fun `search finds the network and background activity rows under their category`() {
        val index = settingsSearchIndex(resources)
        val network = "Advanced > Network"
        val background = "Advanced > Background activity"

        listOf(
            Triple("dns over https", SettingsAdvancedItems.doh, network),
            Triple("user agent", SettingsAdvancedItems.userAgent, network),
            Triple("battery optimization", SettingsAdvancedItems.disableBatteryOptimization, background),
            Triple("kill my app", SettingsAdvancedItems.dontKillMyApp, background),
        ).forEach { (query, item, breadcrumb) ->
            val hit = index.search(query).first()

            assertEquals(query, item.key, hit.key)
            assertEquals(SettingsSection.ADVANCED, hit.section)
            assertEquals(breadcrumb, hit.breadcrumb)
        }
    }

    @Test
    fun `a network category search lists every network row`() {
        val keys = settingsSearchIndex(resources).search("advanced network").mapNotNull { it.key }

        assertEquals(
            listOf(
                SettingsAdvancedItems.clearCookies.key,
                SettingsAdvancedItems.doh.key,
                SettingsAdvancedItems.userAgent.key,
            ),
            keys,
        )
    }

    @Test
    @Config(qualifiers = "pt-rBR", fontScale = 0.85f)
    fun `the portuguese index finds the network and background activity rows`() {
        val index = settingsSearchIndex(resources)

        listOf(
            Triple("dns sobre https", SettingsAdvancedItems.doh, "Avançado > Rede"),
            Triple("user agent padrao", SettingsAdvancedItems.userAgent, "Avançado > Rede"),
            Triple(
                "otimizacao da bateria",
                SettingsAdvancedItems.disableBatteryOptimization,
                "Avançado > Atividades em segundo plano",
            ),
            Triple(
                "encerram os servicos",
                SettingsAdvancedItems.dontKillMyApp,
                "Avançado > Atividades em segundo plano",
            ),
        ).forEach { (query, item, breadcrumb) ->
            val hit = index.search(query).first()

            assertEquals(query, item.key, hit.key)
            assertEquals(breadcrumb, hit.breadcrumb)
        }
    }
}
