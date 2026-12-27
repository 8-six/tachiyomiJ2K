package eu.kanade.tachiyomi.ui.main.components

import androidx.annotation.DrawableRes

/** The two vectors of a tab and the animated vectors between them. */
internal data class BottomBarIconSet(
    @param:DrawableRes val outline: Int,
    @param:DrawableRes val filled: Int,
    @param:DrawableRes val toFilled: Int,
    @param:DrawableRes val toOutline: Int,
)
