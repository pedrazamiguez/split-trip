package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.extension.debouncedClickable
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripSpacing
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme

private val GRADIENT_BUTTON_HEIGHT = 56.dp
private val LOADING_INDICATOR_SIZE = 24.dp
private val LOADING_INDICATOR_STROKE_WIDTH = 2.dp

private const val DISABLED_CONTAINER_ALPHA = 0.12f
private const val DISABLED_CONTENT_ALPHA = 0.38f
private const val AMBIENT_SHADOW_TINT_ALPHA = 0.28f

/**
 * How far the gradient end colour drifts from the start colour.
 *
 * The M3 token gap between `primary` (tone-80) and `primaryContainer` (tone-30)
 * in dark mode is ~50 tones, which produces a jarring gradient. By lerping the
 * end stop only [GRADIENT_BLEND_FRACTION] of the way toward [GradientButtonColors.gradientEnd],
 * the gradient stays subtle regardless of the theme's tone spread.
 *
 * `0.35f` ≈ one-third shift — enough to be perceptible, never harsh.
 */
private const val GRADIENT_BLEND_FRACTION = 0.35f

/**
 * Colour configuration for [GradientButton].
 *
 * Each instance defines the two gradient stops and the foreground (content) colour
 * for a specific tier (primary, secondary, tertiary, …).
 * Use the factory methods in [GradientButtonDefaults] to create instances that
 * derive from the active [MaterialTheme.colorScheme].
 *
 * @property gradientStart The start colour of the linear gradient background.
 * @property gradientEnd   The end colour of the linear gradient background.
 * @property contentColor  The foreground colour applied to text, icons, and the
 *                         loading indicator.
 */
@Immutable
data class GradientButtonColors(
    val gradientStart: Color,
    val gradientEnd: Color,
    val contentColor: Color
)

/**
 * Defaults and factory methods for [GradientButton].
 */
object GradientButtonDefaults {

    val ContentPadding: PaddingValues = PaddingValues(horizontal = SplitTripSpacing.ExtraLarge)
    val CompactContentPadding: PaddingValues = PaddingValues(horizontal = SplitTripSpacing.Medium)
    val IconSize: Dp = BUTTON_ICON_SIZE
    val DefaultElevation: Dp = 4.dp
    val FlatElevation: Dp = 0.dp

    /** Primary tier — `primary → primaryContainer`, white/onPrimary content. */
    @Composable
    fun primaryColors() = GradientButtonColors(
        gradientStart = MaterialTheme.colorScheme.primary,
        gradientEnd = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimary
    )

    /** Secondary tier — `secondary → secondaryContainer`, onSecondary content. */
    @Composable
    fun secondaryColors() = GradientButtonColors(
        gradientStart = MaterialTheme.colorScheme.secondary,
        gradientEnd = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondary
    )

    /** Tertiary tier — `tertiary → tertiaryContainer`, onTertiary content. */
    @Composable
    fun tertiaryColors() = GradientButtonColors(
        gradientStart = MaterialTheme.colorScheme.tertiary,
        gradientEnd = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiary
    )
}

internal fun resolveGradientButtonElevation(
    enabled: Boolean,
    elevation: Dp,
    isDark: Boolean
): Dp = if (enabled && !isDark && elevation > 0.dp) elevation else 0.dp

/**
 * A gradient CTA button implementing the Horizon Narrative style (§5 Buttons).
 *
 * Renders a full-pill button with a linear gradient fill derived from [colors].
 * By default uses the primary tier (`primary → primaryContainer`) but callers
 * can switch to any colour tier via [GradientButtonDefaults] factory methods
 * (e.g. [GradientButtonDefaults.secondaryColors]).
 *
 * Built as a plain [Box] with [clickable] and [Modifier.shadow] — follows the same proven
 * shadow + clip + background pattern used by the bottom navigation bar. Intentionally avoids
 * Material `Button`/`Surface` composables whose internal `graphicsLayer` can occlude the
 * platform shadow.
 *
 * **Loading behaviour:** When [isLoading] is `true`, the button keeps its gradient
 * background and shadow but replaces the label with a [CircularProgressIndicator]
 * in [GradientButtonColors.contentColor] and suppresses tap events.
 *
 * @param text         The label displayed on the button.
 * @param onClick      Called when the user taps the button.
 * @param modifier     Optional [Modifier] for width/padding. Height is managed internally.
 * @param colors       Gradient and content colours. Defaults to [GradientButtonDefaults.primaryColors].
 * @param enabled      Whether the button is interactive and visually enabled.
 * @param isLoading    Replaces the label with a spinner and suppresses interaction.
 * @param leadingIcon    Optional icon to the left of [text].
 * @param trailingIcon   Optional icon to the right of [text].
 * @param elevation      Ambient shadow elevation in light mode (suppressed in dark mode or disabled state).
 * @param contentPadding Inner padding applied around the button content.
 */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: GradientButtonColors = GradientButtonDefaults.primaryColors(),
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    elevation: Dp = GradientButtonDefaults.DefaultElevation,
    contentPadding: PaddingValues = GradientButtonDefaults.ContentPadding
) {
    val interactable = enabled && !isLoading
    val effectiveElevation = resolveGradientButtonElevation(
        enabled = enabled,
        elevation = elevation,
        isDark = isAppInDarkTheme()
    )
    val disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTAINER_ALPHA)
    val contentColor = if (enabled) {
        colors.contentColor
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = GRADIENT_BUTTON_HEIGHT)
            .then(buildGradientShadowModifier(effectiveElevation, colors.gradientStart))
            .clip(CircleShape)
            .then(buildGradientBackgroundModifier(enabled, colors, disabledContainerColor))
            .debouncedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.contentColor),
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

private fun buildGradientShadowModifier(
    effectiveElevation: Dp,
    gradientStart: Color
): Modifier = if (effectiveElevation > 0.dp) {
    val shadowTint = gradientStart.copy(alpha = AMBIENT_SHADOW_TINT_ALPHA)
    Modifier.shadow(
        elevation = effectiveElevation,
        shape = CircleShape,
        ambientColor = shadowTint,
        spotColor = shadowTint
    )
} else {
    Modifier
}

private fun buildGradientBackgroundModifier(
    enabled: Boolean,
    colors: GradientButtonColors,
    disabledContainerColor: Color
): Modifier = if (enabled) {
    val subtleEnd = lerp(colors.gradientStart, colors.gradientEnd, GRADIENT_BLEND_FRACTION)
    Modifier.background(
        brush = Brush.linearGradient(colors = listOf(colors.gradientStart, subtleEnd)),
        shape = CircleShape
    )
} else {
    Modifier.background(color = disabledContainerColor, shape = CircleShape)
}
