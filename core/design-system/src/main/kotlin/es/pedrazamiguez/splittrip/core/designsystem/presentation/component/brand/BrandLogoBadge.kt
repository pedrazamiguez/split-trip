package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.R
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.FlatCard

private val HALO_SIZE = 112.dp
private val BADGE_SIZE = 84.dp
private val LOGO_ICON_SIZE = 56.dp
private val BADGE_ELEVATION = 4.dp
private const val HALO_ALPHA_LIGHT = 0.14f
private const val HALO_ALPHA_DARK = 0.24f

/**
 * Horizon-styled brand logo badge featuring a soft radial tonal halo around an elevated
 * rounded-squircle [FlatCard] that hosts the SplitTrip brand mark.
 */
@Composable
fun BrandLogoBadge(
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    val haloAlpha = if (isDark) HALO_ALPHA_DARK else HALO_ALPHA_LIGHT
    val badgeColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Box(
        modifier = modifier
            .size(HALO_SIZE)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = haloAlpha),
                        Color.Transparent
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        FlatCard(
            modifier = Modifier.size(BADGE_SIZE),
            shape = MaterialTheme.shapes.medium,
            color = badgeColor,
            ghostBorder = true,
            elevation = BADGE_ELEVATION
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_brand_logo),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(LOGO_ICON_SIZE)
                )
            }
        }
    }
}
