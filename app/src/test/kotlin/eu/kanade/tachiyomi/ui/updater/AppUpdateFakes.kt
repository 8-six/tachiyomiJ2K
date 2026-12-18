package eu.kanade.tachiyomi.ui.updater

import eu.kanade.tachiyomi.data.updater.AppUpdateCheck
import eu.kanade.tachiyomi.data.updater.AppUpdateSource
import eu.kanade.tachiyomi.updater.AppUpdateChannel
import eu.kanade.tachiyomi.updater.AppUpdateResult
import eu.kanade.tachiyomi.updater.GithubRelease

internal fun newUpdate(
    version: String = "v1.3.0",
    notes: String = "- Faster library",
): AppUpdateResult.NewUpdate =
    AppUpdateResult.NewUpdate(
        release = GithubRelease(version = version, info = notes, releaseLink = "https://example.test/$version"),
        apkUrl = "https://example.test/tachi-$version-arm64-v8a.apk",
        checksumsUrl = null,
    )

internal fun appUpdateCheck(
    source: AppUpdateSource = AppUpdateSource { AppUpdateResult.NoNewUpdate },
    lastCheck: FakeLongPreference = FakeLongPreference(),
    channel: AppUpdateChannel = AppUpdateChannel.STABLE,
    now: Long = 0L,
): AppUpdateCheck = AppUpdateCheck(source = source, lastCheck = lastCheck, channel = { channel }, clock = { now })

/** For screens that host the dialog but never find an update. */
internal fun idleAppUpdateViewModel(): AppUpdateViewModel =
    AppUpdateViewModel(check = appUpdateCheck(), actions = RecordingAppUpdateActions())
