package es.pedrazamiguez.splittrip.features.authentication.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdrop
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdropScaffold
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialTopBar
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.ForgotPasswordFormCard
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.ForgotPasswordHeader
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.ForgotPasswordUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.ForgotPasswordUiState

@Composable
fun ForgotPasswordScreen(
    modifier: Modifier = Modifier,
    uiState: ForgotPasswordUiState,
    onEvent: (ForgotPasswordUiEvent) -> Unit = {}
) {
    EditorialBackdropScaffold(
        backdrop = EditorialBackdrop.FORGOT_PASSWORD,
        modifier = modifier,
        topBar = {
            EditorialTopBar(
                onBackClick = { onEvent(ForgotPasswordUiEvent.BackClicked) },
                backEnabled = !uiState.isLoading
            )
        },
        headline = { ForgotPasswordHeader() }
    ) {
        ForgotPasswordFormCard(
            modifier = Modifier.fillMaxWidth(),
            uiState = uiState,
            onEvent = onEvent
        )
    }

    BackHandler {
        if (!uiState.isLoading) {
            onEvent(ForgotPasswordUiEvent.BackClicked)
        }
    }
}
