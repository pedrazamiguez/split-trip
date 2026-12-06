package es.pedrazamiguez.splittrip.core.designsystem.preview.input

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.PasswordTextField
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes

@PreviewThemes
@Composable
private fun PasswordTextFieldEmptyPreview() {
    PreviewThemeWrapper {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            PasswordTextField(
                value = "",
                onValueChange = {},
                label = "Password",
                placeholder = "Enter your password"
            )
        }
    }
}

@PreviewThemes
@Composable
private fun PasswordTextFieldFilledPreview() {
    PreviewThemeWrapper {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            PasswordTextField(
                value = "Secret123!",
                onValueChange = {},
                label = "Password"
            )
        }
    }
}

@PreviewThemes
@Composable
private fun PasswordTextFieldErrorPreview() {
    PreviewThemeWrapper {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            PasswordTextField(
                value = "short",
                onValueChange = {},
                label = "Password",
                isError = true,
                supportingText = "Password must be at least 8 characters"
            )
        }
    }
}

@PreviewThemes
@Composable
private fun PasswordTextFieldDisabledPreview() {
    PreviewThemeWrapper {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            PasswordTextField(
                value = "Secret123!",
                onValueChange = {},
                label = "Password",
                enabled = false
            )
        }
    }
}
