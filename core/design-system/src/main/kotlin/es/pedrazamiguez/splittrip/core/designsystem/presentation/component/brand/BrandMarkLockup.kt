package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import es.pedrazamiguez.splittrip.core.designsystem.R
import es.pedrazamiguez.splittrip.core.designsystem.foundation.LocalHazeState
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripSpacing
import es.pedrazamiguez.splittrip.core.designsystem.foundation.horizonGlassEffect
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing

private const val FROSTED_PILL_FALLBACK_ALPHA = 0.78f
private const val FROSTED_PILL_BORDER_ALPHA_LIGHT = 0.22f
private const val FROSTED_PILL_BORDER_ALPHA_DARK = 0.26f
private val FROSTED_PILL_BORDER_WIDTH = 1.dp
private val FROSTED_PILL_PADDING = PaddingValues(
    horizontal = SplitTripSpacing.Medium,
    vertical = SplitTripSpacing.ExtraSmall
)

/**
 * Compact horizontal brand lockup pairing `ic_brand_logo` and the dual-tone [buildBrandWordmark]
 * (`Split` in `onSurface`, `Trip` in Horizon Blue `primary`), optionally hosted in a subtle
 * neutral frosted pill over atmospheric photography.
 */
@Composable
fun BrandMarkLockup(
    modifier: Modifier = Modifier,
    size: BrandMarkLockupSize = BrandMarkLockupSize.DEFAULT,
    frostedPill: Boolean = false,
    hazeState: HazeState? = LocalHazeState.current
) {
    val isDark = isAppInDarkTheme()
    val wordmark = buildBrandWordmark(
        appName = stringResource(R.string.app_name),
        leadingColor = MaterialTheme.colorScheme.onSurface,
        accentColor = MaterialTheme.colorScheme.primary
    )

    val containerModifier = if (frostedPill) {
        val pillBackdrop = if (hazeState != null) {
            Modifier.horizonGlassEffect(hazeState = hazeState, darkTheme = isDark)
        } else {
            Modifier.background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = FROSTED_PILL_FALLBACK_ALPHA),
                shape = CircleShape
            )
        }
        val borderAlpha = if (isDark) FROSTED_PILL_BORDER_ALPHA_DARK else FROSTED_PILL_BORDER_ALPHA_LIGHT
        Modifier
            .clip(CircleShape)
            .then(pillBackdrop)
            .border(
                width = FROSTED_PILL_BORDER_WIDTH,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = borderAlpha),
                shape = CircleShape
            )
            .padding(FROSTED_PILL_PADDING)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .then(containerModifier)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_brand_logo),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(size.iconSize)
        )
        Text(
            text = wordmark,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = size.fontSize,
                lineHeight = size.lineHeight,
                letterSpacing = size.letterSpacing
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}
