package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.R as CoreUiR

const val SUGGESTIONS_SKELETON_TAG = "suggestions_skeleton"

// More than the widest screen shows; the lazy row composes only those in sight.
private const val CARDS = 20
private const val SECOND_LINE_WIDTH = 0.6f
private val LineHeight = 10.dp
private val LineGap = 6.dp

/** Where the suggested works will be: cards shaped like theirs, pulsing until they arrive. */
@Composable
internal fun SuggestionCardsSkeleton(modifier: Modifier = Modifier) {
    val label = stringResource(CoreUiR.string.ui_loading)
    val pulse = skeletonPulse()

    LazyRow(
        modifier =
            modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = pulse.value }
                .clearAndSetSemantics {
                    contentDescription = label
                    testTag = SUGGESTIONS_SKELETON_TAG
                },
        contentPadding = PaddingValues(horizontal = scaled(SuggestionRowEdge)),
        horizontalArrangement = Arrangement.spacedBy(scaled(SuggestionCardGap)),
        userScrollEnabled = false,
    ) {
        items(count = CARDS) {
            Column(
                modifier = Modifier.width(SuggestionCardWidth),
                verticalArrangement = Arrangement.spacedBy(scaled(LineGap)),
            ) {
                SkeletonBar(
                    modifier = Modifier.fillMaxWidth().aspectRatio(SUGGESTION_COVER_RATIO),
                    shape = MaterialTheme.shapes.medium,
                )
                SkeletonBar(modifier = Modifier.fillMaxWidth().height(LineHeight))
                SkeletonBar(modifier = Modifier.fillMaxWidth(SECOND_LINE_WIDTH).height(LineHeight))
            }
        }
    }
}
