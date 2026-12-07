package es.pedrazamiguez.splittrip.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripTheme
import es.pedrazamiguez.splittrip.features.authentication.R
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.RegisterUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.RegisterUiState
import es.pedrazamiguez.splittrip.features.authentication.presentation.screen.RegisterScreen
import es.pedrazamiguez.splittrip.helpers.ScreenshotRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke tests for [RegisterScreen].
 *
 * Verifies the stateless Screen composable renders correctly with
 * different [RegisterUiState] configurations. No ViewModel or
 * Koin dependencies needed — pure data in, UI out.
 */
@RunWith(AndroidJUnit4::class)
class RegisterScreenTest {

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @get:Rule(order = 2)
    val screenshotRule = ScreenshotRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rendersRegisterForm_inDefaultState() {
        val appName = context.getString(DesignSystemR.string.app_name)
        val backCd = context.getString(DesignSystemR.string.content_description_back)
        val title = context.getString(R.string.register_title)
        val subtitle = context.getString(R.string.register_subtitle)
        val displayNameLabel = context.getString(R.string.register_display_name_label)
        val emailLabel = context.getString(R.string.login_email_label)
        val passwordLabel = context.getString(R.string.login_password_label)
        val confirmPasswordLabel = context.getString(R.string.register_confirm_password_label)
        val submitButton = context.getString(R.string.register_submit_button)
        val alreadyMember = context.getString(R.string.register_already_member)
        val signInLink = context.getString(R.string.register_sign_in_link)

        composeRule.setContent {
            SplitTripTheme {
                RegisterScreen(uiState = RegisterUiState())
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(appName).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(backCd).assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText(title).assertIsDisplayed()
        composeRule.onNodeWithText(subtitle).assertIsDisplayed()
        composeRule.onNodeWithText(displayNameLabel).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(emailLabel).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(passwordLabel).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(confirmPasswordLabel).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(submitButton).performScrollTo().assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText(alreadyMember).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(signInLink).performScrollTo().assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun disablesControlsAndBackButton_whenLoading() {
        val backCd = context.getString(DesignSystemR.string.content_description_back)
        val displayNameLabel = context.getString(R.string.register_display_name_label)
        val emailLabel = context.getString(R.string.login_email_label)
        val passwordLabel = context.getString(R.string.login_password_label)
        val confirmPasswordLabel = context.getString(R.string.register_confirm_password_label)
        val submitButton = context.getString(R.string.register_submit_button)
        val signInLink = context.getString(R.string.register_sign_in_link)

        composeRule.setContent {
            SplitTripTheme {
                RegisterScreen(uiState = RegisterUiState(isLoading = true))
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(backCd).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(displayNameLabel).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(emailLabel).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(passwordLabel).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(confirmPasswordLabel).assertIsNotEnabled()
        composeRule.onNodeWithText(signInLink).performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText(submitButton).assertDoesNotExist()
    }

    @Test
    fun showsErrorBanner_whenErrorIsPresent() {
        val errorMessage = "Passwords do not match."

        composeRule.setContent {
            SplitTripTheme {
                RegisterScreen(
                    uiState = RegisterUiState(
                        error = UiText.DynamicString(errorMessage)
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(errorMessage).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun invokesCallbacksAndDispatchesSubmit_whenActionsClicked() {
        val backCd = context.getString(DesignSystemR.string.content_description_back)
        val signInLink = context.getString(R.string.register_sign_in_link)
        val submitButton = context.getString(R.string.register_submit_button)
        var backClicked = false
        var loginClicked = false
        val events = mutableListOf<RegisterUiEvent>()

        composeRule.setContent {
            SplitTripTheme {
                RegisterScreen(
                    uiState = RegisterUiState(),
                    onEvent = { events.add(it) },
                    onLoginClick = { loginClicked = true },
                    onBackClick = { backClicked = true }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(backCd).performClick()
        assertTrue(backClicked)

        composeRule.onNodeWithText(submitButton).performScrollTo().performClick()
        assertEquals(listOf(RegisterUiEvent.SubmitSignUp), events)

        composeRule.onNodeWithText(signInLink).performScrollTo().performClick()
        assertTrue(loginClicked)
    }

    @Test
    fun togglesPasswordVisibility_onPasswordFields() {
        val showPasswordCd = context.getString(DesignSystemR.string.content_description_show_password)
        val hidePasswordCd = context.getString(DesignSystemR.string.content_description_hide_password)

        composeRule.setContent {
            SplitTripTheme {
                RegisterScreen(
                    uiState = RegisterUiState(
                        password = "Secret123!",
                        confirmPassword = "Secret123!"
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onAllNodesWithContentDescription(showPasswordCd).assertCountEquals(2)
        composeRule.onAllNodesWithContentDescription(showPasswordCd)[0]
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        composeRule.onAllNodesWithContentDescription(hidePasswordCd).assertCountEquals(1)
        composeRule.onAllNodesWithContentDescription(showPasswordCd).assertCountEquals(1)

        composeRule.onAllNodesWithContentDescription(showPasswordCd)[0]
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        composeRule.onAllNodesWithContentDescription(hidePasswordCd).assertCountEquals(2)
    }
}
