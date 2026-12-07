package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonBlue
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonBlueDark
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonOnSurface
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonOnSurfaceDark
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonOnSurfaceVariant
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonOnSurfaceVariantDark
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonSurface
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonSurfaceContainerDark
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonSurfaceDark
import kotlin.math.max
import kotlin.math.min
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EditorialBackdropDefaultsTest {

    @Test
    fun `MaxContentWidth matches responsive 420dp constraint`() {
        assertEquals(420.dp, EditorialBackdropDefaults.MaxContentWidth)
    }

    @Test
    fun `photoVeilAlpha returns 0 in light mode and DARK_PHOTO_VEIL_ALPHA in dark mode`() {
        assertEquals(0f, EditorialBackdropDefaults.photoVeilAlpha(darkTheme = false))
        assertEquals(
            EditorialBackdropDefaults.DARK_PHOTO_VEIL_ALPHA,
            EditorialBackdropDefaults.photoVeilAlpha(darkTheme = true)
        )
    }

    @Test
    fun `topScrimStops are strictly monotonic from 0f to fade-out with transparent tail across themes and tones`() {
        for (darkTheme in listOf(false, true)) {
            for (tone in EditorialBackdropScrimTone.entries) {
                val surface = if (darkTheme) HorizonSurfaceDark else HorizonSurface
                val stops = EditorialBackdropDefaults.topScrimStops(
                    darkTheme = darkTheme,
                    scrimTone = tone,
                    surfaceColor = surface
                )
                assertTrue(stops.isNotEmpty())
                assertEquals(0f, stops.first().fraction)
                assertEquals(0f, stops.last().color.alpha)
                for (index in 0 until stops.size - 1) {
                    assertTrue(stops[index].fraction in 0f..1f)
                    assertTrue(stops[index].fraction < stops[index + 1].fraction)
                }
                assertTrue(stops.last().fraction in 0f..1f)
            }
        }
    }

    @Test
    fun `light mode DUSK scrim has stronger alpha coverage than DAYLIGHT scrim`() {
        val duskStops = EditorialBackdropDefaults.topScrimStops(
            darkTheme = false,
            scrimTone = EditorialBackdropScrimTone.DUSK,
            surfaceColor = HorizonSurface
        )
        val daylightStops = EditorialBackdropDefaults.topScrimStops(
            darkTheme = false,
            scrimTone = EditorialBackdropScrimTone.DAYLIGHT,
            surfaceColor = HorizonSurface
        )

        assertTrue(duskStops[0].color.alpha > daylightStops[0].color.alpha)
        assertTrue(duskStops[1].color.alpha > daylightStops[1].color.alpha)
    }

    @Test
    fun `light mode DUSK top scrim guarantees WCAG AA contrast over blue-hour dusk sky`() {
        val duskStops = EditorialBackdropDefaults.topScrimStops(
            darkTheme = false,
            scrimTone = EditorialBackdropScrimTone.DUSK,
            surfaceColor = HorizonSurface
        )
        val duskSkyTop = Color(0xFF4A6A94)
        val duskSkyMid = Color(0xFF5B7BA8)

        val compositedTop = compositeOver(duskStops[0].color, duskSkyTop)
        val compositedMid = compositeOver(duskStops[1].color, duskSkyMid)

        listOf(Color.Black, HorizonOnSurface, HorizonOnSurfaceVariant, HorizonBlue).forEach { fg ->
            assertTrue(contrastRatio(fg, compositedTop) >= 4.5)
            assertTrue(contrastRatio(fg, compositedMid) >= 4.5)
        }
    }

    @Test
    fun `light mode DAYLIGHT top scrim guarantees WCAG AA contrast over daytime sky`() {
        val daylightStops = EditorialBackdropDefaults.topScrimStops(
            darkTheme = false,
            scrimTone = EditorialBackdropScrimTone.DAYLIGHT,
            surfaceColor = HorizonSurface
        )
        val daylightSky = Color(0xFF8FA8C8)

        val compositedTop = compositeOver(daylightStops[0].color, daylightSky)
        val compositedMid = compositeOver(daylightStops[1].color, daylightSky)

        listOf(Color.Black, HorizonOnSurface, HorizonOnSurfaceVariant, HorizonBlue).forEach { fg ->
            assertTrue(contrastRatio(fg, compositedTop) >= 4.5)
            assertTrue(contrastRatio(fg, compositedMid) >= 4.5)
        }
    }

    @Test
    fun `dark mode photo veil plus top scrim guarantees WCAG AA contrast over pure white sky`() {
        val darkStops = EditorialBackdropDefaults.topScrimStops(
            darkTheme = true,
            scrimTone = EditorialBackdropScrimTone.DAYLIGHT,
            surfaceColor = HorizonSurfaceDark
        )
        val afterVeil = compositeOver(
            HorizonSurfaceDark.copy(alpha = EditorialBackdropDefaults.DARK_PHOTO_VEIL_ALPHA),
            Color.White
        )
        val compositedTop = compositeOver(darkStops[0].color, afterVeil)
        val compositedMid = compositeOver(darkStops[1].color, afterVeil)

        listOf(
            Color.White,
            HorizonOnSurfaceDark,
            HorizonOnSurfaceVariantDark,
            HorizonBlueDark
        ).forEach { fg ->
            assertTrue(contrastRatio(fg, compositedTop) >= 4.5)
            assertTrue(contrastRatio(fg, compositedMid) >= 4.5)
        }
    }

    @Test
    fun `bottomScrimStops fade from transparent to surface in both themes`() {
        for (darkTheme in listOf(false, true)) {
            val surface = if (darkTheme) HorizonSurfaceDark else HorizonSurface
            val stops = EditorialBackdropDefaults.bottomScrimStops(
                darkTheme = darkTheme,
                surfaceColor = surface
            )
            assertEquals(0f, stops.first().color.alpha)
            assertEquals(1f, stops.last().fraction)
            assertTrue(stops.last().color.alpha >= 0.85f)
            for (index in 0 until stops.size - 1) {
                assertTrue(stops[index].fraction < stops[index + 1].fraction)
            }
        }
    }

    @Test
    fun `topScrimBrush, bottomScrimBrush, and sheetBorderBrush return non-null brushes in light and dark modes`() {
        for (darkTheme in listOf(false, true)) {
            val surface = if (darkTheme) HorizonSurfaceDark else HorizonSurface
            for (tone in EditorialBackdropScrimTone.entries) {
                assertNotNull(EditorialBackdropDefaults.topScrimBrush(darkTheme, tone, surface))
            }
            assertNotNull(EditorialBackdropDefaults.bottomScrimBrush(darkTheme, surface))
            assertNotNull(EditorialBackdropDefaults.sheetBorderBrush(darkTheme, Color.Gray))
        }
    }

    @Test
    fun `glassFallbackContainerColor uses surface in light mode and dark container in dark mode`() {
        val lightColor = EditorialBackdropDefaults.glassFallbackContainerColor(
            darkTheme = false,
            surfaceColor = HorizonSurface,
            darkContainerColor = HorizonSurfaceContainerDark
        )
        assertEquals(
            HorizonSurface.copy(alpha = EditorialBackdropDefaults.GLASS_FALLBACK_ALPHA_LIGHT),
            lightColor
        )

        val darkColor = EditorialBackdropDefaults.glassFallbackContainerColor(
            darkTheme = true,
            surfaceColor = HorizonSurface,
            darkContainerColor = HorizonSurfaceContainerDark
        )
        assertEquals(
            HorizonSurfaceContainerDark.copy(alpha = EditorialBackdropDefaults.GLASS_FALLBACK_ALPHA_DARK),
            darkColor
        )
    }

    @Test
    fun `BackButtonSize and BackButtonIconSize match editorial back control tokens`() {
        assertEquals(40.dp, EditorialBackdropDefaults.BackButtonSize)
        assertEquals(20.dp, EditorialBackdropDefaults.BackButtonIconSize)
    }

    @Test
    fun `backButtonBorderAlpha returns distinct light and dark alphas`() {
        assertEquals(
            EditorialBackdropDefaults.BACK_BUTTON_BORDER_ALPHA_LIGHT,
            EditorialBackdropDefaults.backButtonBorderAlpha(darkTheme = false)
        )
        assertEquals(
            EditorialBackdropDefaults.BACK_BUTTON_BORDER_ALPHA_DARK,
            EditorialBackdropDefaults.backButtonBorderAlpha(darkTheme = true)
        )
    }

    @Test
    fun `backButtonIconTint returns full onSurface when enabled and dimmed alpha when disabled`() {
        assertEquals(
            HorizonOnSurface,
            EditorialBackdropDefaults.backButtonIconTint(
                enabled = true,
                onSurfaceColor = HorizonOnSurface
            )
        )
        assertEquals(
            HorizonOnSurface.copy(alpha = EditorialBackdropDefaults.BACK_BUTTON_DISABLED_CONTENT_ALPHA),
            EditorialBackdropDefaults.backButtonIconTint(
                enabled = false,
                onSurfaceColor = HorizonOnSurface
            )
        )
        assertEquals(
            HorizonOnSurfaceDark,
            EditorialBackdropDefaults.backButtonIconTint(
                enabled = true,
                onSurfaceColor = HorizonOnSurfaceDark
            )
        )
        assertEquals(
            HorizonOnSurfaceDark.copy(alpha = EditorialBackdropDefaults.BACK_BUTTON_DISABLED_CONTENT_ALPHA),
            EditorialBackdropDefaults.backButtonIconTint(
                enabled = false,
                onSurfaceColor = HorizonOnSurfaceDark
            )
        )
    }

    @Test
    fun `backButtonIconTint on glass fallback container meets WCAG AA contrast in light and dark modes`() {
        val daylightSky = Color(0xFF8FA8C8)
        val lightFallback = EditorialBackdropDefaults.glassFallbackContainerColor(
            darkTheme = false,
            surfaceColor = HorizonSurface,
            darkContainerColor = HorizonSurfaceContainerDark
        )
        val lightOverSky = compositeOver(lightFallback, daylightSky)
        val lightOverWhite = compositeOver(lightFallback, Color.White)

        val darkFallback = EditorialBackdropDefaults.glassFallbackContainerColor(
            darkTheme = true,
            surfaceColor = HorizonSurface,
            darkContainerColor = HorizonSurfaceContainerDark
        )
        val darkOverWhite = compositeOver(darkFallback, Color.White)

        val lightTint = EditorialBackdropDefaults.backButtonIconTint(
            enabled = true,
            onSurfaceColor = HorizonOnSurface
        )
        val darkTint = EditorialBackdropDefaults.backButtonIconTint(
            enabled = true,
            onSurfaceColor = HorizonOnSurfaceDark
        )

        assertTrue(contrastRatio(lightTint, lightOverSky) >= 4.5)
        assertTrue(contrastRatio(lightTint, lightOverWhite) >= 4.5)
        assertTrue(contrastRatio(darkTint, darkOverWhite) >= 4.5)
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
