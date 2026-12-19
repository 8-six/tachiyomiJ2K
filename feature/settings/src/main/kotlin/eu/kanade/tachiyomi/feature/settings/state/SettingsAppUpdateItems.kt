package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The Auto-updates rows of the General page, in J2K's order. */
object SettingsAppUpdateItems {
    val autoUpdateApp = item(key = PreferenceKeys.SHOULD_AUTO_UPDATE, titleRes = R.string.auto_update_app)

    val nightly =
        item(
            key = "check_for_nightly",
            titleRes = R.string.update_to_nightly,
            summaryRes = R.string.update_to_nightly_summary,
        )

    val beta =
        item(
            key = "check_for_betas",
            titleRes = R.string.check_for_beta_releases,
            summaryRes = R.string.try_new_features,
        )

    val all: List<SettingsItem> = listOf(autoUpdateApp, nightly, beta)

    private fun item(
        key: String,
        @StringRes titleRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.GENERAL,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = R.string.auto_updates,
    )
}
