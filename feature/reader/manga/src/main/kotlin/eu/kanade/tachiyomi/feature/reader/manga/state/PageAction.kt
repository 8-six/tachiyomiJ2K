package eu.kanade.tachiyomi.feature.reader.manga.state

/** One row of J2K's page long-press sheet. */
enum class PageAction(
    val kind: PageActionKind,
    val target: PageTarget,
) {
    SHARE(kind = PageActionKind.SHARE, target = PageTarget.SINGLE),
    SAVE(kind = PageActionKind.SAVE, target = PageTarget.SINGLE),
    SET_COVER(kind = PageActionKind.SET_COVER, target = PageTarget.SINGLE),
    SHARE_SECOND(kind = PageActionKind.SHARE, target = PageTarget.SECOND),
    SAVE_SECOND(kind = PageActionKind.SAVE, target = PageTarget.SECOND),
    SET_SECOND_AS_COVER(kind = PageActionKind.SET_COVER, target = PageTarget.SECOND),
    SHARE_FIRST(kind = PageActionKind.SHARE, target = PageTarget.FIRST),
    SAVE_FIRST(kind = PageActionKind.SAVE, target = PageTarget.FIRST),
    SET_FIRST_AS_COVER(kind = PageActionKind.SET_COVER, target = PageTarget.FIRST),
    SHARE_COMBINED(kind = PageActionKind.SHARE, target = PageTarget.COMBINED),
    SAVE_COMBINED(kind = PageActionKind.SAVE, target = PageTarget.COMBINED),
}
