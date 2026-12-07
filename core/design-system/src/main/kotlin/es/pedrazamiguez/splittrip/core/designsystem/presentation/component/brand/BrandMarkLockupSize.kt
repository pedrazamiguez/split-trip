package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Typography and icon scale variants for [BrandMarkLockup].
 */
enum class BrandMarkLockupSize(
    val iconSize: Dp,
    val fontSize: TextUnit,
    val lineHeight: TextUnit,
    val letterSpacing: TextUnit
) {
    DEFAULT(
        iconSize = 28.dp,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.48).sp
    ),
    COMPACT(
        iconSize = 22.dp,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.40).sp
    )
}
