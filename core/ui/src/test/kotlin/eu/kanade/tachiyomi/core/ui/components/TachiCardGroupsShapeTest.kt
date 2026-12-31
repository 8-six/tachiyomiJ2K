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
            RoundedCornerShape(20.dp),
            cardShape(isFirst = true, isLast = true, corners = ThemeCorners.ROUNDED),
        )
        assertEquals(
            RoundedCornerShape(30.dp),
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
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 3.dp, bottomStart = 3.dp),
            first,
        )
        assertEquals(
            RoundedCornerShape(3.dp),
            cardShape(isFirst = false, isLast = false, corners = ThemeCorners.ROUNDED),
        )
    }
}
