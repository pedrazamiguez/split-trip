package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import dev.chrisbanes.haze.HazeState
import es.pedrazamiguez.splittrip.core.designsystem.foundation.GlassmorphismDefaults
import es.pedrazamiguez.splittrip.core.designsystem.foundation.LocalHazeState
import es.pedrazamiguez.splittrip.core.designsystem.foundation.LocalIsInsideGlassSheet
import es.pedrazamiguez.splittrip.core.designsystem.foundation.horizonGlassEffect
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme

/**
 * Frosted glassmorphic sheet container backed by Haze 2.1.0 (`Modifier.horizonGlassEffect`).
 *
 * Uses photography-tuned light/dark translucency, rounded corners, and a subtle specular
 * ghost-border highlight without drop shadows. Provides [LocalIsInsideGlassSheet] as `true` so
 * nested Horizon Soft Fields automatically adapt for crisp legibility over translucent glass.
 */
@Composable
fun GlassmorphicSheet(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = LocalHazeState.current,
    shape: Shape = MaterialTheme.shapes.large,
    contentPadding: PaddingValues = EditorialBackdropDefaults.SheetContentPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isAppInDarkTheme()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val darkContainerColor = MaterialTheme.colorScheme.surfaceContainer
    val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant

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
                surfaceColor = surfaceColor,
                darkContainerColor = darkContainerColor
            ),
            shape = shape
        )
    }

    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
        LocalIsInsideGlassSheet provides true
    ) {
        Column(
            modifier = modifier
                .clip(shape)
                .then(backdropModifier)
                .border(
                    width = EditorialBackdropDefaults.SpecularBorderWidth,
                    brush = EditorialBackdropDefaults.sheetBorderBrush(isDark, outlineVariantColor),
                    shape = shape
                )
                .padding(contentPadding),
            content = content
        )
    }
}
