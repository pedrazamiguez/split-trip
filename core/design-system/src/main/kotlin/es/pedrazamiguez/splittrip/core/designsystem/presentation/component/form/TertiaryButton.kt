package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.extension.debouncedClickable
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme

private val TERTIARY_BUTTON_HEIGHT = 48.dp
private val TERTIARY_BORDER_WIDTH = 1.dp
private val LOADING_INDICATOR_SIZE = 20.dp
private val LOADING_INDICATOR_STROKE_WIDTH = 2.dp
private const val BORDER_ALPHA_LIGHT = 0.35f
private const val BORDER_ALPHA_DARK = 0.32f
private const val DISABLED_BORDER_ALPHA = 0.12f
private const val DISABLED_CONTENT_ALPHA = 0.38f

/**
 * A tertiary-tier ghost button completing the Horizon Narrative 3-tier button hierarchy
 * ([GradientButton] > [SecondaryButton] > [TertiaryButton]).
 *
 * Uses a transparent fill with a subtle ghost outline (`outlineVariant`) and
 * `onSurfaceVariant` content so lower-emphasis actions (e.g., "Continue as Guest") stay
 * visually subordinate to secondary and primary CTAs.
 *
 * @param text           The label displayed on the button.
 * @param onClick        Called when the user taps the button (only fires when [enabled]).
 * @param modifier       Optional [Modifier] for width/padding. Height is managed internally.
 * @param enabled        Whether the button is interactive.
 * @param isLoading      Replaces the label with a spinner and suppresses interaction.
 * @param leadingIcon    Optional icon to the left of [text].
 * @param trailingIcon   Optional icon to the right of [text].
 * @param contentColor   Optional enabled foreground colour override; defaults to `onSurfaceVariant`.
 * @param contentPadding Inner padding applied around the button content.
 */
@Composable
fun TertiaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    contentColor: Color = Color.Unspecified,
    contentPadding: PaddingValues = GradientButtonDefaults.ContentPadding
) {
    val interactable = enabled && !isLoading
    val isDark = isAppInDarkTheme()

    val borderColor = if (enabled) {
        val borderAlpha = if (isDark) BORDER_ALPHA_DARK else BORDER_ALPHA_LIGHT
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = borderAlpha)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_BORDER_ALPHA)
    }

    val baseContentColor = if (contentColor != Color.Unspecified) {
        contentColor
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val resolvedContentColor = if (enabled) {
        baseContentColor
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = TERTIARY_BUTTON_HEIGHT)
            .border(
                width = TERTIARY_BORDER_WIDTH,
                color = borderColor,
                shape = CircleShape
            )
            .clip(CircleShape)
            .debouncedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = resolvedContentColor),
                enabled = interactable,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(LOADING_INDICATOR_SIZE),
                    color = resolvedContentColor,
                    strokeWidth = LOADING_INDICATOR_STROKE_WIDTH
                )
            } else {
                ButtonContentRow(text, resolvedContentColor, leadingIcon, trailingIcon)
            }
        }
    }
}
