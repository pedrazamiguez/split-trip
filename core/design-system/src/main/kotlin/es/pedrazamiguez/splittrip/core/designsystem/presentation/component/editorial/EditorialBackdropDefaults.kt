package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripSpacing

/**
 * Design tokens, contrast-calibrated scrim stops, and specular border helpers for
 * [EditorialBackdropScaffold] and [GlassmorphicSheet].
 */
object EditorialBackdropDefaults {

    val MaxContentWidth: Dp = 420.dp

    val ContentPadding: PaddingValues = PaddingValues(
        horizontal = SplitTripSpacing.Large,
        vertical = SplitTripSpacing.Large
    )

    val SheetContentPadding: PaddingValues = PaddingValues(SplitTripSpacing.ExtraLarge)

    val SpecularBorderWidth: Dp = 1.dp

    val BackButtonSize: Dp = 40.dp

    val BackButtonIconSize: Dp = 20.dp

    const val BACK_BUTTON_BORDER_ALPHA_LIGHT: Float = 0.22f

    const val BACK_BUTTON_BORDER_ALPHA_DARK: Float = 0.26f

    const val BACK_BUTTON_DISABLED_CONTENT_ALPHA: Float = 0.38f

    const val BACKDROP_CROSSFADE_DURATION_MS: Int = 450

    const val DARK_PHOTO_VEIL_ALPHA: Float = 0.28f

    const val GLASS_FALLBACK_ALPHA_LIGHT: Float = 0.88f

    const val GLASS_FALLBACK_ALPHA_DARK: Float = 0.88f

    private const val TOP_STOP_START = 0.00f
    private const val TOP_STOP_DARK_MID = 0.26f
    private const val TOP_STOP_DARK_FADE = 0.48f
    private const val TOP_STOP_DARK_END = 0.70f

    private const val TOP_ALPHA_DARK_START = 0.90f
    private const val TOP_ALPHA_DARK_MID = 0.78f
    private const val TOP_ALPHA_DARK_FADE = 0.38f

    private const val TOP_STOP_DUSK_MID = 0.26f
    private const val TOP_STOP_DUSK_FADE = 0.48f
    private const val TOP_STOP_DUSK_END = 0.70f

    private const val TOP_ALPHA_DUSK_START = 0.95f
    private const val TOP_ALPHA_DUSK_MID = 0.86f
    private const val TOP_ALPHA_DUSK_FADE = 0.44f

    private const val TOP_STOP_DAYLIGHT_MID = 0.24f
    private const val TOP_STOP_DAYLIGHT_FADE = 0.46f
    private const val TOP_STOP_DAYLIGHT_END = 0.66f

    private const val TOP_ALPHA_DAYLIGHT_START = 0.90f
    private const val TOP_ALPHA_DAYLIGHT_MID = 0.78f
    private const val TOP_ALPHA_DAYLIGHT_FADE = 0.34f

    private const val BOTTOM_STOP_START = 0.72f
    private const val BOTTOM_STOP_MID = 0.86f
    private const val BOTTOM_STOP_END = 1.00f

    private const val BOTTOM_ALPHA_MID_LIGHT = 0.64f
    private const val BOTTOM_ALPHA_MID_DARK = 0.68f
    private const val BOTTOM_ALPHA_END_LIGHT = 0.88f
    private const val BOTTOM_ALPHA_END_DARK = 0.90f

    private const val SHEET_BORDER_TOP_ALPHA_LIGHT = 0.65f
    private const val SHEET_BORDER_BOTTOM_ALPHA_LIGHT = 0.22f
    private const val SHEET_BORDER_TOP_ALPHA_DARK = 0.22f
    private const val SHEET_BORDER_BOTTOM_ALPHA_DARK = 0.14f

    /**
     * Returns the full-screen dark toning veil alpha applied over photography in dark mode.
     */
    fun photoVeilAlpha(darkTheme: Boolean): Float =
        if (darkTheme) DARK_PHOTO_VEIL_ALPHA else 0f

