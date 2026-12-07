package es.pedrazamiguez.splittrip.features.onboarding.presentation.component

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand.BrandMarkLockupSize
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialTopBar
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButtonStyle
import es.pedrazamiguez.splittrip.features.onboarding.R

private val TOP_HEADER_MIN_HEIGHT = 48.dp

@Composable
fun OnboardingTopHeader(
    isLastStep: Boolean,
    onSkipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    EditorialTopBar(
        modifier = modifier.heightIn(min = TOP_HEADER_MIN_HEIGHT),
        onBackClick = null,
        showBrandLockup = true,
        brandLockupSize = BrandMarkLockupSize.COMPACT,
        trailingAction = if (!isLastStep) {
            {
                TertiaryButton(
                    text = stringResource(R.string.onboarding_skip_button),
                    onClick = onSkipClick,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    style = TertiaryButtonStyle.BORDERLESS
                )
            }
        } else {
            null
        }
    )
}
