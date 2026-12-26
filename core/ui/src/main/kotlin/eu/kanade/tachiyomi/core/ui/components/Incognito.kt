package eu.kanade.tachiyomi.core.ui.components

import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.R

private val LocalIncognito = compositionLocalOf { false }

/** Marks [content] as incognito: its [IncognitoMark]s show and the keyboard is asked not to learn from its fields. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun IncognitoScope(
    isIncognito: Boolean,
    content: @Composable () -> Unit,
) {
    val isNowIncognito by rememberUpdatedState(isIncognito)
    val interceptor =
        remember {
            PlatformTextInputInterceptor { request, nextHandler ->
                nextHandler.startInputMethod(request.withPrivacy { isNowIncognito })
            }
        }

    CompositionLocalProvider(LocalIncognito provides isIncognito) {
        InterceptPlatformTextInput(interceptor = interceptor, content = content)
    }
}

internal fun PlatformTextInputMethodRequest.withPrivacy(isPrivate: () -> Boolean): PlatformTextInputMethodRequest =
    PlatformTextInputMethodRequest { editor ->
        createInputConnection(editor).also {
            if (isPrivate()) editor.imeOptions = editor.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
    }

/** J2K's glasses on the search card while incognito mode is on. */
@Composable
fun IncognitoMark(modifier: Modifier = Modifier) {
    if (LocalIncognito.current) {
        Icon(
            painter = painterResource(R.drawable.ic_ui_incognito_24dp),
            contentDescription = stringResource(R.string.ui_incognito_on),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(horizontal = scaled(8.dp)).size(TachiTokens.Icon),
        )
    }
}
