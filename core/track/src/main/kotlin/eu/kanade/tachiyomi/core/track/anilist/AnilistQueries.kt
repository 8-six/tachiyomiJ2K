package eu.kanade.tachiyomi.core.track.anilist

/** J2K's GraphQL documents for AniList, kept as J2K sends them. */
object AnilistQueries {
    const val REPEAT_QUERY = $$"query ($id: Int) { MediaList(id: $id) { repeat } }"

    const val REPEAT_MUTATION =
        $$"mutation ($id: Int, $repeat: Int) { SaveMediaListEntry(id: $id, repeat: $repeat) { id } }"

    fun addToLibraryQuery() =
        $$"""
            |mutation AddManga($mangaId: Int, $progress: Int, $status: MediaListStatus, $private: Boolean, $startedAt: FuzzyDateInput, $completedAt: FuzzyDateInput) {
            |SaveMediaListEntry (mediaId: $mangaId, progress: $progress, status: $status, private: $private, startedAt: $startedAt, completedAt: $completedAt) {
            |   id
            |   status
            |}
            |}
            |
        """.trimMargin()

    fun deleteFromLibraryQuery() =
        $$"""
            |mutation DeleteManga($listId: Int) {
            |DeleteMediaListEntry (id: $listId) {
            |deleted
            |
            |}
            |}
        """.trimMargin()

    fun updateInLibraryQuery() =
        $$"""
            |mutation UpdateManga($listId: Int, $progress: Int, $status: MediaListStatus, $score: Int, $private: Boolean, $startedAt: FuzzyDateInput, $completedAt: FuzzyDateInput) {
            |SaveMediaListEntry (id: $listId, progress: $progress, status: $status, scoreRaw: $score, private: $private, startedAt: $startedAt, completedAt: $completedAt) {
            |id
            |status
            |progress
            |startedAt {
            |year
            |month
            |day
            |}
            |completedAt {
            |year
            |month
            |day
            |}
            |}
            |}
            |
        """.trimMargin()

    /** Novels are AniList manga with the NOVEL format: [novel] searches only those, otherwise all but those. */
    fun searchQuery(novel: Boolean = false) =
        $$"""
            |query Search($query: String) {
            |Page (perPage: 50) {
            |media(search: $query, type: MANGA, $${if (novel) "format_in" else "format_not_in"}: [NOVEL]) {
            |id
            |title {
            |userPreferred
            |}
            |coverImage {
            |large
            |}
            |format
            |status
            |chapters
            |description
            |startDate {
            |year
            |month
            |day
            |}
            |}
            |}
            |}
            |
        """.trimMargin()

    fun findLibraryMangaQuery() =
        $$"""
            |query ($id: Int!, $manga_id: Int!) {
            |Page {
            |mediaList(userId: $id, type: MANGA, mediaId: $manga_id) {
            |id
            |status
            |scoreRaw: score(format: POINT_100)
            |progress
            |private
            |startedAt {
            |year
            |month
            |day
            |}
            |completedAt {
            |year
            |month
            |day
            |}
            |media {
            |id
            |title {
            |userPreferred
            |}
            |coverImage {
            |large
            |}
            |format
            |status
            |chapters
            |description
            |startDate {
            |year
            |month
            |day
            |}
            |}
            |}
            |}
            |}
            |
        """.trimMargin()

    fun currentUserQuery() =
        $$"""
            |query User {
            |Viewer {
            |id
            |mediaListOptions {
            |scoreFormat
            |}
            |}
            |}
            |
        """.trimMargin()

    /** Everything [AniListMetadata] reads of a manga. Public: it needs no login. */
    fun metadataQuery() =
        $$"""
            |query Details($id: Int) {
            |Media(id: $id, type: MANGA) {
            |id
            |title {
            |romaji
            |english
            |native
            |}
            |synonyms
            |description(asHtml: false)
            |status
            |countryOfOrigin
            |genres
            |tags {
            |name
            |rank
            |isMediaSpoiler
            |isGeneralSpoiler
            |}
            |coverImage {
            |extraLarge
            |large
            |}
            |staff(perPage: 25) {
            |edges {
            |role
            |node {
            |name {
            |full
            |}
            |}
            |}
            |}
            |}
            |}
            |
        """.trimMargin()

    /** The manga AniList's users recommend, best rated first. Public: it needs no login. */
    fun recommendationsQuery() =
        $$"""
            |query ($id: Int) {
            |Media(id: $id, type: MANGA) {
            |recommendations(sort: RATING_DESC, perPage: 30) {
            |nodes { mediaRecommendation { id type title { userPreferred } coverImage { large } siteUrl } }
            |}
            |}
            |}
            |
        """.trimMargin()

    /** The manga AniList relates to a manga, as J2K's related row asks for them. Public: it needs no login. */
    fun relationsQuery() =
        $$"""
            |query ($id: Int) {
            |Media(id: $id, type: MANGA) {
            |relations { edges { relationType node { id type title { romaji english } coverImage { large } siteUrl } } }
            |}
            |}
            |
        """.trimMargin()
}
