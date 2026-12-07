package es.pedrazamiguez.splittrip.features.onboarding.presentation.preview

import androidx.compose.runtime.Composable
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewLocales
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewNarrowThemes
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes
import es.pedrazamiguez.splittrip.features.onboarding.presentation.model.OnboardingStep
import es.pedrazamiguez.splittrip.features.onboarding.presentation.screen.OnboardingScreen
import es.pedrazamiguez.splittrip.features.onboarding.presentation.viewmodel.state.OnboardingUiState

@PreviewThemes
@PreviewLocales
@Composable
private fun OnboardingScreenFirstStepPreview() {
    PreviewThemeWrapper {
        OnboardingScreen(
            uiState = OnboardingUiState(
                currentStep = OnboardingStep.TRIPS_AND_GROUPS
            )
        )
    }
}

@PreviewThemes
@Composable
private fun OnboardingScreenSmartSplittingStepPreview() {
    PreviewThemeWrapper {
        OnboardingScreen(
            uiState = OnboardingUiState(
                currentStep = OnboardingStep.SMART_SPLITTING
            )
        )
    }
}

@PreviewThemes
@Composable
private fun OnboardingScreenCashAndPocketStepPreview() {
    PreviewThemeWrapper {
        OnboardingScreen(
            uiState = OnboardingUiState(
                currentStep = OnboardingStep.CASH_AND_POCKET
            )
        )
    }
}

@PreviewThemes
@Composable
private fun OnboardingScreenNotificationStepPermissionNotGrantedPreview() {
    PreviewThemeWrapper {
        OnboardingScreen(
            uiState = OnboardingUiState(
                currentStep = OnboardingStep.REAL_TIME_NOTIFICATIONS,
                hasNotificationPermission = false
            )
        )
    }
}

@PreviewThemes
@Composable
private fun OnboardingScreenNotificationStepPermissionGrantedPreview() {
    PreviewThemeWrapper {
        OnboardingScreen(
            uiState = OnboardingUiState(
                currentStep = OnboardingStep.REAL_TIME_NOTIFICATIONS,
                hasNotificationPermission = true
            )
        )
    }
}

@PreviewThemes
@Composable
private fun OnboardingScreenFinalStepPreview() {
    PreviewThemeWrapper {
        OnboardingScreen(
            uiState = OnboardingUiState(
                currentStep = OnboardingStep.CONSENSUS_AND_SETTLEMENT
            )
        )
    }
}

@PreviewNarrowThemes
@Composable
private fun OnboardingScreenNarrowPreview() {
    PreviewThemeWrapper {
        OnboardingScreen(
            uiState = OnboardingUiState(
                currentStep = OnboardingStep.REAL_TIME_NOTIFICATIONS,
                hasNotificationPermission = false
            )
        )
    }
}
