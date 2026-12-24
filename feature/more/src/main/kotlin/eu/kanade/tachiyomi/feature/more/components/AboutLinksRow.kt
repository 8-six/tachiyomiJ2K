package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.more.MoreLinks
import eu.kanade.tachiyomi.feature.more.R

private data class AboutLink(
    @DrawableRes val iconRes: Int,
    @StringRes val labelRes: Int,
    val url: String,
)

private val ABOUT_LINKS =
    listOf(
        AboutLink(
            iconRes = R.drawable.ic_more_website_24dp,
            labelRes = R.string.about_website,
            url = MoreLinks.WEBSITE,
        ),
        AboutLink(
            iconRes = R.drawable.ic_more_discord_24dp,
            labelRes = R.string.about_discord,
            url = MoreLinks.DISCORD,
        ),
        AboutLink(
            iconRes = R.drawable.ic_more_x_24dp,
            labelRes = R.string.about_x,
            url = MoreLinks.X,
        ),
        AboutLink(
            iconRes = R.drawable.ic_more_facebook_24dp,
            labelRes = R.string.about_facebook,
            url = MoreLinks.FACEBOOK,
        ),
        AboutLink(
            iconRes = R.drawable.ic_more_reddit_24dp,
            labelRes = R.string.about_reddit,
            url = MoreLinks.REDDIT,
        ),
        AboutLink(
            iconRes = R.drawable.ic_more_github_24dp,
            labelRes = R.string.about_github,
            url = MoreLinks.REPOSITORY,
        ),
        AboutLink(
            iconRes = R.drawable.ic_more_mihon,
            labelRes = R.string.about_mihon,
            url = MoreLinks.MIHON,
        ),
    )

/** J2K's About links row: seven icon buttons that wrap onto a second line on a narrow screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AboutLinksRow(
    onLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(vertical = LocalTachiSpacing.current.small),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Center,
    ) {
        ABOUT_LINKS.forEach { link ->
            AboutLinkButton(
                iconRes = link.iconRes,
                label = stringResource(link.labelRes),
                onClick = { onLinkClick(link.url) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutLinkButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(text = label) } },
        state = rememberTooltipState(),
    ) {
        TachiIconButton(
            onClick = onClick,
            modifier = Modifier.size(TachiTokens.TouchTarget),
            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(iconRes),
                contentDescription = label,
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }
}
