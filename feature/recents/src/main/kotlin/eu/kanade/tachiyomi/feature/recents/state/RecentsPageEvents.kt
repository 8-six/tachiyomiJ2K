package eu.kanade.tachiyomi.feature.recents.state

internal fun RecentsPageEvent.toRecentsEvent(): RecentsEvent =
    when (this) {
        is RecentsPageEvent.QueryChanged -> RecentsEvent.QueryChanged(query)
        is RecentsPageEvent.KindFilterChanged -> RecentsEvent.KindFilterChanged(filter)
        RecentsPageEvent.Resumed -> RecentsEvent.Resumed
        RecentsPageEvent.LibraryUpdateRequested -> RecentsEvent.LibraryUpdateRequested
        RecentsPageEvent.LibraryUpdateCancelled -> RecentsEvent.LibraryUpdateCancelled
        RecentsPageEvent.LibraryUpdateNoticeShown -> RecentsEvent.LibraryUpdateNoticeShown
    }

internal fun RecentsPageEvent.toHistoryEvent(): HistoryEvent =
    when (this) {
        is RecentsPageEvent.QueryChanged -> HistoryEvent.QueryChanged(query)
        is RecentsPageEvent.KindFilterChanged -> HistoryEvent.KindFilterChanged(filter)
        RecentsPageEvent.Resumed -> HistoryEvent.Resumed
        RecentsPageEvent.LibraryUpdateRequested -> HistoryEvent.LibraryUpdateRequested
        RecentsPageEvent.LibraryUpdateCancelled -> HistoryEvent.LibraryUpdateCancelled
        RecentsPageEvent.LibraryUpdateNoticeShown -> HistoryEvent.LibraryUpdateNoticeShown
    }

internal fun RecentsPageEvent.toUpdatesEvent(): UpdatesEvent =
    when (this) {
        is RecentsPageEvent.QueryChanged -> UpdatesEvent.QueryChanged(query)
        is RecentsPageEvent.KindFilterChanged -> UpdatesEvent.KindFilterChanged(filter)
        RecentsPageEvent.Resumed -> UpdatesEvent.Resumed
        RecentsPageEvent.LibraryUpdateRequested -> UpdatesEvent.LibraryUpdateRequested
        RecentsPageEvent.LibraryUpdateCancelled -> UpdatesEvent.LibraryUpdateCancelled
        RecentsPageEvent.LibraryUpdateNoticeShown -> UpdatesEvent.LibraryUpdateNoticeShown
    }

internal fun RecentsPageEvent.toUpcomingEvent(): UpcomingEvent =
    when (this) {
        is RecentsPageEvent.QueryChanged -> UpcomingEvent.QueryChanged(query)
        is RecentsPageEvent.KindFilterChanged -> UpcomingEvent.KindFilterChanged(filter)
        RecentsPageEvent.Resumed -> UpcomingEvent.Resumed
        RecentsPageEvent.LibraryUpdateRequested -> UpcomingEvent.LibraryUpdateRequested
        RecentsPageEvent.LibraryUpdateCancelled -> UpcomingEvent.LibraryUpdateCancelled
        RecentsPageEvent.LibraryUpdateNoticeShown -> UpcomingEvent.LibraryUpdateNoticeShown
    }
