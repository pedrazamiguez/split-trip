package es.pedrazamiguez.splittrip.features.authentication.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.GlassmorphicSheet
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.FormErrorBanner
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.GradientButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButtonStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.BodyText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SheetTitleText
import es.pedrazamiguez.splittrip.features.authentication.R
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiState

@Composable
internal fun LoginFormCard(
    modifier: Modifier = Modifier,
    uiState: AuthenticationUiState,
    anyLoading: Boolean,
    isGoogleSignInAvailable: Boolean,
    onEvent: (AuthenticationUiEvent) -> Unit,
    onGoogleSignInClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onContinueAsGuestClick: () -> Unit
) {
    GlassmorphicSheet(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Default),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.ExtraSmall)
            ) {
                SheetTitleText(
                    text = stringResource(R.string.login_sheet_title),
                    modifier = Modifier.fillMaxWidth()
                )
                BodyText(
                    text = stringResource(R.string.login_welcome),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isGoogleSignInAvailable) {
                GradientButton(
                    text = stringResource(R.string.login_google_button),
                    onClick = onGoogleSignInClick,
                    enabled = !anyLoading,
                    isLoading = uiState.isGoogleLoading,
                    leadingIcon = ImageVector.vectorResource(
                        id = DesignSystemR.drawable.ic_google_logo
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                LoginEmailDisclosureSection(
                    uiState = uiState,
                    anyLoading = anyLoading,
                    onEvent = onEvent,
                    onForgotPasswordClick = onForgotPasswordClick
                )
            } else {
                LoginFormFields(
                    uiState = uiState,
                    anyLoading = anyLoading,
                    showCollapseAction = false,
                    onEvent = onEvent,
                    onForgotPasswordClick = onForgotPasswordClick
                )
            }

            TertiaryButton(
                text = stringResource(R.string.login_guest_button),
                onClick = onContinueAsGuestClick,
                enabled = !anyLoading,
                isLoading = uiState.isGuestLoading,
                style = TertiaryButtonStyle.BORDERLESS,
                modifier = Modifier.padding(top = MaterialTheme.spacing.ExtraSmall)
            )

            FormErrorBanner(error = uiState.error)
        }
    }
}
