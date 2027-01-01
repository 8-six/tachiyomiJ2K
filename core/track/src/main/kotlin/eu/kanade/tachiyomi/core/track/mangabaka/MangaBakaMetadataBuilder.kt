package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.COVER_DEFAULT
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.LANGUAGE_ANY
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.LANGUAGE_ORIGINAL
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.TAG_GENRES
import eu.kanade.tachiyomi.core.track.metadata.CoverQuality
import eu.kanade.tachiyomi.core.track.metadata.MetadataText
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import java.io.IOException

/**
 * Turns a MangaBaka series into [TrackWorkMetadata], following the title, cover and tag settings in [options], as
 * J2K's `MangaBakaMetadataBuilder`. The extra covers and the genre labels are asked of [api]; both are public.
 */
internal class MangaBakaMetadataBuilder(
    private val api: MangaBakaApi,
    private val options: MangaBakaMetadataOptions,
) {
    suspend fun build(item: MangaBakaItem): TrackWorkMetadata {
        val warnings = mutableListOf<String>()
        val covers = chooseCovers(item = item, warnings = warnings)
        val title = item.chooseBestTitle(options.titleLanguages)
        val otherTitles =
            listOf(item.title, item.nativeTitle, item.romanizedTitle) + item.titles.orEmpty().map { it.title }

        return TrackWorkMetadata(
            remoteId = item.id,
            title = title,
            coverUrl = covers.firstOrNull()?.url,
            covers = covers,
            description = item.description?.run { trim().takeIf { it.isNotEmpty() } },
            authors =
                item.authors
                    .orEmpty()
                    .joinToString(NAME_SEPARATOR)
                    .ifBlank { null },
            artists =
                item.artists
                    .orEmpty()
                    .joinToString(NAME_SEPARATOR)
                    .ifBlank { null },
            tags = chooseTags(item).takeIf { it.isNotEmpty() },
            status = publishingStatus(item.status),
            alternativeTitles = MetadataText.alternativeTitles(title = title, values = otherTitles),
            seriesType = TrackWorkMetadata.SeriesType.from(item.type),
            warnings = warnings,
        )
    }

    // The cover to use first: the series cover, or the extra cover the options ask for when there is one. The series
    // cover stays next to it, or in front of it when it is known to be the sharper of the two.
    private suspend fun chooseCovers(
        item: MangaBakaItem,
        warnings: MutableList<String>,
    ): List<CoverCandidate> {
        val main = seriesCover(item)
        val extra = if (options.coverMode == COVER_DEFAULT) null else extraCover(item = item, warnings = warnings)
        val isMainSharper =
            main != null && extra != null && extra.quality != CoverQuality.UNKNOWN && main.quality > extra.quality

        return listOfNotNull(extra, main).sortedByDescending { cover -> isMainSharper && cover == main }
    }

    private fun seriesCover(item: MangaBakaItem): CoverCandidate? {
        val raw = item.cover.raw

        return raw?.url?.let { CoverCandidate(url = it, width = raw.width, height = raw.height) }
            ?: item.cover.bestUrl()?.let { CoverCandidate(url = it) }
    }

    // Covers that can't be had are a warning: the series cover is still good.
    private suspend fun extraCover(
        item: MangaBakaItem,
        warnings: MutableList<String>,
    ): CoverCandidate? {
        val images =
            try {
                api.getSeriesImages(item.id)
            } catch (e: IOException) {
                // The message names the tracker and the status only.
                warnings += "covers: ${e.message ?: e.javaClass.simpleName}"

                emptyList()
            }

        // The wanted languages in order, then any language when none of them has a cover.
        val languages =
            options.coverLanguages
                .asSequence()
                .mapNotNull { if (it == LANGUAGE_ORIGINAL) item.originalLanguage else it }
                .plus(LANGUAGE_ANY)
                .distinct()
        val chosen =
            languages.firstNotNullOfOrNull { language ->
                MangaBakaCovers.choose(
                    images = images,
                    language = language,
                    options = options,
                    originalLanguage = item.originalLanguage,
                )
            }

        return chosen?.toCandidate()
    }

    // Genres plus every tag of the selected groups. MangaBaka splits its tags into groups (themes, narrative tropes,
    // audience demographics, ...) and genres are a separate list, so each can be picked on its own.
    private suspend fun chooseTags(item: MangaBakaItem): List<String> {
        val categories = options.tagCategories

        fun allows(category: String): Boolean = categories.isEmpty() || category in categories

        val result = LinkedHashSet<String>()
        val genres = item.genres.orEmpty()

        // Only asked for when there is a genre to name.
        if (allows(TAG_GENRES) && genres.isNotEmpty()) {
            val labels = api.getGenreLabels()

            genres.forEach { slug -> result += labels[slug] ?: prettify(slug) }
        }

        val detailed = item.tagsV2

        if (detailed != null) {
            detailed
                .asSequence()
                .filterNot { options.isHidingSpoilerTags && it.isSpoiler }
                .filterNot { options.isHidingExplicitTags && it.isExplicit }
                .filter { allows(it.category) }
                .forEach { result += it.name }
        } else if (categories.isEmpty()) {
            // Only the flat list is there, which doesn't say which group a tag is in.
            result += item.tags.orEmpty()
        }

        return result.toList()
    }

    private fun prettify(slug: String): String =
        slug.split('_').joinToString(" ") { word -> word.replaceFirstChar(Char::uppercaseChar) }

    private fun publishingStatus(status: String): Int? =
        when (status) {
            "releasing" -> WorkPublishingStatus.ONGOING
            "completed" -> WorkPublishingStatus.COMPLETED
            "hiatus" -> WorkPublishingStatus.ON_HIATUS
            "cancelled" -> WorkPublishingStatus.CANCELLED
            else -> null
        }

    private companion object {
        const val NAME_SEPARATOR = ", "
    }
}
