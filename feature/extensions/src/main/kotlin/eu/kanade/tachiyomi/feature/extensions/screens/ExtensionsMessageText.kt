package eu.kanade.tachiyomi.feature.extensions.screens

import android.content.res.Resources
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsMessage

internal fun ExtensionsMessage.text(resources: Resources): String =
    when (this) {
        is ExtensionsMessage.RepositoriesFailed -> {
            resources.getQuantityString(R.plurals.extensions_repositories_failed, count, count)
        }

        is ExtensionsMessage.InstallFailed -> {
            resources.getString(R.string.extensions_install_failed, name)
        }

        is ExtensionsMessage.TrustFailed -> {
            resources.getString(R.string.extensions_trust_failed, name)
        }

        is ExtensionsMessage.UninstallFailed -> {
            resources.getString(R.string.extensions_uninstall_failed, name)
        }

        is ExtensionsMessage.CookiesCleared -> {
            resources.getQuantityString(R.plurals.extensions_cookies_cleared, count, count)
        }

        ExtensionsMessage.CookiesClearFailed -> {
            resources.getString(R.string.extensions_cookies_clear_failed)
        }
    }
