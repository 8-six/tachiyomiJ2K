package eu.kanade.tachiyomi.feature.reader.novel.state

/** The two volume keys, which turn pages when Settings > Reader > Novel allows it. */
enum class NovelVolumeKey {
    UP,
    DOWN,
    ;

    /**
     * Whether this key moves forward, or null when the reader leaves it to the system: the keys are off or the menu is
     * open, as in J2K's viewers. Volume down moves forward unless the keys are inverted.
     */
    fun isForward(
        settings: NovelReaderSettings,
        isMenuVisible: Boolean,
    ): Boolean? =
        if (!settings.isVolumeKeys || isMenuVisible) {
            null
        } else {
            if (this == DOWN) !settings.isVolumeKeysInverted else settings.isVolumeKeysInverted
        }
}
