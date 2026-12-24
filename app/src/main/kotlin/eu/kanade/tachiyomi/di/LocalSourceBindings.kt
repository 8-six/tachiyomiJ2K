package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import eu.kanade.tachiyomi.feature.browse.R as BrowseR

/** The local source's texts in the app's language, so Browse and the work header agree on its name. */
@BindingContainer
@ContributesTo(AppScope::class)
object LocalSourceBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideLocalSourceStrings(application: Application): LocalSourceStrings =
        LocalSourceStrings(
            sourceName = application.getString(BrowseR.string.browse_local_source),
            unreadableBook = { name -> application.getString(BrowseR.string.browse_local_unreadable_book, name) },
        )
}
