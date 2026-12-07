package es.pedrazamiguez.splittrip.features.authentication.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdrop
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdropScaffold
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialTopBar
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.GlassmorphicSheet
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.FormErrorBanner
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.GradientButton
import es.pedrazamiguez.splittrip.features.authentication.R
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.RegisterFooter
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.RegisterFormFields
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.RegisterHeader
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.RegisterUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.RegisterUiState

@Composable
fun RegisterScreen(
    modifier: Modifier = Modifier,
    uiState: RegisterUiState,
    onEvent: (RegisterUiEvent) -> Unit = {},
    onLoginClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    EditorialBackdropScaffold(
        backdrop = EditorialBackdrop.REGISTER,
        modifier = modifier,
        topBar = {
            EditorialTopBar(
                onBackClick = onBackClick,
                backEnabled = !uiState.isLoading
            )
        },
        headline = { RegisterHeader() },
        footer = {
            RegisterFooter(
                enabled = !uiState.isLoading,
                onLoginClick = onLoginClick
            )
        }
    ) {
        GlassmorphicSheet(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Default),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RegisterFormFields(
                    uiState = uiState,
                    anyLoading = uiState.isLoading,
                    onEvent = onEvent
                )
                GradientButton(
                    text = stringResource(R.string.register_submit_button),
                    onClick = { onEvent(RegisterUiEvent.SubmitSignUp) },
                    enabled = !uiState.isLoading,
                    isLoading = uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
                FormErrorBanner(
                    error = uiState.error,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    BackHandler {
        if (!uiState.isLoading) {
            onBackClick()
        }
    }
}
