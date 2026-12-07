package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Named gradient stop pairing a normalized vertical [fraction] (`0f..1f`) with a resolved [color].
 */
@Immutable
data class EditorialScrimStop(
    val fraction: Float,
    val color: Color
)
