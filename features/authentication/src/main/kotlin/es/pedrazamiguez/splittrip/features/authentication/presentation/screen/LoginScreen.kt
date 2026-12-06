package es.pedrazamiguez.splittrip.features.authentication.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.navigation.DoubleTapBackToExitHandler
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.LoginFooter
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.LoginFormCard
import es.pedrazamiguez.splittrip.features.authentication.presentation.component.LoginHeader
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiState

private val MAX_FORM_WIDTH = 420.dp
private const val TOP_WASH_ALPHA_LIGHT = 0.14f
private const val TOP_WASH_ALPHA_DARK = 0.28f
private const val BOTTOM_WASH_ALPHA_LIGHT = 0.10f
private const val BOTTOM_WASH_ALPHA_DARK = 0.14f
private const val TOP_GLOW_ALPHA_LIGHT = 0.16f
private const val TOP_GLOW_ALPHA_DARK = 0.18f
private const val BOTTOM_GLOW_ALPHA_LIGHT = 0.10f
private const val BOTTOM_GLOW_ALPHA_DARK = 0.12f
private const val TOP_GLOW_CENTER_X_FRACTION = 0.5f
private const val TOP_GLOW_CENTER_Y_FRACTION = 0.16f
private const val TOP_GLOW_RADIUS_FRACTION = 0.85f
private const val BOTTOM_GLOW_CENTER_X_FRACTION = 0.85f
private const val BOTTOM_GLOW_CENTER_Y_FRACTION = 0.88f
private const val BOTTOM_GLOW_RADIUS_FRACTION = 0.75f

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
    val isDark = isAppInDarkTheme()

    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .loginAmbientBackdrop(
                    surfaceColor = MaterialTheme.colorScheme.surface,
                    primaryContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    primaryColor = MaterialTheme.colorScheme.primary,
                    secondaryColor = MaterialTheme.colorScheme.secondary,
                    isDark = isDark
                )
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = MAX_FORM_WIDTH)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = MaterialTheme.spacing.Large,
                        vertical = MaterialTheme.spacing.Large
                    )
                    .imePadding()
            ) {
                LoginHeader()

                Spacer(modifier = Modifier.height(MaterialTheme.spacing.Section))

                LoginFormCard(
                    uiState = uiState,
                    anyLoading = anyLoading,
                    isGoogleSignInAvailable = isGoogleSignInAvailable,
                    onEvent = onEvent,
                    onGoogleSignInClick = onGoogleSignInClick,
                    onForgotPasswordClick = onForgotPasswordClick,
                    onContinueAsGuestClick = onContinueAsGuestClick
                )

                Spacer(modifier = Modifier.height(MaterialTheme.spacing.Large))

                LoginFooter(onStartJourneyClick = onStartJourneyClick)
            }
        }
    }

    BackHandler {
        val didPop = navController.popBackStack()
        if (!didPop && doubleTapBackHandler.shouldExit()) {
            activity?.finish()
        }
    }
}

private data class LoginBackdropTokens(
    val topWashAlpha: Float,
    val bottomWashAlpha: Float,
    val topGlowAlpha: Float,
    val topGlowBase: Color,
    val bottomGlowAlpha: Float
)

private fun resolveLoginBackdropTokens(
    primaryContainerColor: Color,
    primaryColor: Color,
    isDark: Boolean
): LoginBackdropTokens = if (isDark) {
    LoginBackdropTokens(
        topWashAlpha = TOP_WASH_ALPHA_DARK,
        bottomWashAlpha = BOTTOM_WASH_ALPHA_DARK,
        topGlowAlpha = TOP_GLOW_ALPHA_DARK,
        topGlowBase = primaryColor,
        bottomGlowAlpha = BOTTOM_GLOW_ALPHA_DARK
    )
} else {
    LoginBackdropTokens(
        topWashAlpha = TOP_WASH_ALPHA_LIGHT,
        bottomWashAlpha = BOTTOM_WASH_ALPHA_LIGHT,
        topGlowAlpha = TOP_GLOW_ALPHA_LIGHT,
        topGlowBase = primaryContainerColor,
        bottomGlowAlpha = BOTTOM_GLOW_ALPHA_LIGHT
    )
}

private fun Modifier.loginAmbientBackdrop(
    surfaceColor: Color,
    primaryContainerColor: Color,
    primaryColor: Color,
    secondaryColor: Color,
    isDark: Boolean
): Modifier {
    val tokens = resolveLoginBackdropTokens(
        primaryContainerColor = primaryContainerColor,
        primaryColor = primaryColor,
        isDark = isDark
    )
    return drawBehind {
        drawRect(color = surfaceColor)

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    primaryContainerColor.copy(alpha = tokens.topWashAlpha),
                    Color.Transparent,
                    secondaryColor.copy(alpha = tokens.bottomWashAlpha)
                )
            )
        )

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    tokens.topGlowBase.copy(alpha = tokens.topGlowAlpha),
                    Color.Transparent
                ),
                center = Offset(
                    x = size.width * TOP_GLOW_CENTER_X_FRACTION,
                    y = size.height * TOP_GLOW_CENTER_Y_FRACTION
                ),
                radius = size.maxDimension * TOP_GLOW_RADIUS_FRACTION
            )
        )

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = tokens.bottomGlowAlpha),
                    Color.Transparent
                ),
                center = Offset(
                    x = size.width * BOTTOM_GLOW_CENTER_X_FRACTION,
                    y = size.height * BOTTOM_GLOW_CENTER_Y_FRACTION
                ),
                radius = size.maxDimension * BOTTOM_GLOW_RADIUS_FRACTION
            )
        )
    }
}
