package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Elevation defaults for [SecondaryButton].
 */
object SecondaryButtonDefaults {
    val DefaultElevation: Dp = 4.dp
    val TonalElevation: Dp = 0.dp
}

internal fun resolveSecondaryButtonElevation(
    enabled: Boolean,
    elevation: Dp,
    isDark: Boolean
): Dp = if (enabled && !isDark && elevation > 0.dp) elevation else 0.dp
