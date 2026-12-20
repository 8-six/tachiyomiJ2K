package eu.kanade.tachiyomi.core.designsystem.theme

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ThemesResourceTest {
    @Test
    fun `English theme and appearance names match J2K`() {
        val resources = RuntimeEnvironment.getApplication().resources

        assertEquals("A Brighter You (Dynamic)", resources.getString(Themes.MONET.nameRes))
        assertEquals("A Calmer You (Dynamic)", resources.getString(Themes.MONET.darkNameRes))
        assertEquals("Strawberry Daiquiri", resources.getString(Themes.STRAWBERRIES.nameRes))
        assertEquals("Chocolate Strawberries", resources.getString(Themes.STRAWBERRIES.darkNameRes))
        assertEquals("Lime Time", resources.getString(Themes.LIME.nameRes))
        assertEquals("Flat Lime", resources.getString(Themes.LIME.darkNameRes))
    }

    @Test
    @Config(qualifiers = "pt-rBR", fontScale = 0.85f)
    fun `Brazilian Portuguese theme and appearance names match J2K`() {
        val resources = RuntimeEnvironment.getApplication().resources

        assertEquals("Uma Manhã Mais Clara (Dinâmico)", resources.getString(Themes.MONET.nameRes))
        assertEquals("Uma Noite Mais Calma (Dinâmico)", resources.getString(Themes.MONET.darkNameRes))
        assertEquals("Coquetel de Morango", resources.getString(Themes.STRAWBERRIES.nameRes))
        assertEquals("Morango Chocolate", resources.getString(Themes.STRAWBERRIES.darkNameRes))
        assertEquals("Tempo de Limão", resources.getString(Themes.LIME.nameRes))
        assertEquals("Neko", resources.getString(Themes.LIME.darkNameRes))
    }
}
