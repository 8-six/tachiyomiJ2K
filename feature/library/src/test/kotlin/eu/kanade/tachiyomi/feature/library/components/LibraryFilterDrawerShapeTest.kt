package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryFilterDrawerShapeTest {
    @Test
    fun `the drawer keeps only its top corners from the theme`() {
        assertEquals(
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            drawerShape(shapes(extraLarge = 28.dp)),
        )
        assertEquals(
            RoundedCornerShape(topStart = 42.dp, topEnd = 42.dp),
            drawerShape(shapes(extraLarge = 42.dp)),
        )
        assertEquals(RoundedCornerShape(0.dp), drawerShape(shapes(extraLarge = 0.dp)))
    }

    private fun shapes(extraLarge: Dp): Shapes =
        Shapes(
            extraSmall = RoundedCornerShape(4.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(extraLarge),
        )
}