    /**
     * Returns the contrast-calibrated top vertical scrim stops for [darkTheme] and [scrimTone].
     */
    fun topScrimStops(
        darkTheme: Boolean,
        scrimTone: EditorialBackdropScrimTone,
        surfaceColor: Color
    ): List<EditorialScrimStop> = when {
        darkTheme -> listOf(
            EditorialScrimStop(TOP_STOP_START, surfaceColor.copy(alpha = TOP_ALPHA_DARK_START)),
            EditorialScrimStop(TOP_STOP_DARK_MID, surfaceColor.copy(alpha = TOP_ALPHA_DARK_MID)),
            EditorialScrimStop(TOP_STOP_DARK_FADE, surfaceColor.copy(alpha = TOP_ALPHA_DARK_FADE)),
            EditorialScrimStop(TOP_STOP_DARK_END, Color.Transparent)
        )
        scrimTone == EditorialBackdropScrimTone.DUSK -> listOf(
            EditorialScrimStop(TOP_STOP_START, surfaceColor.copy(alpha = TOP_ALPHA_DUSK_START)),
            EditorialScrimStop(TOP_STOP_DUSK_MID, surfaceColor.copy(alpha = TOP_ALPHA_DUSK_MID)),
            EditorialScrimStop(TOP_STOP_DUSK_FADE, surfaceColor.copy(alpha = TOP_ALPHA_DUSK_FADE)),
            EditorialScrimStop(TOP_STOP_DUSK_END, Color.Transparent)
        )
        else -> listOf(
            EditorialScrimStop(TOP_STOP_START, surfaceColor.copy(alpha = TOP_ALPHA_DAYLIGHT_START)),
            EditorialScrimStop(TOP_STOP_DAYLIGHT_MID, surfaceColor.copy(alpha = TOP_ALPHA_DAYLIGHT_MID)),
            EditorialScrimStop(TOP_STOP_DAYLIGHT_FADE, surfaceColor.copy(alpha = TOP_ALPHA_DAYLIGHT_FADE)),
            EditorialScrimStop(TOP_STOP_DAYLIGHT_END, Color.Transparent)
        )
    }

    /**
     * Creates a vertical gradient [Brush] for the top atmospheric readability scrim.
     */
    fun topScrimBrush(
        darkTheme: Boolean,
        scrimTone: EditorialBackdropScrimTone,
        surfaceColor: Color
    ): Brush {
        val stops = topScrimStops(darkTheme, scrimTone, surfaceColor)
        return Brush.verticalGradient(colorStops = stops.map { it.fraction to it.color }.toTypedArray())
    }

    /**
     * Returns the bottom grounding scrim stops ensuring footer text legibility over foreground imagery.
     */
    fun bottomScrimStops(
        darkTheme: Boolean,
        surfaceColor: Color
    ): List<EditorialScrimStop> = listOf(
        EditorialScrimStop(BOTTOM_STOP_START, Color.Transparent),
        EditorialScrimStop(
            BOTTOM_STOP_MID,
            surfaceColor.copy(alpha = if (darkTheme) BOTTOM_ALPHA_MID_DARK else BOTTOM_ALPHA_MID_LIGHT)
        ),
        EditorialScrimStop(
            BOTTOM_STOP_END,
            surfaceColor.copy(alpha = if (darkTheme) BOTTOM_ALPHA_END_DARK else BOTTOM_ALPHA_END_LIGHT)
        )
    )

    /**
     * Creates a vertical gradient [Brush] for the bottom footer grounding scrim.
     */
    fun bottomScrimBrush(
        darkTheme: Boolean,
        surfaceColor: Color
    ): Brush {
        val stops = bottomScrimStops(darkTheme, surfaceColor)
        return Brush.verticalGradient(colorStops = stops.map { it.fraction to it.color }.toTypedArray())
    }

    /**
     * Creates a subtle vertical specular ghost-border [Brush] for [GlassmorphicSheet].
     */
    fun sheetBorderBrush(
        darkTheme: Boolean,
        outlineVariantColor: Color
    ): Brush {
        val topAlpha = if (darkTheme) SHEET_BORDER_TOP_ALPHA_DARK else SHEET_BORDER_TOP_ALPHA_LIGHT
        val bottomAlpha = if (darkTheme) SHEET_BORDER_BOTTOM_ALPHA_DARK else SHEET_BORDER_BOTTOM_ALPHA_LIGHT
        return Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = topAlpha),
                outlineVariantColor.copy(alpha = bottomAlpha)
            )
        )
    }

    /**
     * Resolves the translucent fallback container color used when `hazeState` is unavailable.
     */
    fun glassFallbackContainerColor(
        darkTheme: Boolean,
        surfaceColor: Color,
        darkContainerColor: Color
    ): Color = if (darkTheme) {
        darkContainerColor.copy(alpha = GLASS_FALLBACK_ALPHA_DARK)
    } else {
        surfaceColor.copy(alpha = GLASS_FALLBACK_ALPHA_LIGHT)
    }

    /**
     * Returns the neutral hairline border alpha for the frosted circular back button in [EditorialTopBar].
     */
    fun backButtonBorderAlpha(darkTheme: Boolean): Float =
        if (darkTheme) BACK_BUTTON_BORDER_ALPHA_DARK else BACK_BUTTON_BORDER_ALPHA_LIGHT

    /**
     * Resolves the icon tint for the circular back button in [EditorialTopBar] across enabled/disabled states.
     */
    fun backButtonIconTint(
        enabled: Boolean,
        onSurfaceColor: Color
    ): Color = if (enabled) {
        onSurfaceColor
    } else {
        onSurfaceColor.copy(alpha = BACK_BUTTON_DISABLED_CONTENT_ALPHA)
    }
}
