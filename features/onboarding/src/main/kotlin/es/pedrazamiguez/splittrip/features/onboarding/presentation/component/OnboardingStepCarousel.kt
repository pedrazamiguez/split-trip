package es.pedrazamiguez.splittrip.features.onboarding.presentation.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import es.pedrazamiguez.splittrip.features.onboarding.presentation.model.OnboardingStep

private const val SLIDE_OFFSET_DIVISOR = 3

@Composable
fun OnboardingStepCarousel(
    currentStep: OnboardingStep,
    hasNotificationPermission: Boolean = false,
    onRequestNotificationPermissionClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = currentStep,
        transitionSpec = {
            if (targetState.ordinal > initialState.ordinal) {
                (slideInHorizontally { it / SLIDE_OFFSET_DIVISOR } + fadeIn()).togetherWith(
                    slideOutHorizontally { -it / SLIDE_OFFSET_DIVISOR } + fadeOut()
                )
            } else {
                (slideInHorizontally { -it / SLIDE_OFFSET_DIVISOR } + fadeIn()).togetherWith(
                    slideOutHorizontally { it / SLIDE_OFFSET_DIVISOR } + fadeOut()
                )
            }
        },
        label = "onboarding_step_transition",
        modifier = modifier.fillMaxWidth()
    ) { step ->
        OnboardingStepCard(
            step = step,
            hasNotificationPermission = hasNotificationPermission,
            onRequestNotificationPermissionClick = onRequestNotificationPermissionClick,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
