package es.pedrazamiguez.splittrip.features.settings.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.event.AccountStatusUiEvent
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.state.AccountStatusUiState

@Composable
internal fun AccountStatusContent(
    uiState: AccountStatusUiState,
    onLinkGoogleClick: () -> Unit,
    onEvent: (AccountStatusUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(MaterialTheme.spacing.Default),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        AccountStatusHeader(
            email = uiState.email,
            joinDateText = uiState.joinDateText,
            isAnonymous = uiState.isAnonymous
        )

        Spacer(modifier = Modifier.height(MaterialTheme.spacing.Section))

        AccountStatusProviders(
            uiState = uiState,
            onLinkGoogleClick = onLinkGoogleClick,
            onEvent = onEvent
        )

        val isActionInProgress = uiState.isLinking ||
            uiState.isSigningOut ||
            uiState.isDeletingAccount ||
            uiState.isReauthenticating

        if (uiState.isAnonymous) {
            Spacer(modifier = Modifier.height(MaterialTheme.spacing.Section))

            AccountStatusExistingAccountSection(
                collisionError = uiState.guestCollisionError,
                isSigningOut = uiState.isSigningOut,
                isActionInProgress = isActionInProgress,
                onSignInExistingAccountClick = { onEvent(AccountStatusUiEvent.ShowSwitchAccountDialog) }
            )
        } else {
            Spacer(modifier = Modifier.height(MaterialTheme.spacing.Section))

            AccountStatusDeleteSection(
                isActionInProgress = isActionInProgress,
                isDeletingAccount = uiState.isDeletingAccount,
                onDeleteAccountClick = { onEvent(AccountStatusUiEvent.ShowDeleteAccountDialog) }
            )
        }
    }
}
