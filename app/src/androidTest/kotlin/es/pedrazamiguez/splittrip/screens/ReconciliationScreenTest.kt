package es.pedrazamiguez.splittrip.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.foundation.SplitTripTheme
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.BRANDED_LOADING_SCREEN_TEST_TAG
import es.pedrazamiguez.splittrip.features.onboarding.R
import es.pedrazamiguez.splittrip.features.onboarding.presentation.screen.ReconciliationScreen
import es.pedrazamiguez.splittrip.features.onboarding.presentation.viewmodel.state.ReconciliationUiState
import es.pedrazamiguez.splittrip.helpers.ScreenshotRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke tests for [ReconciliationScreen].
 *
 * Verifies the stateless Screen composable renders both the migration prompt and
 * loading states, and dispatches the migrate click callback.
 */
@RunWith(AndroidJUnit4::class)
class ReconciliationScreenTest {

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @get:Rule(order = 2)
    val screenshotRule = ScreenshotRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rendersReconciliationScreen_waitingForYou_showsBrandTitleMessageAndMigrateButton() {
        val email = "traveler@example.com"
        val appName = context.getString(DesignSystemR.string.app_name)
        val title = context.getString(R.string.reconciliation_title)
        val message = context.getString(R.string.reconciliation_message, email)
        val migrateButtonText = context.getString(R.string.reconciliation_migrate_button)

        composeRule.setContent {
            SplitTripTheme {
                ReconciliationScreen(
                    uiState = ReconciliationUiState.WaitingForYou,
                    email = email,
                    onMigrateClick = {}
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(appName).assertIsDisplayed()
        composeRule.onNodeWithText(title).assertIsDisplayed()
        composeRule.onNodeWithText(message).assertIsDisplayed()
        composeRule.onNodeWithText(migrateButtonText).assertIsDisplayed()
    }

    @Test
    fun migrateButton_triggersOnMigrateClick() {
        val migrateButtonText = context.getString(R.string.reconciliation_migrate_button)
        var migrateClicked = false

        composeRule.setContent {
            SplitTripTheme {
                ReconciliationScreen(
                    uiState = ReconciliationUiState.WaitingForYou,
                    email = "traveler@example.com",
                    onMigrateClick = { migrateClicked = true }
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText(migrateButtonText).assertIsDisplayed()
        composeRule.onNodeWithText(migrateButtonText).performClick()
        composeRule.waitForIdle()

        assertTrue("Expected onMigrateClick callback to fire", migrateClicked)
    }

    @Test
    fun rendersReconciliationScreen_migrating_showsBrandedLoadingScreenAndHidesPrompt() {
        val migrateButtonText = context.getString(R.string.reconciliation_migrate_button)

        composeRule.setContent {
            SplitTripTheme {
                ReconciliationScreen(
                    uiState = ReconciliationUiState.Migrating,
                    email = "traveler@example.com",
                    onMigrateClick = {}
                )
            }
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithTag(BRANDED_LOADING_SCREEN_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(migrateButtonText).assertDoesNotExist()
    }
}
