package es.pedrazamiguez.splittrip.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripTheme
import es.pedrazamiguez.splittrip.features.authentication.R
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.ForgotPasswordUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.ForgotPasswordUiState
import es.pedrazamiguez.splittrip.features.authentication.presentation.screen.ForgotPasswordScreen
import es.pedrazamiguez.splittrip.helpers.ScreenshotRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke tests for [ForgotPasswordScreen].
 *
 * Verifies the stateless Screen composable renders correctly with
 * different [ForgotPasswordUiState] configurations. No ViewModel or
 * Koin dependencies needed — pure data in, UI out.
 */
@RunWith(AndroidJUnit4::class)
class ForgotPasswordScreenTest {

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @get:Rule(order = 2)
    val screenshotRule = ScreenshotRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rendersForgotPasswordForm_inDefaultState() {
        val appName = context.getString(DesignSystemR.string.app_name)
        val backCd = context.getString(DesignSystemR.string.content_description_back)
        val title = context.getString(R.string.forgot_password_title)
        val subtitle = context.getString(R.string.forgot_password_subtitle)
        val emailLabel = context.getString(R.string.forgot_password_email_label)
        val submitButton = context.getString(R.string.forgot_password_button)

        composeRule.setContent {
            SplitTripTheme {
                ForgotPasswordScreen(uiState = ForgotPasswordUiState())
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(appName).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(backCd).assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText(title).assertIsDisplayed()
        composeRule.onNodeWithText(subtitle).assertIsDisplayed()
        composeRule.onNodeWithText(emailLabel).assertIsDisplayed()
        composeRule.onNodeWithText(submitButton).assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun disablesBackButtonAndEmailField_whenLoading() {
        val backCd = context.getString(DesignSystemR.string.content_description_back)
        val emailLabel = context.getString(R.string.forgot_password_email_label)
        val submitButton = context.getString(R.string.forgot_password_button)

        composeRule.setContent {
            SplitTripTheme {
                ForgotPasswordScreen(
                    uiState = ForgotPasswordUiState(
                        email = "user@example.com",
                        isLoading = true
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(backCd).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(emailLabel).assertIsNotEnabled()
        composeRule.onNodeWithText(submitButton).assertDoesNotExist()
    }

    @Test
    fun showsEmailError_whenEmailErrorIsPresent() {
        val emailErrorMessage = "Invalid email"

        composeRule.setContent {
            SplitTripTheme {
                ForgotPasswordScreen(
                    uiState = ForgotPasswordUiState(
                        emailError = UiText.DynamicString(emailErrorMessage)
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(emailErrorMessage).assertIsDisplayed()
    }

    @Test
    fun showsGeneralErrorBanner_whenGeneralErrorIsPresent() {
        val generalErrorMessage = "Network error"

        composeRule.setContent {
            SplitTripTheme {
                ForgotPasswordScreen(
                    uiState = ForgotPasswordUiState(
                        generalError = UiText.DynamicString(generalErrorMessage)
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(generalErrorMessage).assertIsDisplayed()
    }

    @Test
    fun dispatchesBackAndSubmitEvents_whenButtonsClicked() {
        val backCd = context.getString(DesignSystemR.string.content_description_back)
        val submitButton = context.getString(R.string.forgot_password_button)
        val events = mutableListOf<ForgotPasswordUiEvent>()

        composeRule.setContent {
            SplitTripTheme {
                ForgotPasswordScreen(
                    uiState = ForgotPasswordUiState(),
                    onEvent = { events.add(it) }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(backCd).performClick()
        composeRule.onNodeWithText(submitButton).performClick()

        assertEquals(
            listOf(
                ForgotPasswordUiEvent.BackClicked,
                ForgotPasswordUiEvent.Submit
            ),
            events
        )
    }
}
