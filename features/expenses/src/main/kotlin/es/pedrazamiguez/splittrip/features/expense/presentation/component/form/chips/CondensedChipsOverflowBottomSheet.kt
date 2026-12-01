package es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.HorizonModalBottomSheet
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.rememberHorizonBottomSheetState
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SheetTitleText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Test tag applied to the [CondensedChipsOverflowBottomSheet] container. */
const val CONDENSED_CHIPS_OVERFLOW_SHEET_TAG = "condensed_chips_overflow_sheet"

/** Test tag prefix applied to each item row in [CondensedChipsOverflowBottomSheet]. */
const val CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX = "condensed_chips_overflow_item_"

/**
 * Modal bottom sheet displaying overflow items from [CondensedChips] with single-selection
 * radio semantics and animated dismissal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> CondensedChipsOverflowBottomSheet(
    items: List<T>,
    selectedId: String?,
    title: String,
    onItemSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    itemId: (T) -> String,
    itemLabel: (T) -> String,
    itemIcon: ((T) -> ImageVector?)? = null,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberHorizonBottomSheetState()
    val coroutineScope = rememberCoroutineScope()

    HorizonModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.testTag(CONDENSED_CHIPS_OVERFLOW_SHEET_TAG)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = MaterialTheme.spacing.ExtraLarge,
                    bottom = MaterialTheme.spacing.ExtraLarge
                )
        ) {
            SheetTitleText(
                text = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MaterialTheme.spacing.Large)
                    .padding(bottom = MaterialTheme.spacing.Default)
            )

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(
                    items = items,
                    key = { itemId(it) }
                ) { item ->
                    val id = itemId(item)
                    CondensedChipsOverflowItemRow(
                        label = itemLabel(item),
                        icon = itemIcon?.invoke(item),
                        isSelected = selectedId == id,
                        onClick = {
                            hideAndSelectOverflowItem(
                                coroutineScope = coroutineScope,
                                sheetState = sheetState,
                                itemId = id,
                                onItemSelected = onItemSelected,
                                onDismiss = onDismiss
                            )
                        },
                        modifier = Modifier.testTag(CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX + id)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private fun hideAndSelectOverflowItem(
    coroutineScope: CoroutineScope,
    sheetState: SheetState,
    itemId: String,
    onItemSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    coroutineScope.launch {
        sheetState.hide()
    }.invokeOnCompletion { cause ->
        if (cause == null) {
            onItemSelected(itemId)
            onDismiss()
        }
    }
}
