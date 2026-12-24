package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import java.io.IOException

/** Stand-ins for the classes an extension APK declares in its manifest. Public, with public constructors. */
@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION") // lang is how extensions declare their language.
object TestExtensionSources {
    private fun entry(
        url: String,
        title: String,
    ): SManga {
        val manga = SManga.create()

        manga.url = url
        manga.title = title

        return manga
    }

    class Catalogue : HttpSource() {
        override val name = "Catalogue"
        override val lang = "en"
        override val supportsLatest = false
        override val baseUrl = "https://example.org"

        override suspend fun getPopularManga(page: Int): MangasPage =
            MangasPage(listOf(entry(url = "/popular/$page", title = "Popular")), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)
    }

    class Spanish : HttpSource() {
        override val name = "Spanish"
        override val lang = "es"
        override val supportsLatest = false
        override val baseUrl = "https://example.es"

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)
    }

    class Factory : SourceFactory {
        override fun createSources(): List<Source> = listOf(Catalogue(), Spanish())
    }

    class NotASource

    class Broken : SourceFactory {
        override fun createSources(): List<Source> = error("factory failed")
    }

    // Kotlin does not declare checked exceptions, so an extension factory can throw one.
    class IoFactory : SourceFactory {
        override fun createSources(): List<Source> = throw IOException("io failed")
    }

    class Unfinished : SourceFactory {
        @Suppress("NotImplementedDeclaration") // What an extension with unfinished code throws.
        override fun createSources(): List<Source> = TODO("not written yet")
    }

    class BrokenId : HttpSource() {
        override val id: Long get() = error("id failed")
        override val name = "BrokenId"
        override val lang = "en"
        override val supportsLatest = false
        override val baseUrl = "https://example.org"

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)
    }

    class BrokenLanguage : HttpSource() {
        override val name = "BrokenLanguage"
        override val lang: String get() = error("language failed")
        override val supportsLatest = false
        override val baseUrl = "https://example.org"

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)
    }
}
