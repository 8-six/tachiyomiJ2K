package eu.kanade.tachiyomi.feature.manga.state

/** The covers kept on the device, as the details screen asks for them. The app implements it. */
fun interface EntryPictures {
    /**
     * Gets the source's picture of [cover] again over the one kept on the device, as J2K does when the user refreshes a
     * work. False when it could not be had, and the kept one stays.
     */
    suspend fun reload(cover: EntryCover): Boolean
}
