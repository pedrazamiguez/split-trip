package es.pedrazamiguez.splittrip.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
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
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiState
import es.pedrazamiguez.splittrip.features.authentication.presentation.screen.LoginScreen
import es.pedrazamiguez.splittrip.helpers.ScreenshotRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke tests for [LoginScreen].
 *
 * Verifies the stateless Screen composable renders correctly with
 * different [AuthenticationUiState] configurations. No ViewModel or
 * Koin dependencies needed — pure data in, UI out.
 */
@RunWith(AndroidJUnit4::class)
class LoginScreenTest {

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @get:Rule(order = 2)
    val screenshotRule = ScreenshotRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    // ═════════════════════════════════════════════════════════════════════
    //  Default idle state
    // ═════════════════════════════════════════════════════════════════════

    @Test
    fun rendersLoginForm_inDefaultState() {
        val editorialHeadline = context.getString(R.string.login_editorial_headline)
        val sheetTitle = context.getString(R.string.login_sheet_title)
        val hideEmailForm = context.getString(R.string.login_hide_email_form)
        val emailLabel = context.getString(R.string.login_email_label)
        val passwordLabel = context.getString(R.string.login_password_label)
        val googleButton = context.getString(R.string.login_google_button)
        val emailDisclosureButton = context.getString(R.string.login_continue_with_email)
        val guestButton = context.getString(R.string.login_guest_button)
        val startJourney = context.getString(R.string.login_start_journey)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(uiState = AuthenticationUiState())
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(editorialHeadline).assertIsDisplayed()
        composeRule.onNodeWithText(sheetTitle).assertIsDisplayed()
        composeRule.onNodeWithText(googleButton).assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText(emailDisclosureButton).assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText(guestButton).assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText(startJourney).assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText(hideEmailForm).assertDoesNotExist()
        composeRule.onNodeWithText(emailLabel).assertDoesNotExist()
        composeRule.onNodeWithText(passwordLabel).assertDoesNotExist()
    }

    // ═════════════════════════════════════════════════════════════════════
    //  Email form expanded state
    // ═════════════════════════════════════════════════════════════════════

