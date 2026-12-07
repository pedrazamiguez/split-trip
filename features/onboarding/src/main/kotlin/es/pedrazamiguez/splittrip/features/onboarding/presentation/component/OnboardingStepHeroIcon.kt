package es.pedrazamiguez.splittrip.features.onboarding.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme
import es.pedrazamiguez.splittrip.features.onboarding.presentation.model.OnboardingStep

private val ACCENT_CONTAINER_SIZE = 48.dp
private val ACCENT_ICON_SIZE = 24.dp
private const val ICON_CONTAINER_ALPHA_LIGHT = 0.12f
private const val ICON_CONTAINER_ALPHA_DARK = 0.18f

@Composable
fun OnboardingStepHeroIcon(
    step: OnboardingStep,
    modifier: Modifier = Modifier
) {
    val containerAlpha = if (isAppInDarkTheme()) {
        ICON_CONTAINER_ALPHA_DARK
    } else {
        ICON_CONTAINER_ALPHA_LIGHT
    }

    Box(
        modifier = modifier
            .size(ACCENT_CONTAINER_SIZE)
            .clip(CircleShape)
            .background(
                color = MaterialTheme.colorScheme.primary.copy(alpha = containerAlpha),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = step.icon,
            contentDescription = null,
            modifier = Modifier.size(ACCENT_ICON_SIZE),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}
