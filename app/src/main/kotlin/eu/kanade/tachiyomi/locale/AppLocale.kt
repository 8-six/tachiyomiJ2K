package eu.kanade.tachiyomi.locale

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.core.preferences.PreferenceStore
import java.util.Locale

internal const val LAST_SYNCED_LANGUAGE_KEY = "app_language_last_synced"

// AppCompat is not part of the stack, so app_language is applied with platform APIs.
object AppLocale {
    fun wrapBaseContext(newBase: Context): Context =
        localizedContext(
            base = newBase,
            stored = storedLanguage(newBase),
            sdkInt = Build.VERSION.SDK_INT,
        )

    fun storedLanguage(context: Context): String =
        AndroidPreferenceStore(context)
            .getString(key = PreferenceKeys.APP_LANGUAGE, defaultValue = "")
            .get()

    fun localizedContext(
        base: Context,
        stored: String?,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): Context {
        val locale =
            if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                null
            } else {
                AppLanguage.localeFor(stored)
            } ?: return base

        val configuration = Configuration(base.resources.configuration)

        configuration.setLocale(locale)

        return base.createConfigurationContext(configuration)
    }

    fun platformLocaleList(
        language: AppLanguage,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): LocaleList {
        val tags = AppLanguage.localeTagsFor(language)

        if (sdkInt < Build.VERSION_CODES.TIRAMISU || tags.isEmpty()) {
            return LocaleList.getEmptyLocaleList()
        }

        return LocaleList.forLanguageTags(tags.joinToString(separator = ","))
    }

    fun syncPlatformLocale(
        context: Context,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): Boolean {
        if (sdkInt < Build.VERSION_CODES.TIRAMISU || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return false
        }

        return syncPlatformLocaleOnTiramisu(context = context, sdkInt = sdkInt)
    }

    fun apply(
        context: Context,
        language: AppLanguage,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): Boolean {
        if (requiresRecreate(sdkInt)) {
            return recreateIfNeeded(context = context, language = language)
        }

        return syncPlatformLocale(context = context, sdkInt = sdkInt)
    }

    fun requiresRecreate(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt < Build.VERSION_CODES.TIRAMISU

    fun recreateIfNeeded(
        context: Context,
        language: AppLanguage,
    ): Boolean {
        if (!needsRecreate(context = context, language = language)) {
            return false
        }

        context.findActivity()?.recreate()

        return true
    }

    fun needsRecreate(
        context: Context,
        language: AppLanguage,
    ): Boolean {
        val current = context.resources.configuration.locales[0]
        val desired = AppLanguage.localeFor(language.tag)

        if (desired != null) {
            return !matchesLocale(current = current, desired = desired)
        }

        val system = Resources.getSystem().configuration.locales[0]

        return current.language != system.language || current.country != system.country
    }

    private fun matchesLocale(
        current: Locale,
        desired: Locale,
    ): Boolean =
        current.language == desired.language &&
            (desired.country.isEmpty() || current.country == desired.country)

    private fun Context.findActivity(): Activity? {
        var current: Context? = this

        while (current is ContextWrapper) {
            if (current is Activity) {
                return current
            }

            current = current.baseContext
        }

        return null
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun syncPlatformLocaleOnTiramisu(
    context: Context,
    sdkInt: Int,
): Boolean {
    val manager = context.getSystemService(LocaleManager::class.java) ?: return false
    val store = AndroidPreferenceStore(context)
    val preference = store.getString(key = PreferenceKeys.APP_LANGUAGE, defaultValue = "")

    return synchronizeLanguageState(
        storedPreference = preference.get(),
        storedLastSynced = storedLastSynced(store = store),
        platform = platformLanguage(locales = manager.applicationLocales),
        writer =
            object : LanguageWriteTarget {
                override fun writePreference(value: String) {
                    preference.set(value)
                }

                override fun writePlatform(platform: PlatformLanguage) {
                    val targetLocales = localeListFor(platform = platform, sdkInt = sdkInt)

                    if (manager.applicationLocales != targetLocales) {
                        manager.applicationLocales = targetLocales
                    }
                }

                override fun writeLastSynced(value: String) {
                    store.getString(key = LAST_SYNCED_LANGUAGE_KEY, defaultValue = "").set(value)
                }
            },
    )
}

private fun storedLastSynced(store: PreferenceStore): String? =
    if (store.getAll().containsKey(LAST_SYNCED_LANGUAGE_KEY)) {
        store.getString(key = LAST_SYNCED_LANGUAGE_KEY, defaultValue = "").get()
    } else {
        null
    }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun platformLanguage(locales: LocaleList): PlatformLanguage {
    if (locales.isEmpty) {
        return PlatformLanguage.System
    }

    val tag = locales[0].toLanguageTag()
    val language =
        AppLanguage.entries.firstOrNull { candidate ->
            candidate != AppLanguage.SYSTEM && candidate.tag == tag
        }

    return if (language == null) {
        PlatformLanguage.Unsupported
    } else {
        PlatformLanguage.Supported(language)
    }
}

private fun localeListFor(
    platform: PlatformLanguage,
    sdkInt: Int,
): LocaleList =
    when (platform) {
        PlatformLanguage.System -> {
            LocaleList.getEmptyLocaleList()
        }

        is PlatformLanguage.Supported -> {
            AppLocale.platformLocaleList(language = platform.language, sdkInt = sdkInt)
        }

        PlatformLanguage.Unsupported -> {
            error("Unsupported platform locale must not be written")
        }
    }
