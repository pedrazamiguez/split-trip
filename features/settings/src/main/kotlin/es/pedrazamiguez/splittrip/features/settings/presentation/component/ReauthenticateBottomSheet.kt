package es.pedrazamiguez.splittrip.features.settings.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.DestructiveButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.HorizonModalBottomSheet
import es.pedrazamiguez.splittrip.domain.enums.AuthProviderType
import es.pedrazamiguez.splittrip.features.settings.R
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.event.AccountStatusUiEvent
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.state.AccountStatusUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReauthenticateBottomSheet(
    uiState: AccountStatusUiState,
    onReauthenticateGoogleClick: () -> Unit,
    onEvent: (AccountStatusUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBusy = uiState.isReauthenticating || uiState.isDeletingAccount
    val hasEmailProvider = AuthProviderType.EMAIL_PASSWORD in uiState.linkedProviders
    val hasGoogleProvider = AuthProviderType.GOOGLE in uiState.linkedProviders

    HorizonModalBottomSheet(
        onDismissRequest = { onEvent(AccountStatusUiEvent.DismissReauthenticateSheet) },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(
                    horizontal = MaterialTheme.spacing.Default,
                    vertical = MaterialTheme.spacing.ExtraLarge
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
        ) {
            ReauthSheetHeader(
                generalError = uiState.reauthGeneralError,
                modifier = Modifier.fillMaxWidth()
            )

            if (hasEmailProvider) {
                ReauthPasswordField(
                    password = uiState.reauthPasswordInput,
                    passwordError = uiState.reauthPasswordError,
                    enabled = !isBusy,
                    onPasswordChange = { onEvent(AccountStatusUiEvent.ReauthPasswordChanged(it)) },
                    modifier = Modifier.fillMaxWidth()
                )
                DestructiveButton(
                    text = stringResource(R.string.account_status_reauth_sheet_confirm),
                    onClick = { onEvent(AccountStatusUiEvent.SubmitReauthenticateWithPassword) },
                    enabled = !isBusy,
                    isLoading = isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (hasGoogleProvider) {
                ReauthGoogleButton(
                    hasEmailProvider = hasEmailProvider,
                    isBusy = isBusy,
                    onClick = onReauthenticateGoogleClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SecondaryButton(
                text = stringResource(R.string.account_status_reauth_sheet_cancel),
                onClick = { onEvent(AccountStatusUiEvent.DismissReauthenticateSheet) },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
