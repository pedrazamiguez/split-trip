package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.extension.debouncedClickable
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme

private val SECONDARY_BUTTON_HEIGHT = 56.dp
private val LOADING_INDICATOR_SIZE = 24.dp
private val LOADING_INDICATOR_STROKE_WIDTH = 2.dp
private const val DISABLED_CONTAINER_ALPHA = 0.12f
private const val DISABLED_CONTENT_ALPHA = 0.38f

/**
 * A secondary-tier button following the Horizon Narrative design spec.
 *
 * Visually lighter than [GradientButton] but shares the same pill shape, height,
 * and Box-based shadow pattern. Uses `surfaceContainerHigh` as the container colour
 * with `onSurface` content — appropriate for secondary actions such as "Back" or
 * "Cancel".
 *
 * **Loading behaviour:** When [isLoading] is `true`, the button keeps its container
 * background and shadow but replaces the label with a [CircularProgressIndicator]
 * in the content colour and suppresses tap events — matching [GradientButton]'s
 * loading pattern.
 *
 * @param text           The label displayed on the button.
 * @param onClick        Called when the user taps the button (only fires when [enabled]).
 * @param modifier       Optional [Modifier] for width/padding. Height is managed internally.
 * @param enabled        Whether the button is interactive.
 * @param isLoading      Replaces the label with a spinner and suppresses interaction.
 * @param leadingIcon    Optional icon to the left of [text].
 * @param trailingIcon   Optional icon to the right of [text].
 * @param containerColor Optional enabled container colour override; defaults to `surfaceContainerHigh`.
 * @param elevation      Ambient shadow elevation in light mode (suppressed in dark mode or disabled state).
 *                       Pass [SecondaryButtonDefaults.TonalElevation] (`0.dp`) for shadow-free tonal rendering.
 * @param contentPadding Inner padding applied around the button content.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    containerColor: Color = Color.Unspecified,
    elevation: Dp = SecondaryButtonDefaults.DefaultElevation,
    contentPadding: PaddingValues = GradientButtonDefaults.ContentPadding
) {
    val interactable = enabled && !isLoading
    val effectiveElevation = resolveSecondaryButtonElevation(
        enabled = enabled,
        elevation = elevation,
        isDark = isAppInDarkTheme()
    )

    val resolvedContainerColor = if (enabled) {
        if (containerColor != Color.Unspecified) {
            containerColor
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTAINER_ALPHA)
    }

    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val shadowModifier = if (effectiveElevation > 0.dp) {
        Modifier.shadow(elevation = effectiveElevation, shape = CircleShape)
    } else {
        Modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(SECONDARY_BUTTON_HEIGHT)
            .then(shadowModifier)
            .clip(CircleShape)
            .background(color = resolvedContainerColor, shape = CircleShape)
            .debouncedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = MaterialTheme.colorScheme.onSurface),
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
                    color = contentColor,
                    strokeWidth = LOADING_INDICATOR_STROKE_WIDTH
                )
            } else {
                ButtonContentRow(text, contentColor, leadingIcon, trailingIcon)
            }
        }
    }
}
