package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectedActionsShapeTest {
    @Test
    fun `the ends of the group follow the floating panel's outer corners`() {
        assertEquals(
            RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 20.dp),
            connectedActionShape(index = 0, count = 3, corners = ThemeCorners.ROUNDED),
        )
        assertEquals(
            RoundedCornerShape(6.dp),
            connectedActionShape(index = 1, count = 3, corners = ThemeCorners.ROUNDED),
        )
        assertEquals(
            RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp),
            connectedActionShape(index = 2, count = 3, corners = ThemeCorners.ROUNDED),
        )
    }

    @Test
    fun `the cells follow the corner style and square corners collapse to zero`() {
        assertEquals(
            RoundedCornerShape(topStart = 34.dp, topEnd = 9.dp, bottomEnd = 9.dp, bottomStart = 34.dp),
            connectedActionShape(index = 0, count = 2, corners = ThemeCorners.MORE_ROUNDED),
        )
        assertEquals(
            RoundedCornerShape(0.dp),
            connectedActionShape(index = 0, count = 1, corners = ThemeCorners.SQUARE),
        )
    }
}
