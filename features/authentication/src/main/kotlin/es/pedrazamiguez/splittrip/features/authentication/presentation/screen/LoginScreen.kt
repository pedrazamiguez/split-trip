package es.pedrazamiguez.splittrip.features.authentication.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import es.pedrazamiguez.splittrip.core.designsystem.navigation.DoubleTapBackToExitHandler
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdrop
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdropScaffold
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.LoginFooter
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.LoginFormCard
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.LoginHeader
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiState

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    uiState: AuthenticationUiState,
    isGoogleSignInAvailable: Boolean = true,
    onEvent: (AuthenticationUiEvent) -> Unit = {},
    onGoogleSignInClick: () -> Unit = {},
    onForgotPasswordClick: () -> Unit = {},
    onStartJourneyClick: () -> Unit = {},
    onContinueAsGuestClick: () -> Unit = {},
    doubleTapBackHandler: DoubleTapBackToExitHandler = remember { DoubleTapBackToExitHandler() },
    navController: NavHostController = rememberNavController()
) {
    val activity = LocalActivity.current
    val anyLoading = uiState.isLoading || uiState.isGoogleLoading || uiState.isGuestLoading

    EditorialBackdropScaffold(
        backdrop = EditorialBackdrop.LOGIN,
        modifier = modifier,
        headline = { LoginHeader() },
        footer = {
            LoginFooter(
                enabled = !anyLoading,
                onStartJourneyClick = onStartJourneyClick
            )
        }
    ) {
        LoginFormCard(
            uiState = uiState,
            anyLoading = anyLoading,
            isGoogleSignInAvailable = isGoogleSignInAvailable,
            onEvent = onEvent,
            onGoogleSignInClick = onGoogleSignInClick,
            onForgotPasswordClick = onForgotPasswordClick,
            onContinueAsGuestClick = onContinueAsGuestClick
        )
    }

    BackHandler {
        val didPop = navController.popBackStack()
        if (!didPop && doubleTapBackHandler.shouldExit()) {
            activity?.finish()
        }
    }
}
