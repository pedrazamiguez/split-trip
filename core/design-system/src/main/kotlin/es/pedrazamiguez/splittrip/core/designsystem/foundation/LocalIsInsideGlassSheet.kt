package es.pedrazamiguez.splittrip.core.designsystem.foundation

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

/**
 * CompositionLocal indicating whether the current composition subtree is hosted inside a
 * [GlassmorphicSheet][es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.GlassmorphicSheet].
 *
 * When `true`, `softFieldColors()` automatically delegates to `glassSoftFieldColors()` so nested
 * text inputs remain visually distinct over translucent frosted glass without call-site boilerplate.
 */
val LocalIsInsideGlassSheet: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }
