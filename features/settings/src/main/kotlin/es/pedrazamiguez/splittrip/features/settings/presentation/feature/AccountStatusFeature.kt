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
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import es.pedrazamiguez.splittrip.core.common.presentation.asString
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalRootNavController
import es.pedrazamiguez.splittrip.core.designsystem.navigation.Routes
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.dialog.DestructiveConfirmationDialog
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.scaffold.FeatureScaffold
import es.pedrazamiguez.splittrip.core.designsystem.presentation.notification.LocalTopPillController
import es.pedrazamiguez.splittrip.core.designsystem.presentation.notification.TopPillController
import es.pedrazamiguez.splittrip.core.designsystem.presentation.notification.TopPillStyle
import es.pedrazamiguez.splittrip.core.logging.recordDiagnosticException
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
    val webClientId = remember(activity) { getWebClientId(activity) }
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
                    credentialStage = "link_google_credential",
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
                    credentialStage = "reauth_google_credential",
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

private fun getWebClientId(activity: Activity?): String? {
    if (activity == null) return null
    val resId = activity.resources.getIdentifier(
        "default_web_client_id",
        "string",
        activity.packageName
    )
    return if (resId != 0) activity.getString(resId) else null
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
    if (webClientId.isNullOrBlank()) {
        val error = IllegalStateException(
            "Google webClientId (default_web_client_id) is missing or blank ($credentialStage)"
        )
        Timber.e(error, "Google credential request clicked but webClientId is unavailable")
        reportGoogleCredentialFailure(error, "web_client_id_resolution", failureMessage, pillController)
        return
    }
    coroutineScope.launch {
        try {
            val idToken = getGoogleIdToken(activity, webClientId)
            onTokenReceived(idToken)
        } catch (e: GetCredentialCancellationException) {
            Timber.w(e, "Google credential request cancelled ($credentialStage): type=${e.type}, message=${e.message}")
        } catch (e: NoCredentialException) {
            Timber.w(e, "No Google accounts available ($credentialStage): message=${e.message}")
            reportGoogleCredentialFailure(e, credentialStage, failureMessage, pillController)
        } catch (e: Exception) {
            Timber.e(
                e,
                "Google credential request failed ($credentialStage): " +
                    "type=${e.javaClass.simpleName}, message=${e.message}"
            )
            reportGoogleCredentialFailure(e, credentialStage, failureMessage, pillController)
        }
    }
}

private fun reportGoogleCredentialFailure(
    throwable: Throwable,
    credentialStage: String,
    failureMessage: String,
    pillController: TopPillController
) {
    recordDiagnosticException(
        throwable = throwable,
        customKeys = mapOf(
            "auth_provider" to "google",
            "credential_stage" to credentialStage
        )
    )
    pillController.showPill(
        message = failureMessage,
        style = TopPillStyle.ERROR
    )
}

private suspend fun getGoogleIdToken(activity: Activity, webClientId: String): String {
    val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInWithGoogleOption)
        .build()

    val credentialManager = CredentialManager.create(activity)
    val result = credentialManager.getCredential(
        request = request,
        context = activity
    )

    return GoogleIdTokenCredential.createFrom(result.credential.data).idToken
}
