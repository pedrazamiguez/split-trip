package es.pedrazamiguez.splittrip.screens

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.text.input.ImeAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripTheme
import es.pedrazamiguez.splittrip.features.group.R
import es.pedrazamiguez.splittrip.features.group.presentation.component.step.GroupInfoStep
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.event.CreateEditGroupUiEvent
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state.CreateEditGroupUiState
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GroupInfoStepTest {

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun givenBlankGroupNameInitially_thenRequiredIndicatorHelperAndOptionalDescriptionAreDisplayed() {
        composeRule.setContent {
            SplitTripTheme {
                GroupInfoStep(
                    uiState = CreateEditGroupUiState(groupName = "", isNameValid = true),
                    onEvent = {}
                )
            }
        }

        val nameLabel = "${context.getString(R.string.group_field_name)} *"
        val nameHelper = context.getString(DesignSystemR.string.field_required_helper)
        val nameRequired = context.getString(R.string.group_field_name_required)
        val descriptionLabel = context.getString(R.string.group_field_description)

        composeRule.onNodeWithText(nameLabel).assertIsDisplayed()
        composeRule.onNodeWithText(nameHelper).assertIsDisplayed()
        composeRule.onNodeWithText(descriptionLabel).assertIsDisplayed()
        composeRule.onNodeWithText(nameRequired).assertDoesNotExist()
    }

    @Test
    fun givenInvalidGroupName_thenInlineValidationErrorIsDisplayed() {
        composeRule.setContent {
            SplitTripTheme {
                GroupInfoStep(
                    uiState = CreateEditGroupUiState(groupName = "", isNameValid = false),
                    onEvent = {}
                )
            }
        }

        val nameHelper = context.getString(DesignSystemR.string.field_required_helper)
        val nameRequired = context.getString(R.string.group_field_name_required)

        composeRule.onNodeWithText(nameRequired).assertIsDisplayed()
        composeRule.onNodeWithText(nameHelper).assertDoesNotExist()
    }

    @Test
    fun givenBlankGroupName_whenImeDoneOnDescription_thenDoesNotInvokeOnImeNextAndEmitsNextStep() {
        var imeNextCalled = false
        val events = mutableListOf<CreateEditGroupUiEvent>()

        composeRule.setContent {
            SplitTripTheme {
                GroupInfoStep(
                    uiState = CreateEditGroupUiState(groupName = "", isNameValid = true),
                    onEvent = { events.add(it) },
                    onImeNext = { imeNextCalled = true }
                )
            }
        }

        val descriptionLabel = context.getString(R.string.group_field_description)

        composeRule.onNodeWithContentDescription(descriptionLabel)
            .assert(hasImeAction(ImeAction.Done))
            .performImeAction()

        Assert.assertFalse(imeNextCalled)
        Assert.assertEquals(listOf(CreateEditGroupUiEvent.NextStep), events)
    }

    @Test
    fun givenValidGroupName_whenImeDoneOnDescription_thenInvokesOnImeNext() {
        var imeNextCalled = false

        composeRule.setContent {
            SplitTripTheme {
                GroupInfoStep(
                    uiState = CreateEditGroupUiState(groupName = "Tokyo Trip", isNameValid = true),
                    onEvent = {},
                    onImeNext = { imeNextCalled = true }
                )
            }
        }

        val descriptionLabel = context.getString(R.string.group_field_description)

        composeRule.onNodeWithContentDescription(descriptionLabel)
            .performImeAction()

        Assert.assertTrue(imeNextCalled)
    }
}
