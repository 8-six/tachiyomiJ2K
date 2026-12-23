package eu.kanade.tachiyomi.feature.settings.screens

import android.content.res.Resources
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.state.LOCK_AFTER_MINUTES
import eu.kanade.tachiyomi.feature.settings.state.SETTINGS_DOH_DISABLED
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsAppUpdateState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.value

// The list rows of Settings > Backup, Security, Advanced and About, for the pages and for the settings search.

private val APP_UPDATE_LABELS =
    listOf(R.string.over_any_network, R.string.over_wifi_only, R.string.dont_auto_update)

// J2K's persisted integers, in its order: off, then core:network's PREF_DOH_* 1..8.
internal val DOH_PROVIDERS =
    listOf(
        SETTINGS_DOH_DISABLED to R.string.disabled,
        1 to R.string.cloudflare,
        2 to R.string.google,
        3 to R.string.ad_guard,
        4 to R.string.quad9,
        5 to R.string.aliDNS,
        6 to R.string.dnsPod,
        7 to R.string.dns_360,
        8 to R.string.quad_101,
    )

// J2K's folder of the automatic backups inside the picked one.
private const val AUTOMATIC_FOLDER = "automatic"

/** Where automatic backups go. */
internal val SettingsBackupState.folder: String
    get() = "$location/$AUTOMATIC_FOLDER"

internal fun SettingsBackupState.choice(
    row: SettingsBackupChoice,
    resources: Resources,
): SettingsChoice =
    SettingsChoice(
        options =
            when (row) {
                SettingsBackupChoice.INTERVAL -> {
                    listOf(
                        R.string.manual,
                        R.string.every_6_hours,
                        R.string.every_12_hours,
                        R.string.daily,
                        R.string.every_2_days,
                        R.string.weekly,
                    ).map(resources::getString)
                }

                SettingsBackupChoice.SLOTS -> {
                    row.values.map(Int::toString)
                }
            },
        // A value J2K never offers falls back to the first entry, as its list summary does.
        selectedIndex = row.values.indexOf(value(row)).coerceAtLeast(0),
        defaultIndex = row.values.indexOf(row.default),
    )

internal fun SettingsUiState.lockAfterChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options =
            LOCK_AFTER_MINUTES.map { minutes ->
                when (minutes) {
                    0 -> resources.getString(R.string.always)
                    -1 -> resources.getString(R.string.never)
                    else -> resources.getQuantityString(R.plurals.after_minutes, minutes, minutes)
                }
            },
        selectedIndex = LOCK_AFTER_MINUTES.indexOf(security.lockAfterMinutes).coerceAtLeast(0),
        defaultIndex = 0,
    )

internal fun SettingsUiState.secureScreenChoice(resources: Resources): SettingsChoice =
    entryChoice(
        selected = security.secureScreen,
        default = PreferenceValues.SecureScreenMode.INCOGNITO,
    ) { mode ->
        resources.getString(
            when (mode) {
                PreferenceValues.SecureScreenMode.ALWAYS -> R.string.always
                PreferenceValues.SecureScreenMode.INCOGNITO -> R.string.secure_screen_incognito
                PreferenceValues.SecureScreenMode.NEVER -> R.string.never
            },
        )
    }

internal fun SettingsUiState.appUpdateChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = APP_UPDATE_LABELS.map(resources::getString),
        selectedIndex = appUpdate.autoUpdate.coerceIn(APP_UPDATE_LABELS.indices),
        defaultIndex = SettingsAppUpdateState().autoUpdate,
    )

internal fun SettingsAdvancedUiState.dohChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = DOH_PROVIDERS.map { (_, label) -> resources.getString(label) },
        // A value J2K never wrote shows as off, which is what the client does with it.
        selectedIndex = DOH_PROVIDERS.indexOfFirst { (value, _) -> value == dohProvider }.coerceAtLeast(0),
        defaultIndex = 0,
    )
