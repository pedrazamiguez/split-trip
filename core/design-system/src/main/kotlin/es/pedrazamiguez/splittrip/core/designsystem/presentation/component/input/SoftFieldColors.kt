package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Returns the Horizon "Soft Field" colors for [StyledOutlinedTextField].
 *
 * Implements the §5 "Soft Field" pattern from the Horizon Narrative:
 * - **Container**: `surfaceContainerLow` in all states — fields look like soft,
 *   borderless containers that barely lift from the page background, keeping the
 *   overall UI light and bright without appearing disabled.
 * - **Border at rest**: fully transparent — no outline is visible.
 * - **Border on focus**: `outline` colour at 20 % opacity — a subtle ghost border appears
 *   on all four sides, giving the user clear focus feedback without visual noise.
 * - **Border in error**: full `error` colour — always visible regardless of focus state.
 * - **Disabled/read-only**: transparent border and same container colour for consistency
 *   with the rest of the form (used by dropdown triggers).
 */
@Composable
fun softFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    // Container — Soft Field background (surfaceContainerLow in all states)
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,

    // Border — transparent at rest, ghost on focus, full error colour in error state
    focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
    unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    errorBorderColor = MaterialTheme.colorScheme.error,

    // Text
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    disabledTextColor = MaterialTheme.colorScheme.onSurface,
    errorTextColor = MaterialTheme.colorScheme.onSurface,

    // Placeholder (shown when field is empty, no label inside)
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    errorPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,

    // Icon colors for disabled state (e.g., read-only dropdown triggers)
    disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,

    // Supporting text (error message etc.)
    disabledSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    errorSupportingTextColor = MaterialTheme.colorScheme.error,

    // Cursor and selection
    cursorColor = MaterialTheme.colorScheme.primary,
    errorCursorColor = MaterialTheme.colorScheme.error
)
