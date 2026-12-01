package es.pedrazamiguez.splittrip.features.settings.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing

private val LEADING_SLOT_SIZE = 40.dp
private val LEADING_TEXT_SLOT_MIN_WIDTH = 48.dp
private val LEADING_ICON_SIZE = 22.dp
private const val COMPACT_BADGE_LENGTH_THRESHOLD = 3
private val COMPACT_BADGE_LETTER_SPACING = 0.sp

@Composable
internal fun SettingsSelectionLeadingBadge(
    leadingIcon: ImageVector?,
    leadingBadgeText: String?,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val badgeModifier = if (leadingIcon != null) {
        modifier
            .size(LEADING_SLOT_SIZE)
            .clip(MaterialTheme.shapes.medium)
            .background(containerColor)
    } else {
        modifier
            .defaultMinSize(minWidth = LEADING_TEXT_SLOT_MIN_WIDTH, minHeight = LEADING_SLOT_SIZE)
            .clip(MaterialTheme.shapes.medium)
            .background(containerColor)
            .padding(horizontal = MaterialTheme.spacing.ExtraSmall)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = badgeModifier
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(LEADING_ICON_SIZE)
            )
        } else if (!leadingBadgeText.isNullOrBlank()) {
            val badgeStyle = if (leadingBadgeText.length >= COMPACT_BADGE_LENGTH_THRESHOLD) {
                MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = COMPACT_BADGE_LETTER_SPACING
                )
            } else {
                MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = leadingBadgeText,
                style = badgeStyle,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
        }
    }
}
