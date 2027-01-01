package eu.kanade.tachiyomi.core.track.metadata

/**
 * Series information a tracker can provide, used to fill in or sync a work's details. Any field the tracker doesn't
 * know, or the user chose not to sync, is null.
 */
@Suppress("DataClassContainsFunctions") // J2K's TrackMangaMetadata: the helpers that filter and merge it stay with it.
data class TrackWorkMetadata(
    val remoteId: Long? = null,
    val title: String? = null,
    val coverUrl: String? = null,
    val description: String? = null,
    val authors: String? = null,
    val artists: String? = null,
    val tags: List<String>? = null,
    /** One of the [WorkPublishingStatus] constants. */
    val status: Int? = null,
    /** Other names of the series, for the user to find it by. */
    val alternativeTitles: List<String>? = null,
    /** Whether it's a manga, manhwa, ... The reader picks its mode from it. */
    val seriesType: SeriesType? = null,
    /**
     * Covers to choose from. [coverUrl] is the one chosen from them, or the only one a tracker gave. See
     * [CoverChooser].
     */
    val covers: List<CoverCandidate> = emptyList(),
    /** Things that went wrong without making the rest unusable, like covers that couldn't be loaded. */
    val warnings: List<String> = emptyList(),
) {
    /** A cover that could be used, with its size in pixels where the tracker says what it is. */
    data class CoverCandidate(
        val url: String,
        val width: Int? = null,
        val height: Int? = null,
        /** Id of the tracker that offered it, which also decides between covers that are just as good. */
        val source: Int = 0,
        /** What kind of cover it is, like volume or season, with its number and language. */
        val type: String? = null,
        val index: String? = null,
        val language: String? = null,
        /** Where it is from, as the tracker describes it. */
        val note: String? = null,
    ) {
        val pixels: Long
            get() = if (width != null && height != null) width.toLong() * height else 0L

        /** [index] as a number, to tell the newer of two covers. */
        val number: Double?
            get() = index?.toDoubleOrNull()

        /** Whether it is the front of the work, as far as the tracker says; see [CoverFront]. */
        val isFront: Boolean
            get() = CoverFront.isShownBy(type = type, note = note)

        internal val quality: CoverQuality
            get() = CoverQuality.ofSize(width = width, height = height)
    }

    /** The covers that can be chosen from: the offered ones, or the one cover there is. */
    fun coverCandidates(): List<CoverCandidate> =
        covers.ifEmpty { listOfNotNull(coverUrl?.takeIf { it.isNotBlank() }?.let { CoverCandidate(url = it) }) }

    /** The same, with the id of the tracker they came from. */
    fun withCoverSource(source: Int): TrackWorkMetadata =
        copy(covers = coverCandidates().map { it.copy(source = source) })

    /** The fields that are allowed to be synced, see [Field]. */
    fun filter(fields: Set<Field>): TrackWorkMetadata =
        copy(
            title = title.takeIf { Field.TITLE in fields },
            coverUrl = coverUrl.takeIf { Field.COVER in fields },
            // The candidates too, or a tracker that may not give the cover could still win it.
            covers = covers.takeIf { Field.COVER in fields }.orEmpty(),
            description = description.takeIf { Field.DESCRIPTION in fields },
            authors = authors.takeIf { Field.AUTHORS in fields },
            artists = artists.takeIf { Field.ARTISTS in fields },
            tags = tags.takeIf { Field.TAGS in fields },
            status = status.takeIf { Field.STATUS in fields },
        )

    /** Whether [field] has something in it. */
    fun has(field: Field): Boolean =
        when (field) {
            Field.TITLE -> !title.isNullOrBlank()
            Field.AUTHORS -> !authors.isNullOrBlank()
            Field.ARTISTS -> !artists.isNullOrBlank()
            Field.DESCRIPTION -> !description.isNullOrBlank()
            Field.COVER -> !coverUrl.isNullOrBlank()
            Field.TAGS -> !tags.isNullOrEmpty()
            Field.STATUS -> status != null
        }

    /**
     * This metadata with everything it lacks filled in from [other]. Tags aren't mixed: services name things
     * differently, so the tags of the first one that has any are kept.
     */
    fun fillGapsFrom(other: TrackWorkMetadata): TrackWorkMetadata =
        copy(
            remoteId = remoteId ?: other.remoteId,
            title = title.takeUnless { it.isNullOrBlank() } ?: other.title,
            coverUrl = coverUrl.takeUnless { it.isNullOrBlank() } ?: other.coverUrl,
            description = description.takeUnless { it.isNullOrBlank() } ?: other.description,
            authors = authors.takeUnless { it.isNullOrBlank() } ?: other.authors,
            artists = artists.takeUnless { it.isNullOrBlank() } ?: other.artists,
            tags = tags.takeUnless { it.isNullOrEmpty() } ?: other.tags,
            status = status ?: other.status,
            covers = (coverCandidates() + other.coverCandidates()).distinctBy { it.url },
            alternativeTitles =
                (alternativeTitles.orEmpty() + other.alternativeTitles.orEmpty())
                    .distinctBy { it.lowercase() }
                    .ifEmpty { null },
            seriesType = seriesType ?: other.seriesType,
            warnings = warnings + other.warnings,
        )

    /** A detail of a work that can be synced from a tracker. [key] is how the settings store it. */
    enum class Field(
        val key: String,
    ) {
        TITLE("title"),
        AUTHORS("authors"),
        ARTISTS("artists"),
        DESCRIPTION("description"),
        COVER("cover"),
        TAGS("tags"),
        STATUS("status"),
        ;

        companion object {
            /** An empty selection means every field, same as the other multi select settings. */
            fun fromKeys(keys: Set<String>): Set<Field> =
                if (keys.isEmpty()) entries.toSet() else entries.filter { it.key in keys }.toSet()
        }
    }

    /** The kinds of series the reader knows about. [tag] is the tag that makes the app treat a series as this kind. */
    enum class SeriesType(
        val tag: String,
    ) {
        MANGA("Manga"),
        MANHWA("Manhwa"),
        MANHUA("Manhua"),
        COMIC("Comic"),
        WEBTOON("Webtoon"),
        ;

        companion object {
            /** Maps what trackers call it: a type like "manhwa", or a country code like "KR". Null if not said. */
            fun from(value: String?): SeriesType? =
                when (value?.run { trim().lowercase() }) {
                    "manga", "jp", "ja", "japan", "doujinshi", "doujin" -> MANGA
                    "one_shot", "one-shot", "oneshot" -> MANGA
                    "manhwa", "kr", "ko", "korea", "south korea" -> MANHWA
                    "manhua", "cn", "zh", "tw", "hk" -> MANHUA
                    "china", "taiwan", "hong kong" -> MANHUA
                    "oel", "comic", "comics", "western" -> COMIC
                    "webtoon" -> WEBTOON
                    else -> null
                }
        }
    }
}
