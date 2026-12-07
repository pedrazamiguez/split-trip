package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form

import androidx.compose.foundation.layout.PaddingValues
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripSpacing

/**
 * Visual style variants for [TertiaryButton].
 */
enum class TertiaryButtonStyle {
    OUTLINED,
    BORDERLESS
}

internal fun resolveTertiaryButtonHasBorder(style: TertiaryButtonStyle): Boolean =
    style == TertiaryButtonStyle.OUTLINED

internal fun resolveTertiaryButtonHasRipple(style: TertiaryButtonStyle): Boolean =
    style == TertiaryButtonStyle.OUTLINED

internal fun resolveTertiaryButtonDefaultPadding(style: TertiaryButtonStyle): PaddingValues =
    when (style) {
        TertiaryButtonStyle.OUTLINED -> GradientButtonDefaults.ContentPadding
        TertiaryButtonStyle.BORDERLESS -> PaddingValues(
            horizontal = SplitTripSpacing.Medium,
            vertical = SplitTripSpacing.Small
        )
    }
