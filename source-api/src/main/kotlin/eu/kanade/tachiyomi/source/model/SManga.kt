@file:Suppress(
    "BooleanPropertyNaming",
    "CognitiveComplexMethod",
    "ComplexInterface",
    "CyclomaticComplexMethod",
    "DEPRECATION",
    "LongMethod",
    "PropertyName",
    "SerialVersionUIDInSerializableClass",
    "ktlint:standard:property-naming",
) // Every metadata field, snake_case name, and copyFrom shape are fixed by the extension API.

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject
import java.io.Serializable

interface SManga : Serializable {
    var url: String

    var title: String

    var altTitles: List<String>

    var thumbnail_url: String?

    var banner: String?

    var artist: String?

    var author: String?

    var status: Int

    var language: String?

    var originalLanguage: String?

    var contentRating: ContentRating?

    var rating: Rating?

    var description: String?

    @Deprecated("Provide SManga.genres instead")
    var genre: String?

    var genres: List<String>

    var externalLinks: List<ExternalLink>

    var extraInfo: List<ExtraInfo>

    var trackers: Map<Tracker, String>

    var stats: Stats

    var readingMode: ReadingMode?

    var update_strategy: UpdateStrategy

    var memo: JsonObject

    var initialized: Boolean

    val originalTitle: String
        get() = title

    val originalAuthor: String?
        get() = author

    val originalArtist: String?
        get() = artist

    val originalDescription: String?
        get() = description

    val originalGenre: String?
        get() = genre

    val originalStatus: Int
        get() = status

    val hasSameAuthorAndArtist: Boolean
        get() =
            author == artist ||
                artist.isNullOrBlank() ||
                author?.contains(artist.orEmpty(), ignoreCase = true) == true

    fun copyFrom(other: SManga) {
        if (other.author != null) {
            author = other.originalAuthor
        }

        if (other.artist != null) {
            artist = other.originalArtist
        }

        if (other.description != null) {
            description = other.originalDescription
        }

        if (other.genre != null) {
            genre = other.originalGenre
        }

        if (other.thumbnail_url != null) {
            thumbnail_url = other.thumbnail_url
        }

        if (other.banner != null) {
            banner = other.banner
        }

        if (other.altTitles.isNotEmpty()) {
            altTitles = other.altTitles
        }

        if (other.genres.isNotEmpty()) {
            genres = other.genres
        }

        if (other.language != null) {
            language = other.language
        }

        if (other.originalLanguage != null) {
            originalLanguage = other.originalLanguage
        }

        if (other.contentRating != null) {
            contentRating = other.contentRating
        }

        if (other.rating != null) {
            rating = other.rating
        }

        if (other.externalLinks.isNotEmpty()) {
            externalLinks = other.externalLinks
        }

        if (other.extraInfo.isNotEmpty()) {
            extraInfo = other.extraInfo
        }

        if (other.trackers.isNotEmpty()) {
            trackers = other.trackers
        }

        if (other.readingMode != null) {
            readingMode = other.readingMode
        }

        if (other.stats != SManga.Stats()) {
            stats = other.stats
        }

        status = other.originalStatus
        update_strategy = other.update_strategy
        memo = other.memo

        if (!initialized) {
            initialized = other.initialized
        }
    }

    fun copy(): SManga =
        create().also { manga ->
            manga.url = url
            manga.title = title
            manga.altTitles = altTitles
            manga.artist = artist
            manga.author = author
            manga.description = description
            manga.genre = genre
            manga.genres = genres
            manga.status = status
            manga.thumbnail_url = thumbnail_url
            manga.banner = banner
            manga.language = language
            manga.originalLanguage = originalLanguage
            manga.contentRating = contentRating
            manga.rating = rating
            manga.externalLinks = externalLinks
            manga.extraInfo = extraInfo
            manga.trackers = trackers
            manga.stats = stats
            manga.readingMode = readingMode
            manga.update_strategy = update_strategy
            manga.initialized = initialized
            manga.memo = memo
        }

    class Rating(
        val score: Int,
        val votes: Int? = null,
    ) : Serializable

    class ExternalLink(
        val label: String,
        val url: String,
        val language: String? = null,
    ) : Serializable

    class ExtraInfo(
        val label: String,
        val value: String,
    ) : Serializable

    enum class Tracker {
        AniList,
        Bangumi,
        Comick,
        Hikka,
        Kitsu,
        MangaBaka,
        MangaUpdates,
        MyAnimeList,
        Shikimori,
        AnimePlanet,
        NovelUpdates,
    }

    data class Stats(
        val views: Long? = null,
        val likes: Long? = null,
        val followers: Long? = null,
    ) : Serializable

    enum class ContentRating {
        Everyone,
        Teen,
        Mature,
        Adults,
    }

    enum class ReadingMode {
        RightToLeft,
        LeftToRight,
        LongStrip,
    }

    companion object {
        const val UNKNOWN = 0
        const val ONGOING = 1
        const val COMPLETED = 2
        const val LICENSED = 3
        const val PUBLISHING_FINISHED = 4
        const val CANCELLED = 5
        const val ON_HIATUS = 6
        const val DROPPED = 7
        const val UPCOMING = 8

        fun create(): SManga = SMangaImpl()
    }
}
