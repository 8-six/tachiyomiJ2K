package eu.kanade.tachiyomi.feature.downloads.screens

import android.annotation.SuppressLint
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion

/** The title of a block that ends has no rows to follow: it fades while the blocks under it move up. */
@SuppressLint("ModifierFactoryExtensionFunction") // The animation belongs to the scope of the item.
@Composable
@ReadOnlyComposable
internal fun LazyItemScope.blockMotion(): Modifier =
    if (LocalReduceMotion.current) {
        Modifier
    } else {
        Modifier.animateItem(fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec())
    }
