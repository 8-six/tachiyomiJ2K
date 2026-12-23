package eu.kanade.tachiyomi.ui.main

import kotlinx.coroutines.flow.Flow

fun interface NavigationBadges {
    fun changes(): Flow<MainBadges>
}
