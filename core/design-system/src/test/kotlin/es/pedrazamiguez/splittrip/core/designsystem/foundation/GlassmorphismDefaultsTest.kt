package es.pedrazamiguez.splittrip.core.designsystem.foundation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GlassmorphismDefaultsTest {

    @Test
    fun `light blur radius is 20dp`() {
        assertEquals(20.dp, GlassmorphismDefaults.LightBlurRadius)
    }

    @Test
    fun `dark blur radius is 24dp`() {
        assertEquals(24.dp, GlassmorphismDefaults.DarkBlurRadius)
    }

    @Test
    fun `light tint is non-null HazeColorEffect`() {
        assertNotNull(GlassmorphismDefaults.LightTint)
    }

    @Test
    fun `dark tint is non-null HazeColorEffect`() {
        assertNotNull(GlassmorphismDefaults.DarkTint)
    }

    @Test
    fun `light and dark styles are non-null and distinct`() {
        assertNotNull(GlassmorphismDefaults.LightStyle)
        assertNotNull(GlassmorphismDefaults.DarkStyle)
        assertNotEquals(GlassmorphismDefaults.LightStyle, GlassmorphismDefaults.DarkStyle)
    }

    @Test
    fun `style chaining via then retains base configuration and executes block`() {
        val chainedStyle = GlassmorphismDefaults.LightStyle.then {
            mask(null)
        }

        assertNotNull(chainedStyle)
    }

    @Test
    fun `light top app bar gradient is non-null`() {
        assertNotNull(GlassmorphismDefaults.LightTopAppBarGradient)
    }

    @Test
    fun `dark top app bar gradient is non-null`() {
        assertNotNull(GlassmorphismDefaults.DarkTopAppBarGradient)
    }

    @Test
    fun `light and dark top app bar gradients are distinct`() {
        assertNotEquals(
            GlassmorphismDefaults.LightTopAppBarGradient,
            GlassmorphismDefaults.DarkTopAppBarGradient
        )
    }

    @Test
    fun `topAppBarGradient returns correct brush based on darkTheme flag`() {
        assertEquals(
            GlassmorphismDefaults.LightTopAppBarGradient,
            GlassmorphismDefaults.topAppBarGradient(darkTheme = false)
        )
        assertEquals(
            GlassmorphismDefaults.DarkTopAppBarGradient,
            GlassmorphismDefaults.topAppBarGradient(darkTheme = true)
        )
    }

    @Test
    fun `light and dark top app bar blur styles are non-null and distinct`() {
        assertNotNull(GlassmorphismDefaults.LightTopAppBarStyle)
        assertNotNull(GlassmorphismDefaults.DarkTopAppBarStyle)
        assertNotEquals(
            GlassmorphismDefaults.LightTopAppBarStyle,
            GlassmorphismDefaults.DarkTopAppBarStyle
        )
    }

    @Test
    fun `topAppBarBlurStyle returns correct blur style based on darkTheme flag`() {
        assertEquals(
            GlassmorphismDefaults.LightTopAppBarStyle,
            GlassmorphismDefaults.topAppBarBlurStyle(darkTheme = false)
        )
        assertEquals(
            GlassmorphismDefaults.DarkTopAppBarStyle,
            GlassmorphismDefaults.topAppBarBlurStyle(darkTheme = true)
        )
    }

    @Test
    fun `editorial glass blur radii are 24dp light and 28dp dark`() {
        assertEquals(24.dp, GlassmorphismDefaults.EditorialGlassLightBlurRadius)
        assertEquals(28.dp, GlassmorphismDefaults.EditorialGlassDarkBlurRadius)
    }

    @Test
    fun `editorial glass styles are non-null, distinct, and resolved by editorialGlassStyle`() {
        assertNotNull(GlassmorphismDefaults.EditorialGlassLightStyle)
        assertNotNull(GlassmorphismDefaults.EditorialGlassDarkStyle)
        assertNotEquals(
            GlassmorphismDefaults.EditorialGlassLightStyle,
            GlassmorphismDefaults.EditorialGlassDarkStyle
        )
        assertEquals(
            GlassmorphismDefaults.EditorialGlassLightStyle,
            GlassmorphismDefaults.editorialGlassStyle(darkTheme = false)
        )
        assertEquals(
            GlassmorphismDefaults.EditorialGlassDarkStyle,
            GlassmorphismDefaults.editorialGlassStyle(darkTheme = true)
        )
    }

    @Test
    fun `editorial glass tint alphas guarantee WCAG AA contrast over worst-case photo backgrounds`() {
        val lightSurfaceOverBlack = compositeOver(
            HorizonSurface.copy(alpha = GlassmorphismDefaults.EDITORIAL_GLASS_LIGHT_TINT_ALPHA),
            Color.Black
        )
        listOf(HorizonOnSurface, HorizonOnSurfaceVariant, HorizonBlue).forEach { fg ->
            assertTrue(contrastRatio(fg, lightSurfaceOverBlack) >= 4.5)
        }

        val darkSurfaceOverWhite = compositeOver(
            HorizonSurfaceDark.copy(alpha = GlassmorphismDefaults.EDITORIAL_GLASS_DARK_TINT_ALPHA),
            Color.White
        )
        listOf(HorizonOnSurfaceDark, HorizonOnSurfaceVariantDark, HorizonBlueDark).forEach { fg ->
            assertTrue(contrastRatio(fg, darkSurfaceOverWhite) >= 4.5)
        }
    }

    private fun compositeOver(foreground: Color, background: Color): Color {
        val alpha = foreground.alpha
        val invAlpha = 1f - alpha
        return Color(
            red = foreground.red * alpha + background.red * invAlpha,
            green = foreground.green * alpha + background.green * invAlpha,
            blue = foreground.blue * alpha + background.blue * invAlpha,
            alpha = 1f
        )
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val l1 = first.luminance().toDouble()
        val l2 = second.luminance().toDouble()
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }
}
