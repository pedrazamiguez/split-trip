package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripSpacing
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ButtonHierarchyRefinementsTest {

    @Test
    fun `resolveSecondaryButtonElevation returns requested elevation when enabled in light mode`() {
        assertEquals(
            4.dp,
            resolveSecondaryButtonElevation(
                enabled = true,
                elevation = SecondaryButtonDefaults.DefaultElevation,
                isDark = false
            )
        )
    }

    @Test
    fun `resolveSecondaryButtonElevation returns 0dp for tonal elevation, disabled state, or dark mode`() {
        assertEquals(
            0.dp,
            resolveSecondaryButtonElevation(
                enabled = true,
                elevation = SecondaryButtonDefaults.TonalElevation,
                isDark = false
            )
        )
        assertEquals(
            0.dp,
            resolveSecondaryButtonElevation(
                enabled = false,
                elevation = SecondaryButtonDefaults.DefaultElevation,
                isDark = false
            )
        )
        assertEquals(
            0.dp,
            resolveSecondaryButtonElevation(
                enabled = true,
                elevation = SecondaryButtonDefaults.DefaultElevation,
                isDark = true
            )
        )
    }

    @Test
    fun `resolveGradientButtonElevation returns default 4dp in light mode and suppresses in dark or disabled`() {
        assertEquals(
            4.dp,
            resolveGradientButtonElevation(
                enabled = true,
                elevation = GradientButtonDefaults.DefaultElevation,
                isDark = false
            )
        )
        assertEquals(
            0.dp,
            resolveGradientButtonElevation(
                enabled = true,
                elevation = GradientButtonDefaults.FlatElevation,
                isDark = false
            )
        )
        assertEquals(
            0.dp,
            resolveGradientButtonElevation(
                enabled = false,
                elevation = GradientButtonDefaults.DefaultElevation,
                isDark = false
            )
        )
        assertEquals(
            0.dp,
            resolveGradientButtonElevation(
                enabled = true,
                elevation = GradientButtonDefaults.DefaultElevation,
                isDark = true
            )
        )
    }

    @Test
    fun `resolveTertiaryButtonHasBorder returns true only for OUTLINED style`() {
        assertTrue(resolveTertiaryButtonHasBorder(TertiaryButtonStyle.OUTLINED))
        assertFalse(resolveTertiaryButtonHasBorder(TertiaryButtonStyle.BORDERLESS))
    }

    @Test
    fun `resolveTertiaryButtonHasRipple returns true only for OUTLINED style`() {
        assertTrue(resolveTertiaryButtonHasRipple(TertiaryButtonStyle.OUTLINED))
        assertFalse(resolveTertiaryButtonHasRipple(TertiaryButtonStyle.BORDERLESS))
    }

    @Test
    fun `resolveTertiaryButtonDefaultPadding uses compact padding for BORDERLESS and standard for OUTLINED`() {
        assertEquals(
            GradientButtonDefaults.ContentPadding,
            resolveTertiaryButtonDefaultPadding(TertiaryButtonStyle.OUTLINED)
        )
        assertEquals(
            PaddingValues(horizontal = SplitTripSpacing.Medium, vertical = SplitTripSpacing.Small),
            resolveTertiaryButtonDefaultPadding(TertiaryButtonStyle.BORDERLESS)
        )
    }
}
