package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Shapes
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion

/** The sheet keeps its top corners from the theme and sits square against the bottom edge. */
internal fun sheetShape(shapes: Shapes): CornerBasedShape =
    shapes.extraLarge.copy(
        bottomEnd = CornerSize(0.dp),
        bottomStart = CornerSize(0.dp),
    )

/** A bottom sheet that comes and goes as J2K's do. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
    content: @Composable ColumnScope.() -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val motion = MaterialTheme.motionScheme
    val sheetMotion = remember(motion, isReduced) { if (isReduced) motion else SheetMotionScheme(motion) }
    val travel = remember(sheetState) { SheetTravel(sheetState) }

    MaterialTheme(motionScheme = sheetMotion) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = if (isReduced) modifier else modifier.travels(travel),
            shape = sheetShape(MaterialTheme.shapes),
            sheetState = sheetState,
        ) {
            MaterialTheme(motionScheme = motion) {
                TopCardDepth { Column(modifier = Modifier.endsAboveNavigationBar(), content = content) }
            }
        }
    }
}
