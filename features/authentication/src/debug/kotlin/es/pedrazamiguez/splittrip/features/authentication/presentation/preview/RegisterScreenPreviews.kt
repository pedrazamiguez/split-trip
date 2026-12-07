package es.pedrazamiguez.splittrip.features.authentication.presentation.preview

import androidx.compose.runtime.Composable
import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewNarrowThemes
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes
import es.pedrazamiguez.splittrip.domain.model.PasswordRequirementStatus
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.RegisterUiState
import es.pedrazamiguez.splittrip.features.authentication.presentation.screen.RegisterScreen

@PreviewComplete
@Composable
private fun RegisterScreenDefaultPreview() {
    PreviewThemeWrapper {
        RegisterScreen(
            uiState = RegisterUiState(
                email = "newuser@example.com",
                displayName = "New User",
                password = "Password123!",
                confirmPassword = "Password123!",
                passwordRequirementStatus = PasswordRequirementStatus(
                    isMinLengthValid = true,
                    hasUpperCase = true,
                    hasLowerCase = true,
                    hasDigit = true,
                    hasSpecialChar = true
                )
            )
        )
    }
}

@PreviewThemes
@Composable
private fun RegisterScreenValidationErrorPreview() {
    PreviewThemeWrapper {
        RegisterScreen(
            uiState = RegisterUiState(
                email = "newuser@example.com",
                displayName = "New User",
                password = "Password1",
                confirmPassword = "Password2",
                passwordRequirementStatus = PasswordRequirementStatus(
                    isMinLengthValid = true,
                    hasUpperCase = true,
                    hasLowerCase = true,
                    hasDigit = true,
                    hasSpecialChar = false
                ),
                error = UiText.DynamicString("Passwords do not match.")
            )
        )
    }
}

@PreviewComplete
@Composable
private fun RegisterScreenLoadingPreview() {
    PreviewThemeWrapper {
        RegisterScreen(
            uiState = RegisterUiState(
                email = "newuser@example.com",
                displayName = "New User",
                password = "Password123!",
                confirmPassword = "Password123!",
                isLoading = true
            )
        )
    }
}

@PreviewNarrowThemes
@Composable
private fun RegisterScreenNarrowPreview() {
    PreviewThemeWrapper {
        RegisterScreen(
            uiState = RegisterUiState(
                email = "newuser@example.com",
                displayName = "New User",
                password = "Password1",
                confirmPassword = "Password1",
                passwordRequirementStatus = PasswordRequirementStatus(
                    isMinLengthValid = true,
                    hasUpperCase = true,
                    hasLowerCase = true,
                    hasDigit = true,
                    hasSpecialChar = false
                )
            )
        )
    }
}
