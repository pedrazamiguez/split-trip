package es.pedrazamiguez.splittrip.features.authentication.presentation.preview

import androidx.compose.runtime.Composable
import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewNarrowThemes
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.ForgotPasswordUiState
import es.pedrazamiguez.splittrip.features.authentication.presentation.screen.ForgotPasswordScreen

@PreviewComplete
@Composable
private fun ForgotPasswordScreenDefaultPreview() {
    PreviewThemeWrapper {
        ForgotPasswordScreen(
            uiState = ForgotPasswordUiState(
                email = "user@example.com"
            )
        )
    }
}

@PreviewThemes
@Composable
private fun ForgotPasswordScreenEmailErrorPreview() {
    PreviewThemeWrapper {
        ForgotPasswordScreen(
            uiState = ForgotPasswordUiState(
                email = "invalid-email",
                emailError = UiText.DynamicString("Please enter a valid email address.")
            )
        )
    }
}

@PreviewThemes
@Composable
private fun ForgotPasswordScreenGeneralErrorPreview() {
    PreviewThemeWrapper {
        ForgotPasswordScreen(
            uiState = ForgotPasswordUiState(
                email = "user@example.com",
                generalError = UiText.DynamicString(
                    "No internet connection. Please check your connection and try again."
                )
            )
        )
    }
}

@PreviewComplete
@Composable
private fun ForgotPasswordScreenLoadingPreview() {
    PreviewThemeWrapper {
        ForgotPasswordScreen(
            uiState = ForgotPasswordUiState(
                email = "user@example.com",
                isLoading = true
            )
        )
    }
}

@PreviewNarrowThemes
@Composable
private fun ForgotPasswordScreenNarrowPreview() {
    PreviewThemeWrapper {
        ForgotPasswordScreen(
            uiState = ForgotPasswordUiState(
                email = "user@example.com"
            )
        )
    }
}
