package eu.kanade.tachiyomi.locale

import eu.kanade.tachiyomi.core.preferences.AppLanguage

internal data class LanguageSync(
    val preference: AppLanguage,
    val platform: PlatformLanguage,
    val lastSynced: AppLanguage,
)

internal fun resolveLanguageSync(
    preference: AppLanguage,
    platform: PlatformLanguage,
    lastSynced: AppLanguage?,
): LanguageSync =
    when {
        lastSynced == null -> {
            resolveFirstSync(preference = preference, platform = platform)
        }

        preference != lastSynced -> {
            LanguageSync(
                preference = preference,
                platform = platformFor(language = preference),
                lastSynced = preference,
            )
        }

        else -> {
            reconcilePlatform(
                preference = preference,
                platform = platform,
                lastSynced = lastSynced,
            )
        }
    }

internal fun synchronizeLanguageState(
    storedPreference: String,
    storedLastSynced: String?,
    platform: PlatformLanguage,
    writer: LanguageWriteTarget,
): Boolean {
    val resolved =
        resolveLanguageSync(
            preference = AppLanguage.fromStored(storedPreference),
            platform = platform,
            lastSynced = storedLastSynced?.let(::parseLanguageTag),
        )
    var isWritten = false

    if (storedPreference != resolved.preference.tag) {
        writer.writePreference(resolved.preference.tag)
        isWritten = true
    }

    if (platform != resolved.platform) {
        writer.writePlatform(resolved.platform)
        isWritten = true
    }

    if (storedLastSynced != resolved.lastSynced.tag) {
        writer.writeLastSynced(resolved.lastSynced.tag)
        isWritten = true
    }

    return isWritten
}

private fun resolveFirstSync(
    preference: AppLanguage,
    platform: PlatformLanguage,
): LanguageSync =
    when (platform) {
        PlatformLanguage.System -> {
            LanguageSync(
                preference = preference,
                platform = platformFor(language = preference),
                lastSynced = preference,
            )
        }

        is PlatformLanguage.Supported -> {
            LanguageSync(
                preference = platform.language,
                platform = platform,
                lastSynced = platform.language,
            )
        }

        PlatformLanguage.Unsupported -> {
            LanguageSync(
                preference = preference,
                platform = platform,
                lastSynced = preference,
            )
        }
    }

private fun reconcilePlatform(
    preference: AppLanguage,
    platform: PlatformLanguage,
    lastSynced: AppLanguage,
): LanguageSync =
    when (platform) {
        PlatformLanguage.Unsupported -> {
            LanguageSync(
                preference = preference,
                platform = platform,
                lastSynced = lastSynced,
            )
        }

        PlatformLanguage.System -> {
            if (lastSynced == AppLanguage.SYSTEM) {
                LanguageSync(
                    preference = preference,
                    platform = platform,
                    lastSynced = lastSynced,
                )
            } else {
                LanguageSync(
                    preference = AppLanguage.SYSTEM,
                    platform = platform,
                    lastSynced = AppLanguage.SYSTEM,
                )
            }
        }

        is PlatformLanguage.Supported -> {
            if (lastSynced == platform.language) {
                LanguageSync(
                    preference = preference,
                    platform = platform,
                    lastSynced = lastSynced,
                )
            } else {
                LanguageSync(
                    preference = platform.language,
                    platform = platform,
                    lastSynced = platform.language,
                )
            }
        }
    }

private fun platformFor(language: AppLanguage): PlatformLanguage =
    if (language == AppLanguage.SYSTEM) {
        PlatformLanguage.System
    } else {
        PlatformLanguage.Supported(language)
    }

private fun parseLanguageTag(tag: String): AppLanguage? =
    AppLanguage.entries.firstOrNull { language -> language.tag == tag }
