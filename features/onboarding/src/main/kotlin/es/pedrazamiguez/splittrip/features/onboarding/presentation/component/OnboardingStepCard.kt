package es.pedrazamiguez.splittrip.features.onboarding.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Bell
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.CircleCheck
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportTag
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportTagStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButtonDefaults
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.BodyText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.ScreenTitleText
import es.pedrazamiguez.splittrip.features.onboarding.R
import es.pedrazamiguez.splittrip.features.onboarding.presentation.model.OnboardingStep

@Composable
fun OnboardingStepCard(
    step: OnboardingStep,
    hasNotificationPermission: Boolean = false,
    onRequestNotificationPermissionClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
    ) {
        OnboardingStepHeroIcon(step = step)

        ScreenTitleText(
            text = stringResource(step.titleRes),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )

        BodyText(
            text = stringResource(step.descriptionRes),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )

        if (step == OnboardingStep.REAL_TIME_NOTIFICATIONS) {
            if (hasNotificationPermission) {
                PassportTag(
                    text = stringResource(R.string.onboarding_notifications_enabled),
                    icon = TablerIcons.Outline.CircleCheck,
                    style = PassportTagStyle.SUCCESS,
                    modifier = Modifier.padding(top = MaterialTheme.spacing.ExtraSmall)
                )
            } else {
                SecondaryButton(
                    text = stringResource(R.string.onboarding_enable_notifications_button),
                    onClick = onRequestNotificationPermissionClick,
                    leadingIcon = TablerIcons.Outline.Bell,
                    elevation = SecondaryButtonDefaults.TonalElevation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = MaterialTheme.spacing.ExtraSmall)
                )
            }
        }
    }
}
