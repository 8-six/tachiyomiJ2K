package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import org.junit.Assert.assertEquals
import org.junit.Test

class EntryCoverViewerCornerTest {
    @Test
    fun `the header cover corner follows the theme corner style`() {
        assertEquals(12.dp, headerCornerRadius(ThemeCorners.ROUNDED))
        assertEquals(18.dp, headerCornerRadius(ThemeCorners.MORE_ROUNDED))
        assertEquals(0.dp, headerCornerRadius(ThemeCorners.SQUARE))
    }
}