    @Test
    fun rendersLoginForm_whenEmailExpanded() {
        val emailSectionLabel = context.getString(R.string.login_email_section_label)
        val hideEmailForm = context.getString(R.string.login_hide_email_form)
        val emailDisclosureButton = context.getString(R.string.login_continue_with_email)
        val emailLabel = context.getString(R.string.login_email_label)
        val passwordLabel = context.getString(R.string.login_password_label)
        val loginButton = context.getString(R.string.login_button)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(
                    uiState = AuthenticationUiState(isEmailFormExpanded = true)
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(emailSectionLabel).assertIsDisplayed()
        composeRule.onNodeWithText(hideEmailForm).assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText(emailDisclosureButton).assertDoesNotExist()
        composeRule.onNodeWithText(emailLabel).assertIsDisplayed()
        composeRule.onNodeWithText(passwordLabel).assertIsDisplayed()
        composeRule.onNodeWithText(loginButton).assertIsDisplayed().assertIsEnabled()
    }

    // ═════════════════════════════════════════════════════════════════════
    //  Loading state disables controls
    // ═════════════════════════════════════════════════════════════════════

    @Test
    fun disablesControls_whenLoading() {
        val emailLabel = context.getString(R.string.login_email_label)
        val passwordLabel = context.getString(R.string.login_password_label)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(
                    uiState = AuthenticationUiState(
                        isEmailFormExpanded = true,
                        isLoading = true
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(emailLabel).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(passwordLabel).assertIsNotEnabled()
    }

    // ═════════════════════════════════════════════════════════════════════
    //  Error state shows error message
    // ═════════════════════════════════════════════════════════════════════

    @Test
    fun showsErrorMessage_whenErrorIsPresent() {
        val errorMessage = "Test error message"

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(
                    uiState = AuthenticationUiState(
                        error = UiText.DynamicString(errorMessage)
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(errorMessage).assertIsDisplayed()
    }

    // ═════════════════════════════════════════════════════════════════════
    //  Google sign-in hidden when unavailable
    // ═════════════════════════════════════════════════════════════════════

    @Test
    fun hidesGoogleSignIn_whenNotAvailable() {
        val googleButton = context.getString(R.string.login_google_button)
        val emailDisclosureButton = context.getString(R.string.login_continue_with_email)
        val hideEmailForm = context.getString(R.string.login_hide_email_form)
        val emailLabel = context.getString(R.string.login_email_label)
        val passwordLabel = context.getString(R.string.login_password_label)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(
                    uiState = AuthenticationUiState(),
                    isGoogleSignInAvailable = false
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(googleButton).assertDoesNotExist()
        composeRule.onNodeWithText(emailDisclosureButton).assertDoesNotExist()
        composeRule.onNodeWithText(hideEmailForm).assertDoesNotExist()
        composeRule.onNodeWithText(emailLabel).assertIsDisplayed()
        composeRule.onNodeWithText(passwordLabel).assertIsDisplayed()
    }

    // ═════════════════════════════════════════════════════════════════════
    //  Brand wordmark & welcome subtitle
    // ═════════════════════════════════════════════════════════════════════

    @Test
    fun rendersBrandWordmarkAndWelcomeSubtitle_inDefaultState() {
        val appName = context.getString(DesignSystemR.string.app_name)
        val editorialHeadline = context.getString(R.string.login_editorial_headline)
        val sheetTitle = context.getString(R.string.login_sheet_title)
        val welcomeSubtitle = context.getString(R.string.login_welcome)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(uiState = AuthenticationUiState())
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(appName).assertIsDisplayed()
        composeRule.onNodeWithText(editorialHeadline).assertIsDisplayed()
        composeRule.onNodeWithText(sheetTitle).assertIsDisplayed()
        composeRule.onNodeWithText(welcomeSubtitle).assertIsDisplayed()
    }

    // ═════════════════════════════════════════════════════════════════════
    //  Password visibility toggle
    // ═════════════════════════════════════════════════════════════════════

    @Test
    fun togglesPasswordVisibility_whenEyeIconClicked() {
        val showPasswordCd = context.getString(DesignSystemR.string.content_description_show_password)
        val hidePasswordCd = context.getString(DesignSystemR.string.content_description_hide_password)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(
                    uiState = AuthenticationUiState(
                        isEmailFormExpanded = true,
                        password = "Secret123!"
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(showPasswordCd)
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        composeRule.onNodeWithContentDescription(hidePasswordCd)
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithContentDescription(showPasswordCd).assertIsDisplayed()
    }

    @Test
    fun disablesPasswordVisibilityToggle_whenLoading() {
        val showPasswordCd = context.getString(DesignSystemR.string.content_description_show_password)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(
                    uiState = AuthenticationUiState(
                        isEmailFormExpanded = true,
                        isLoading = true
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(showPasswordCd).assertIsNotEnabled()
    }

    // ═════════════════════════════════════════════════════════════════════
    //  Guest button loading & interaction
    // ═════════════════════════════════════════════════════════════════════

    @Test
    fun hidesGuestLabelAndDisablesOtherActions_whenGuestLoading() {
        val guestButton = context.getString(R.string.login_guest_button)
        val googleButton = context.getString(R.string.login_google_button)
        val emailDisclosureButton = context.getString(R.string.login_continue_with_email)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(uiState = AuthenticationUiState(isGuestLoading = true))
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(guestButton).assertDoesNotExist()
        composeRule.onNodeWithText(googleButton).assertIsNotEnabled()
        composeRule.onNodeWithText(emailDisclosureButton).assertIsNotEnabled()
    }

    @Test
    fun invokesContinueAsGuestCallback_whenGuestButtonClicked() {
        val guestButton = context.getString(R.string.login_guest_button)
        var guestClicked = false

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(
                    uiState = AuthenticationUiState(),
                    onContinueAsGuestClick = { guestClicked = true }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(guestButton).performClick()

        assertTrue(guestClicked)
    }

    // ═════════════════════════════════════════════════════════════════════
    //  Email disclosure toggle & footer separation
    // ═════════════════════════════════════════════════════════════════════

    @Test
    fun dispatchesToggleEmailForm_whenContinueWithEmailClicked() {
        val emailDisclosureButton = context.getString(R.string.login_continue_with_email)
        val events = mutableListOf<AuthenticationUiEvent>()

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(
                    uiState = AuthenticationUiState(),
                    onEvent = { events.add(it) }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(emailDisclosureButton).performClick()

        assertEquals(listOf(AuthenticationUiEvent.ToggleEmailForm), events)
    }

    @Test
    fun dispatchesToggleEmailForm_whenHideEmailFormClicked() {
        val hideEmailForm = context.getString(R.string.login_hide_email_form)
        val events = mutableListOf<AuthenticationUiEvent>()

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(
                    uiState = AuthenticationUiState(isEmailFormExpanded = true),
                    onEvent = { events.add(it) }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(hideEmailForm).performClick()

        assertEquals(listOf(AuthenticationUiEvent.ToggleEmailForm), events)
    }

    @Test
    fun separatesGuestActionFromCreateAccountFooter_inDefaultState() {
        val guestButton = context.getString(R.string.login_guest_button)
        val startJourney = context.getString(R.string.login_start_journey)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(uiState = AuthenticationUiState())
            }
        }

        composeRule.waitForIdle()

        val guestBounds = composeRule.onNodeWithText(guestButton).getUnclippedBoundsInRoot()
        val createAccountBounds = composeRule.onNodeWithText(startJourney).getUnclippedBoundsInRoot()

        assertTrue(createAccountBounds.top > guestBounds.bottom)
    }

    @Test
    fun disablesCreateAccountFooter_whenLoading() {
        val startJourney = context.getString(R.string.login_start_journey)

        composeRule.setContent {
            SplitTripTheme {
                LoginScreen(uiState = AuthenticationUiState(isGoogleLoading = true))
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(startJourney).assertIsNotEnabled()
    }
}
