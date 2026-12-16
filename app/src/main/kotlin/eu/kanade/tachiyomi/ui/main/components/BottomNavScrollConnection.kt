package eu.kanade.tachiyomi.ui.main.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource

class BottomNavScrollConnection(
    private val thresholdPx: Float,
    private val onHide: () -> Unit,
    private val onShow: () -> Unit,
) : NestedScrollConnection {
    private var scrolledDown = 0f

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        when {
            consumed.y < 0f -> {
                scrolledDown += -consumed.y

                if (scrolledDown >= thresholdPx) {
                    scrolledDown = 0f
                    onHide()
                }
            }

            consumed.y > 0f -> {
                scrolledDown = 0f
                onShow()
            }
        }

        return Offset.Zero
    }
}
