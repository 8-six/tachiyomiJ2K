package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import org.junit.Assert.assertEquals
import org.junit.Test

class TachiCardGroupsShapeTest {
    @Test
    fun `outer group corners follow the theme corner style`() {
        assertEquals(
            RoundedCornerShape(24.dp),
            cardShape(isFirst = true, isLast = true, corners = ThemeCorners.ROUNDED),
        )
        assertEquals(
            RoundedCornerShape(36.dp),
            cardShape(isFirst = true, isLast = true, corners = ThemeCorners.MORE_ROUNDED),
        )
        assertEquals(
            RoundedCornerShape(0.dp),
            cardShape(isFirst = true, isLast = true, corners = ThemeCorners.SQUARE),
        )
    }

    @Test
    fun `rows between two cards keep the tighter inner corners`() {
        val first =
            cardShape(
                isFirst = true,
                isLast = false,
                corners = ThemeCorners.ROUNDED,
            )

        assertEquals(
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 4.dp, bottomStart = 4.dp),
            first,
        )
        assertEquals(
            RoundedCornerShape(4.dp),
            cardShape(isFirst = false, isLast = false, corners = ThemeCorners.ROUNDED),
        )
    }
}
