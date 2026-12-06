package es.pedrazamiguez.splittrip.features.settings.presentation.feature

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.pedrazamiguez.splittrip.core.common.presentation.asString
import es.pedrazamiguez.splittrip.core.designsystem.auth.GoogleSignInCredentialHelper
import es.pedrazamiguez.splittrip.core.designsystem.auth.GoogleSignInCredentialResult
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalRootNavController
import es.pedrazamiguez.splittrip.core.designsystem.navigation.Routes
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.dialog.DestructiveConfirmationDialog
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.scaffold.FeatureScaffold
import es.pedrazamiguez.splittrip.core.designsystem.presentation.notification.LocalTopPillController
import es.pedrazamiguez.splittrip.core.designsystem.presentation.notification.TopPillController
import es.pedrazamiguez.splittrip.core.designsystem.presentation.notification.TopPillStyle
import es.pedrazamiguez.splittrip.features.settings.R
import es.pedrazamiguez.splittrip.features.settings.presentation.screen.AccountStatusScreen
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.AccountStatusViewModel
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.action.AccountStatusUiAction
import es.pedrazamiguez.splittrip.features.settings.presentation.viewmodel.event.AccountStatusUiEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import timber.log.Timber

@Suppress("LongMethod", "CognitiveComplexMethod") // Feature orchestrator with multi-action collection
@Composable
fun AccountStatusFeature(
    viewModel: AccountStatusViewModel = koinViewModel<AccountStatusViewModel>()
) {
    val pillController = LocalTopPillController.current
    val context = LocalContext.current
    val activity = LocalActivity.current
    val navController = LocalRootNavController.current
    val coroutineScope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val webClientId = remember(activity) { GoogleSignInCredentialHelper.resolveWebClientId(activity) }
    val googleLinkingFailedMsg = stringResource(id = R.string.account_status_link_google_error)
    val googleReauthFailedMsg = stringResource(id = R.string.account_status_reauth_google_error)

    LaunchedEffect(webClientId) {
        if (webClientId.isNullOrBlank()) {
            Timber.e("Google account linking webClientId (default_web_client_id) could not be resolved from resources")
        } else {
            Timber.d("Google account linking webClientId initialized successfully")
        }
    }

    LaunchedEffect(Unit) {
        viewModel.actions.collect { action ->
            when (action) {
                is AccountStatusUiAction.ShowError -> {
                    pillController.showPill(
                        message = action.message.asString(context),
                        style = TopPillStyle.ERROR
                    )
                }
                is AccountStatusUiAction.ShowSuccess -> {
                    pillController.showPill(
                        message = action.message.asString(context),
                        style = TopPillStyle.SUCCESS
                    )
                }
                AccountStatusUiAction.NavigateBack -> {
                    navController.popBackStack()
                }
                AccountStatusUiAction.NavigateToLogin -> {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.MAIN) { inclusive = true }
                    }
                }
            }
        }
    }

    FeatureScaffold(currentRoute = Routes.SETTINGS_ACCOUNT_STATUS) {
        AccountStatusScreen(
            uiState = uiState,
            onLinkGoogleClick = {
                requestGoogleIdToken(
                    coroutineScope = coroutineScope,
                    activity = activity,
                    webClientId = webClientId,
                    credentialStage = GoogleSignInCredentialHelper.STAGE_LINK_CREDENTIAL,
                    failureMessage = googleLinkingFailedMsg,
                    pillController = pillController,
                    onTokenReceived = { idToken -> viewModel.onEvent(AccountStatusUiEvent.LinkGoogle(idToken)) }
                )
            },
            onReauthenticateGoogleClick = {
                requestGoogleIdToken(
                    coroutineScope = coroutineScope,
                    activity = activity,
                    webClientId = webClientId,
                    credentialStage = GoogleSignInCredentialHelper.STAGE_REAUTH_CREDENTIAL,
                    failureMessage = googleReauthFailedMsg,
                    pillController = pillController,
                    onTokenReceived = { idToken ->
                        viewModel.onEvent(AccountStatusUiEvent.ReauthenticateGoogle(idToken))
                    }
                )
            },
            onEvent = viewModel::onEvent
        )
    }

    if (uiState.showDeleteAccountDialog) {
        DestructiveConfirmationDialog(
            title = stringResource(id = R.string.account_status_delete_account_dialog_title),
            text = stringResource(id = R.string.account_status_delete_account_dialog_text),
            onConfirm = { viewModel.onEvent(AccountStatusUiEvent.ConfirmDeleteAccount) },
            onDismiss = { viewModel.onEvent(AccountStatusUiEvent.DismissDeleteAccountDialog) },
            confirmLabel = stringResource(
                id = R.string.account_status_delete_account_dialog_confirm
            )
        )
    }

    if (uiState.showSwitchAccountDialog) {
        DestructiveConfirmationDialog(
            title = stringResource(id = R.string.account_status_switch_account_dialog_title),
            text = stringResource(id = R.string.account_status_switch_account_dialog_text),
            onConfirm = { viewModel.onEvent(AccountStatusUiEvent.ConfirmSwitchAccount) },
            onDismiss = { viewModel.onEvent(AccountStatusUiEvent.DismissSwitchAccountDialog) },
            confirmLabel = stringResource(id = R.string.account_status_switch_account_dialog_confirm)
        )
    }
}

@Suppress("LongParameterList")
private fun requestGoogleIdToken(
    coroutineScope: CoroutineScope,
    activity: Activity?,
    webClientId: String?,
    credentialStage: String,
    failureMessage: String,
    pillController: TopPillController,
    onTokenReceived: (String) -> Unit
) {
    if (activity == null) {
        Timber.w("Activity is null during Google credential request ($credentialStage)")
        return
    }
    coroutineScope.launch {
        val result = GoogleSignInCredentialHelper.acquireGoogleIdToken(
            activity = activity,
            webClientId = webClientId,
            credentialStage = credentialStage
        )
        when (result) {
            is GoogleSignInCredentialResult.Success -> onTokenReceived(result.idToken)
            GoogleSignInCredentialResult.UserCancelled -> Unit
            is GoogleSignInCredentialResult.Failure -> {
                pillController.showPill(
                    message = failureMessage,
                    style = TopPillStyle.ERROR
                )
            }
        }
    }
}
