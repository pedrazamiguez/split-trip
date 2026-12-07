package es.pedrazamiguez.splittrip.features.onboarding.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import es.pedrazamiguez.splittrip.core.designsystem.navigation.DoubleTapBackToExitHandler
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdropScaffold
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialSheetPlacement
import es.pedrazamiguez.splittrip.features.onboarding.presentation.component.OnboardingContent
import es.pedrazamiguez.splittrip.features.onboarding.presentation.component.OnboardingTopHeader
import es.pedrazamiguez.splittrip.features.onboarding.presentation.viewmodel.state.OnboardingUiState

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState = OnboardingUiState(),
    onNextClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onSkipClick: () -> Unit = {},
    onCompleteClick: () -> Unit = {},
    onRequestNotificationPermissionClick: () -> Unit = {},
    doubleTapBackHandler: DoubleTapBackToExitHandler = remember { DoubleTapBackToExitHandler() },
    modifier: Modifier = Modifier
) {
    val activity = LocalActivity.current

    EditorialBackdropScaffold(
        backdrop = uiState.currentStep.backdrop,
        modifier = modifier,
        topBar = {
            OnboardingTopHeader(
                isLastStep = uiState.isLastStep,
                onSkipClick = onSkipClick
            )
        },
        headline = null,
        sheetPlacement = EditorialSheetPlacement.BOTTOM_ANCHORED
    ) {
        OnboardingContent(
            uiState = uiState,
            onNextClick = onNextClick,
            onPreviousClick = onPreviousClick,
            onCompleteClick = onCompleteClick,
            onRequestNotificationPermissionClick = onRequestNotificationPermissionClick,
            modifier = Modifier.fillMaxWidth()
        )
    }

    BackHandler {
        if (!uiState.isFirstStep) {
            onPreviousClick()
        } else if (doubleTapBackHandler.shouldExit()) {
            activity?.finish()
        }
    }
}
