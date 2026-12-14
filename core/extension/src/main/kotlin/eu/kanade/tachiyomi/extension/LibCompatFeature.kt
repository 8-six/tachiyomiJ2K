package eu.kanade.tachiyomi.extension

private const val LIB_1_3 = 1.3
private const val LIB_1_4 = 1.4
private const val LIB_1_6 = 1.6
private const val LIB_1_7 = 1.7

/**
 * Host APIs that an extension library version introduced, from the `@since` markers of the official extensions-lib
 * 1.7.0-pr1 stubs. [since] is the first library version that may call the API.
 */
enum class LibCompatFeature(
    val since: Double,
) {
    AppInfo(LIB_1_3),
    JavaScriptEngine(LIB_1_4),
    RequestHelpers(LIB_1_4),
    WebUrls(LIB_1_4),
    SuspendSourceApi(LIB_1_6),
    HttpException(LIB_1_6),
    Memo(LIB_1_6),
    ImageUrlRequests(LIB_1_6),
    SourceLanguage(LIB_1_7),
    ContentRating(LIB_1_7),
    ChapterMetadata(LIB_1_7),
    PageMusic(LIB_1_7),
    SourceMigrators(LIB_1_7),
    ImageDecoder(LIB_1_7),
}
