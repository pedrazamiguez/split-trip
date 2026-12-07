package es.pedrazamiguez.splittrip.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripTheme
import es.pedrazamiguez.splittrip.features.onboarding.R
import es.pedrazamiguez.splittrip.features.onboarding.presentation.model.OnboardingStep
import es.pedrazamiguez.splittrip.features.onboarding.presentation.screen.OnboardingScreen
import es.pedrazamiguez.splittrip.features.onboarding.presentation.viewmodel.state.OnboardingUiState
import es.pedrazamiguez.splittrip.helpers.ScreenshotRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke tests for [OnboardingScreen].
 *
 * Verifies that the tutorial stepper renders steps, controls, and triggers callbacks.
 */
@RunWith(AndroidJUnit4::class)
class OnboardingScreenTest {

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @get:Rule(order = 2)
    val screenshotRule = ScreenshotRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rendersOnboardingScreen_firstStep_showsNextAndSkipButtons() {
        val appName = context.getString(DesignSystemR.string.app_name)
        val firstStepTitle = context.getString(R.string.onboarding_step_trips_title)
        val firstStepDescription = context.getString(R.string.onboarding_step_trips_description)
        val nextButtonText = context.getString(R.string.onboarding_next_button)
        val skipButtonText = context.getString(R.string.onboarding_skip_button)

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.TRIPS_AND_GROUPS
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(appName).assertIsDisplayed()
        composeRule.onNodeWithText(firstStepTitle).assertIsDisplayed()
        composeRule.onNodeWithText(firstStepDescription).assertIsDisplayed()
        composeRule.onNodeWithText(nextButtonText).assertIsDisplayed()
        composeRule.onNodeWithText(skipButtonText).assertIsDisplayed()
    }

    @Test
    fun rendersOnboardingScreen_smartSplittingStep_displaysQuickAndCustomSplitCopy() {
        val stepTitle = context.getString(R.string.onboarding_step_split_title)
        val stepDescription = context.getString(R.string.onboarding_step_split_description)

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.SMART_SPLITTING
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(stepTitle).assertIsDisplayed()
        composeRule.onNodeWithText(stepDescription).assertIsDisplayed()
    }

    @Test
    fun rendersOnboardingScreen_cashAndPocketStep_displaysYourMoneyAndPocketContrast() {
        val stepTitle = context.getString(R.string.onboarding_step_cash_title)
        val stepDescription = context.getString(R.string.onboarding_step_cash_description)

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.CASH_AND_POCKET
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(stepTitle).assertIsDisplayed()
        composeRule.onNodeWithText(stepDescription).assertIsDisplayed()
    }

    @Test
    fun rendersOnboardingScreen_lastStep_showsCompleteButton() {
        val completeButtonText = context.getString(R.string.onboarding_complete_button)
        val backButtonText = context.getString(R.string.onboarding_back_button)
        val skipButtonText = context.getString(R.string.onboarding_skip_button)
        val lastStepTitle = context.getString(R.string.onboarding_step_settle_title)
        val lastStepDescription = context.getString(R.string.onboarding_step_settle_description)

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.CONSENSUS_AND_SETTLEMENT
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(lastStepTitle).assertIsDisplayed()
        composeRule.onNodeWithText(lastStepDescription).assertIsDisplayed()
        composeRule.onNodeWithText(completeButtonText).assertIsDisplayed()
        composeRule.onNodeWithText(backButtonText).assertIsDisplayed()
        composeRule.onNodeWithText(skipButtonText).assertDoesNotExist()
    }

    @Test
    fun navigationButtons_onIntermediateStep_invokeNextAndPreviousCallbacks() {
        val backButtonText = context.getString(R.string.onboarding_back_button)
        val nextButtonText = context.getString(R.string.onboarding_next_button)
        var wentBack = false
        var wentNext = false

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.SMART_SPLITTING
                    ),
                    onPreviousClick = { wentBack = true },
                    onNextClick = { wentNext = true }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(backButtonText).assertIsDisplayed()
        composeRule.onNodeWithText(nextButtonText).assertIsDisplayed()
        composeRule.onNodeWithText(backButtonText).performClick()
        composeRule.onNodeWithText(nextButtonText).performClick()
        composeRule.waitForIdle()

        assertTrue("Expected onPreviousClick callback to fire", wentBack)
        assertTrue("Expected onNextClick callback to fire", wentNext)
    }

    @Test
    fun completeButton_isClickable() {
        val completeButtonText = context.getString(R.string.onboarding_complete_button)
        var wasCompleted = false

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.CONSENSUS_AND_SETTLEMENT
                    ),
                    onCompleteClick = { wasCompleted = true }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(completeButtonText).assertIsDisplayed()
        composeRule.onNodeWithText(completeButtonText).performClick()
        composeRule.waitForIdle()

        assertTrue("Expected onCompleteClick callback to fire", wasCompleted)
    }

    @Test
    fun skipButton_isClickable() {
        val skipButtonText = context.getString(R.string.onboarding_skip_button)
        var wasSkipped = false

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.TRIPS_AND_GROUPS
                    ),
                    onSkipClick = { wasSkipped = true }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(skipButtonText).assertIsDisplayed()
        composeRule.onNodeWithText(skipButtonText).performClick()
        composeRule.waitForIdle()

        assertTrue("Expected onSkipClick callback to fire", wasSkipped)
    }

    @Test
    fun rendersOnboardingScreen_notificationStep_permissionNotGranted_showsEnableButton() {
        val stepTitle = context.getString(R.string.onboarding_step_notifications_title)
        val enableButtonText = context.getString(R.string.onboarding_enable_notifications_button)

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.REAL_TIME_NOTIFICATIONS,
                        hasNotificationPermission = false
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(stepTitle).assertIsDisplayed()
        composeRule.onNodeWithText(enableButtonText).assertIsDisplayed()
    }

    @Test
    fun rendersOnboardingScreen_notificationStep_permissionGranted_showsEnabledIndicator() {
        val stepTitle = context.getString(R.string.onboarding_step_notifications_title)
        val enabledIndicatorText = context.getString(R.string.onboarding_notifications_enabled)

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.REAL_TIME_NOTIFICATIONS,
                        hasNotificationPermission = true
                    )
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(stepTitle).assertIsDisplayed()
        composeRule.onNodeWithText(enabledIndicatorText).assertIsDisplayed()
    }

    @Test
    fun enableNotificationsButton_isClickable() {
        val enableButtonText = context.getString(R.string.onboarding_enable_notifications_button)
        var wasClicked = false

        composeRule.setContent {
            SplitTripTheme {
                OnboardingScreen(
                    uiState = OnboardingUiState(
                        currentStep = OnboardingStep.REAL_TIME_NOTIFICATIONS,
                        hasNotificationPermission = false
                    ),
                    onRequestNotificationPermissionClick = { wasClicked = true }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(enableButtonText).assertIsDisplayed()
        composeRule.onNodeWithText(enableButtonText).performClick()
        composeRule.waitForIdle()

        assertTrue("Expected onRequestNotificationPermissionClick callback to fire", wasClicked)
    }
}
