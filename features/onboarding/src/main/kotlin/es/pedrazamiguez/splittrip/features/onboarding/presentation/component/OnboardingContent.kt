package es.pedrazamiguez.splittrip.features.onboarding.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.GlassmorphicSheet
import es.pedrazamiguez.splittrip.features.onboarding.presentation.viewmodel.state.OnboardingUiState

@Composable
fun OnboardingContent(
    uiState: OnboardingUiState,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onCompleteClick: () -> Unit,
    onRequestNotificationPermissionClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    GlassmorphicSheet(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Large),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OnboardingStepCarousel(
                currentStep = uiState.currentStep,
                hasNotificationPermission = uiState.hasNotificationPermission,
                onRequestNotificationPermissionClick = onRequestNotificationPermissionClick,
                modifier = Modifier.fillMaxWidth()
            )

            OnboardingStepIndicator(
                totalSteps = uiState.totalSteps,
                currentStepIndex = uiState.currentStepIndex
            )

            OnboardingNavigationBar(
                isFirstStep = uiState.isFirstStep,
                isLastStep = uiState.isLastStep,
                onNextClick = onNextClick,
                onPreviousClick = onPreviousClick,
                onCompleteClick = onCompleteClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
