package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.LocalHazeState
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing

/**
 * Full-bleed edge-to-edge atmospheric scaffold for pre-app travel photography screens.
 *
 * Hosts an un-padded [backdrop] layer tagged with `hazeSource`, applies theme-aware top and
 * optional bottom contrast scrims, provides [LocalHazeState] to foreground slots, and handles
 * Android 15+ safe-drawing + IME insets without double-padding.
 */
@Suppress("LongMethod", "CognitiveComplexMethod")
@Composable
fun EditorialBackdropScaffold(
    backdrop: EditorialBackdrop,
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    headline: (@Composable ColumnScope.() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    showBottomScrim: Boolean = footer != null,
    sheetPlacement: EditorialSheetPlacement = EditorialSheetPlacement.BOTTOM_ANCHORED,
    scrollState: ScrollState = rememberScrollState(),
    contentPadding: PaddingValues = EditorialBackdropDefaults.ContentPadding,
    sheetContent: @Composable ColumnScope.() -> Unit
) {
    val isDark = isAppInDarkTheme()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val hazeState = remember { HazeState() }
    val veilAlpha = EditorialBackdropDefaults.photoVeilAlpha(isDark)

    Box(modifier = modifier.fillMaxSize().background(surfaceColor)) {
        Box(modifier = Modifier.fillMaxSize().hazeSource(state = hazeState)) {
            Crossfade(
                targetState = backdrop,
                animationSpec = tween(EditorialBackdropDefaults.BACKDROP_CROSSFADE_DURATION_MS),
                label = "EditorialBackdropCrossfade"
            ) { targetBackdrop ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(targetBackdrop.drawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (veilAlpha > 0f) {
                        Box(modifier = Modifier.fillMaxSize().background(surfaceColor.copy(alpha = veilAlpha)))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                EditorialBackdropDefaults.topScrimBrush(
                                    darkTheme = isDark,
                                    scrimTone = targetBackdrop.scrimTone,
                                    surfaceColor = surfaceColor
                                )
                            )
                    )
                }
            }
            if (showBottomScrim) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(EditorialBackdropDefaults.bottomScrimBrush(isDark, surfaceColor))
                )
            }
        }

        CompositionLocalProvider(LocalHazeState provides hazeState) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.exclude(WindowInsets.ime))
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val viewportMinHeight = maxHeight
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = EditorialBackdropDefaults.MaxContentWidth)
                            .fillMaxWidth()
                            .heightIn(min = viewportMinHeight)
                            .padding(contentPadding),
                        verticalArrangement = resolveVerticalArrangement(sheetPlacement)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            topBar?.invoke()
                            if (topBar != null && headline != null) {
                                Spacer(Modifier.height(MaterialTheme.spacing.ExtraLarge))
                            }
                            headline?.invoke(this)
                            if (topBar != null || headline != null) {
                                Spacer(Modifier.height(MaterialTheme.spacing.ExtraLarge))
                            }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            sheetContent()
                            if (footer != null) {
                                Spacer(Modifier.height(MaterialTheme.spacing.Large))
                                footer()
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveVerticalArrangement(sheetPlacement: EditorialSheetPlacement): Arrangement.Vertical =
    if (sheetPlacement == EditorialSheetPlacement.BOTTOM_ANCHORED) {
        Arrangement.SpaceBetween
    } else {
        Arrangement.Top
    }
