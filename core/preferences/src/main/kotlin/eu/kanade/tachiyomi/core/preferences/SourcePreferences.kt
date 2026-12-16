package eu.kanade.tachiyomi.core.preferences

import android.content.Context
import android.content.SharedPreferences

fun Context.sourcePreferences(preferenceKey: String): SharedPreferences =
    getSharedPreferences(preferenceKey, Context.MODE_PRIVATE)

fun Context.sourcePreferenceStore(preferenceKey: String): AndroidPreferenceStore =
    AndroidPreferenceStore(sourcePreferences(preferenceKey))
