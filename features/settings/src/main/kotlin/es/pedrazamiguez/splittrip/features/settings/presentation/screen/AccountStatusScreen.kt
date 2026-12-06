package es.pedrazamiguez.splittrip.features.settings.presentation.screen

import androidx.compose.runtime.Composable
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.DeferredLoadingContainer
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.ShimmerLoadingList
import es.pedrazamiguez.splittrip.features.settings.presentation.component.AccountStatusContent
import es.pedrazamiguez.splittrip.features.settings.presentation.component.LinkEmailBottomSheet
import es.pedrazamiguez.splittrip.features.settings.presentation.component.ReauthenticateBottomSheet
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.event.AccountStatusUiEvent
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.state.AccountStatusUiState

@Composable
fun AccountStatusScreen(
    uiState: AccountStatusUiState,
    onLinkGoogleClick: () -> Unit,
    onReauthenticateGoogleClick: () -> Unit,
    onEvent: (AccountStatusUiEvent) -> Unit
) {
    DeferredLoadingContainer(
        isLoading = uiState.isLoading,
        loadingContent = { ShimmerLoadingList() }
    ) {
        AccountStatusContent(
            uiState = uiState,
            onLinkGoogleClick = onLinkGoogleClick,
            onEvent = onEvent
        )
    }

    if (uiState.showLinkEmailSheet) {
        LinkEmailBottomSheet(
            uiState = uiState,
            onEvent = onEvent
        )
    }

    if (uiState.showReauthenticateSheet) {
        ReauthenticateBottomSheet(
            uiState = uiState,
            onReauthenticateGoogleClick = onReauthenticateGoogleClick,
            onEvent = onEvent
        )
    }
}
