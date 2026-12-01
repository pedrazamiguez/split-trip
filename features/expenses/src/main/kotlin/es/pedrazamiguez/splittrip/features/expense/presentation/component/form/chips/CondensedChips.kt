package es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Dots
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportChip
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.component.category.filterChipLeadingIcon

/** Test tag applied to the "More" overflow trigger [PassportChip] in [CondensedChips]. */
const val CONDENSED_CHIPS_MORE_CHIP_TAG = "condensed_chips_more_chip"

/**
 * A reusable chip selector that shows the top [visibleCount] items as [PassportChip]s
 * and collapses the rest behind a "More" chip that opens a [CondensedChipsOverflowBottomSheet].
 *
 * If the currently selected item is in the overflow, it replaces the last visible
 * chip to ensure the selection is always visible.
 *
 * @param items All available items.
 * @param selectedId The ID of the currently selected item, or null.
 * @param onItemSelected Callback when an item is selected.
 * @param itemId Extracts the unique ID from an item.
 * @param itemLabel Extracts the display label from an item.
 * @param itemIcon Optional: extracts an [ImageVector] shown as a leading icon when unselected.
 *                 When the chip is selected the checkmark replaces it (M3 filter-chip convention).
 * @param visibleCount How many chips to show before collapsing into "More".
 * @param modifier Modifier for the FlowRow container.
 * @param overflowTitle Title displayed at the top of the overflow modal bottom sheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> CondensedChips(
    items: List<T>,
    selectedId: String?,
    onItemSelected: (String) -> Unit,
    itemId: (T) -> String,
    itemLabel: (T) -> String,
    itemIcon: ((T) -> ImageVector?)? = null,
    visibleCount: Int = 3,
    modifier: Modifier = Modifier,
    overflowTitle: String = stringResource(R.string.add_expense_chips_more_sheet_title)
) {
    if (items.isEmpty()) return

    val focusManager = LocalFocusManager.current
    var isSheetOpen by remember { mutableStateOf(false) }
    val (visibleItems, overflowItems) = partitionCondensedChipItems(items, selectedId, itemId, visibleCount)

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)
    ) {
        visibleItems.forEach { item ->
            val id = itemId(item)
            val isSelected = selectedId == id
            PassportChip(
                label = itemLabel(item),
                selected = isSelected,
                onClick = { onItemSelected(id) },
                leadingIcon = filterChipLeadingIcon(isSelected, itemIcon?.invoke(item))
            )
        }

        if (overflowItems.isNotEmpty()) {
            val anyOverflowSelected = selectedId != null && overflowItems.any { itemId(it) == selectedId }
            PassportChip(
                label = stringResource(R.string.add_expense_chips_more),
                selected = anyOverflowSelected,
                onClick = {
                    focusManager.clearFocus()
                    isSheetOpen = true
                },
                modifier = Modifier.testTag(CONDENSED_CHIPS_MORE_CHIP_TAG),
                trailingIcon = {
                    Icon(
                        imageVector = TablerIcons.Outline.Dots,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                    )
                }
            )
        }
    }

    if (isSheetOpen && overflowItems.isNotEmpty()) {
        CondensedChipsOverflowBottomSheet(
            items = overflowItems,
            selectedId = selectedId,
            title = overflowTitle,
            onItemSelected = onItemSelected,
            onDismiss = { isSheetOpen = false },
            itemId = itemId,
            itemLabel = itemLabel,
            itemIcon = itemIcon
        )
    }
}

/**
 * Partitions [items] into visible and overflow lists, promoting [selectedId] into the last
 * visible slot when it would otherwise fall into the overflow list.
 */
internal fun <T> partitionCondensedChipItems(
    items: List<T>,
    selectedId: String?,
    itemId: (T) -> String,
    visibleCount: Int
): CondensedChipsPartition<T> {
    if (items.size <= visibleCount) {
        return CondensedChipsPartition(visible = items, overflow = emptyList())
    }

    val baseVisible = items.take(visibleCount)
    val baseOverflow = items.drop(visibleCount)
    val selectedInOverflow = selectedId != null && baseOverflow.any { itemId(it) == selectedId }

    if (!selectedInOverflow) {
        return CondensedChipsPartition(visible = baseVisible, overflow = baseOverflow)
    }

    val selectedItem = baseOverflow.first { itemId(it) == selectedId }
    val visibleItems = baseVisible.dropLast(1) + selectedItem
    val overflowItems = baseVisible.takeLast(1) + baseOverflow.filter { itemId(it) != selectedId }
    return CondensedChipsPartition(visible = visibleItems, overflow = overflowItems)
}
