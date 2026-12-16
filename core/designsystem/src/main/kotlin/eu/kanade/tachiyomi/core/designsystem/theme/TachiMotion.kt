package eu.kanade.tachiyomi.core.designsystem.theme

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

private const val DEFAULT_ANIMATOR_SCALE = 1f

val LocalReduceMotion = staticCompositionLocalOf { false }

object TachiMotion {
    fun systemAnimationsDisabled(resolver: ContentResolver): Boolean =
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, DEFAULT_ANIMATOR_SCALE) == 0f

    fun durationMillis(
        baseMillis: Int,
        reduceMotion: Boolean,
    ): Int = if (reduceMotion) 0 else baseMillis
}

@Composable
fun rememberReduceMotion(preference: Boolean): Boolean {
    val resolver = LocalContext.current.contentResolver
    var isSystemDisabled by remember(resolver) {
        mutableStateOf(TachiMotion.systemAnimationsDisabled(resolver))
    }

    DisposableEffect(resolver) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    isSystemDisabled = TachiMotion.systemAnimationsDisabled(resolver)
                }
            }

        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer,
        )
        onDispose {
            resolver.unregisterContentObserver(observer)
        }
    }

    return preference || isSystemDisabled
}
