package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import dev.chrisbanes.haze.HazeState
import es.pedrazamiguez.splittrip.core.designsystem.R
import es.pedrazamiguez.splittrip.core.designsystem.extension.debouncedClickable
import es.pedrazamiguez.splittrip.core.designsystem.foundation.GlassmorphismDefaults
import es.pedrazamiguez.splittrip.core.designsystem.foundation.LocalHazeState
import es.pedrazamiguez.splittrip.core.designsystem.foundation.horizonGlassEffect
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.ArrowLeft
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand.BrandMarkLockup
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand.BrandMarkLockupSize

/**
 * Shared top bar for pre-app editorial screens hosted inside [EditorialBackdropScaffold].
 *
 * Pairs an optional frosted/translucent circular back control with [BrandMarkLockup] and an
 * optional [trailingAction] slot.
 */
@Composable
fun EditorialTopBar(
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    backEnabled: Boolean = true,
    showBrandLockup: Boolean = true,
    brandLockupSize: BrandMarkLockupSize = BrandMarkLockupSize.COMPACT,
    hazeState: HazeState? = LocalHazeState.current,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                EditorialBackButton(
                    onBackClick = onBackClick,
                    enabled = backEnabled,
                    hazeState = hazeState
                )
            }
            if (showBrandLockup) {
                BrandMarkLockup(
                    size = brandLockupSize,
                    hazeState = hazeState
                )
            }
        }
        trailingAction?.invoke()
    }
}

@Composable
private fun EditorialBackButton(
    onBackClick: () -> Unit,
    enabled: Boolean,
    hazeState: HazeState?
) {
    val isDark = isAppInDarkTheme()
    val backLabel = stringResource(R.string.content_description_back)
    val backdropModifier = if (hazeState != null) {
        Modifier.horizonGlassEffect(
            hazeState = hazeState,
            darkTheme = isDark,
            style = GlassmorphismDefaults.editorialGlassStyle(isDark)
        )
    } else {
        Modifier.background(
            color = EditorialBackdropDefaults.glassFallbackContainerColor(
                darkTheme = isDark,
                surfaceColor = MaterialTheme.colorScheme.surface,
                darkContainerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            shape = CircleShape
        )
    }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .debouncedClickable(
                enabled = enabled,
                onClickLabel = backLabel,
                role = Role.Button,
                onClick = onBackClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(EditorialBackdropDefaults.BackButtonSize)
                .clip(CircleShape)
                .then(backdropModifier)
                .border(
                    width = EditorialBackdropDefaults.SpecularBorderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = EditorialBackdropDefaults.backButtonBorderAlpha(isDark)
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = TablerIcons.Outline.ArrowLeft,
                contentDescription = backLabel,
                tint = EditorialBackdropDefaults.backButtonIconTint(
                    enabled = enabled,
                    onSurfaceColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.size(EditorialBackdropDefaults.BackButtonIconSize)
            )
        }
    }
}
