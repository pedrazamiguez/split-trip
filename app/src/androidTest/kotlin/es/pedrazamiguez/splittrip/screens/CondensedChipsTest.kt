package es.pedrazamiguez.splittrip.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripTheme
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Check
import es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips.CONDENSED_CHIPS_MORE_CHIP_TAG
import es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips.CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX
import es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips.CONDENSED_CHIPS_OVERFLOW_SHEET_TAG
import es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips.CondensedChips
import es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips.CondensedChipsOverflowBottomSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI and semantics tests for [CondensedChips] and [CondensedChipsOverflowBottomSheet].
 */
@RunWith(AndroidJUnit4::class)
class CondensedChipsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private data class ChipOption(
        val id: String,
        val label: String,
        val icon: ImageVector? = null
    )

    private val fiveOptions = listOf(
        ChipOption("a", "Alpha"),
        ChipOption("b", "Beta"),
        ChipOption("c", "Gamma"),
        ChipOption("d", "Delta"),
        ChipOption("e", "Epsilon")
    )

    @Test
    fun tappingMoreChip_opensOverflowBottomSheetWithTitleAndOverflowItems() {
        composeRule.setContent {
            SplitTripTheme {
                CondensedChips(
                    items = fiveOptions,
                    selectedId = "a",
                    onItemSelected = {},
                    itemId = { it.id },
                    itemLabel = { it.label },
                    visibleCount = 3,
                    overflowTitle = "More categories"
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_SHEET_TAG).assertDoesNotExist()

        composeRule.onNodeWithTag(CONDENSED_CHIPS_MORE_CHIP_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_SHEET_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("More categories").assertIsDisplayed()
        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX + "d").assertIsDisplayed()
        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX + "e").assertIsDisplayed()
        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX + "a").assertDoesNotExist()
        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX + "b").assertDoesNotExist()
        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX + "c").assertDoesNotExist()
    }

    @Test
    fun selectingOverflowItem_hidesSheetInvokesCallbackAndPromotesItemToVisibleRow() {
        val selectedCalls = mutableListOf<String>()

        composeRule.setContent {
            SplitTripTheme {
                var selectedId by remember { mutableStateOf<String?>("a") }
                CondensedChips(
                    items = fiveOptions,
                    selectedId = selectedId,
                    onItemSelected = { id ->
                        selectedCalls.add(id)
                        selectedId = id
                    },
                    itemId = { it.id },
                    itemLabel = { it.label },
                    visibleCount = 3
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CONDENSED_CHIPS_MORE_CHIP_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX + "e").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("e"), selectedCalls)
        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_SHEET_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Epsilon").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText("Gamma").assertDoesNotExist()
    }

    @Test
    fun dismissingOverflowSheet_closesSheetWithoutAlteringSelection() {
        val selectedCalls = mutableListOf<String>()

        composeRule.setContent {
            SplitTripTheme {
                CondensedChips(
                    items = fiveOptions,
                    selectedId = "a",
                    onItemSelected = selectedCalls::add,
                    itemId = { it.id },
                    itemLabel = { it.label },
                    visibleCount = 3
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CONDENSED_CHIPS_MORE_CHIP_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_SHEET_TAG).performTouchInput {
            swipeDown()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_SHEET_TAG).assertDoesNotExist()
        assertTrue(selectedCalls.isEmpty())
        composeRule.onNodeWithText("Alpha").assertIsDisplayed().assertIsSelected()
    }

    @Test
    fun overflowBottomSheet_rendersSelectedRowWithRadioSemanticsAndLeadingIcon() {
        val overflowItems = listOf(
            ChipOption("d", "Delta", TablerIcons.Outline.Check),
            ChipOption("e", "Epsilon", TablerIcons.Outline.Check)
        )

        composeRule.setContent {
            SplitTripTheme {
                CondensedChipsOverflowBottomSheet(
                    items = overflowItems,
                    selectedId = "d",
                    title = "More options",
                    onItemSelected = {},
                    onDismiss = {},
                    itemId = { it.id },
                    itemLabel = { it.label },
                    itemIcon = { it.icon }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX + "d")
            .assertIsDisplayed()
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))

        composeRule.onNodeWithTag(CONDENSED_CHIPS_OVERFLOW_ITEM_TAG_PREFIX + "e")
            .assertIsDisplayed()
            .assertIsNotSelected()
    }

    @Test
    fun whenItemCountWithinVisibleCount_moreChipIsNotRendered() {
        composeRule.setContent {
            SplitTripTheme {
                CondensedChips(
                    items = fiveOptions.take(3),
                    selectedId = "a",
                    onItemSelected = {},
                    itemId = { it.id },
                    itemLabel = { it.label },
                    visibleCount = 3
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CONDENSED_CHIPS_MORE_CHIP_TAG).assertDoesNotExist()
    }
}
