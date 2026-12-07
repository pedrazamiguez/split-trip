package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import es.pedrazamiguez.splittrip.core.designsystem.foundation.LocalIsInsideGlassSheet
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme

private const val STANDARD_FOCUS_BORDER_ALPHA = 0.20f
private const val GLASS_FIELD_CONTAINER_ALPHA_LIGHT = 0.92f
private const val GLASS_FIELD_CONTAINER_ALPHA_DARK = 0.88f
private const val GLASS_FIELD_REST_BORDER_ALPHA = 0.40f
private const val GLASS_FIELD_FOCUS_BORDER_ALPHA_LIGHT = 0.45f
private const val GLASS_FIELD_FOCUS_BORDER_ALPHA_DARK = 0.50f

/**
 * Returns the Horizon "Soft Field" colors for [StyledOutlinedTextField].
 *
 * When hosted inside a [GlassmorphicSheet][es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.GlassmorphicSheet]
 * ([LocalIsInsideGlassSheet] == `true`), automatically delegates to [glassSoftFieldColors] so
 * inputs lift cleanly off frosted photography glass without call-site boilerplate.
 */
@Composable
fun softFieldColors(): TextFieldColors {
    if (LocalIsInsideGlassSheet.current) return glassSoftFieldColors()
    return horizonSoftFieldColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = STANDARD_FOCUS_BORDER_ALPHA),
        unfocusedBorderColor = Color.Transparent
    )
}

/**
 * Returns glass-adapted Horizon "Soft Field" colors for text inputs hosted inside a
 * [GlassmorphicSheet][es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.GlassmorphicSheet].
 */
@Composable
fun glassSoftFieldColors(): TextFieldColors {
    val isDark = isAppInDarkTheme()
    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = GLASS_FIELD_CONTAINER_ALPHA_DARK)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = GLASS_FIELD_CONTAINER_ALPHA_LIGHT)
    }
    val focusedBorderColor = MaterialTheme.colorScheme.outline.copy(
        alpha = if (isDark) GLASS_FIELD_FOCUS_BORDER_ALPHA_DARK else GLASS_FIELD_FOCUS_BORDER_ALPHA_LIGHT
    )
    val restBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = GLASS_FIELD_REST_BORDER_ALPHA)

    return horizonSoftFieldColors(
        containerColor = containerColor,
        focusedBorderColor = focusedBorderColor,
        unfocusedBorderColor = restBorderColor
    )
}

@Composable
private fun horizonSoftFieldColors(
    containerColor: Color,
    focusedBorderColor: Color,
    unfocusedBorderColor: Color
): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = containerColor,
    unfocusedContainerColor = containerColor,
    disabledContainerColor = containerColor,
    errorContainerColor = containerColor,
    focusedBorderColor = focusedBorderColor,
    unfocusedBorderColor = unfocusedBorderColor,
    disabledBorderColor = unfocusedBorderColor,
    errorBorderColor = MaterialTheme.colorScheme.error,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    disabledTextColor = MaterialTheme.colorScheme.onSurface,
    errorTextColor = MaterialTheme.colorScheme.onSurface,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    errorPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    errorSupportingTextColor = MaterialTheme.colorScheme.error,
    cursorColor = MaterialTheme.colorScheme.primary,
    errorCursorColor = MaterialTheme.colorScheme.error
)
