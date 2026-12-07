package es.pedrazamiguez.splittrip.features.authentication.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import es.pedrazamiguez.splittrip.core.designsystem.extension.debouncedClickable
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.GradientButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButtonStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.PasswordTextField
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.StyledOutlinedTextField
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.CardSectionLabelText
import es.pedrazamiguez.splittrip.features.authentication.R
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiState

@Composable
internal fun LoginFormFields(
    modifier: Modifier = Modifier,
    uiState: AuthenticationUiState,
    anyLoading: Boolean,
    showCollapseAction: Boolean = false,
    onEvent: (AuthenticationUiEvent) -> Unit,
    onForgotPasswordClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium),
        modifier = modifier.fillMaxWidth()
    ) {
        if (showCollapseAction) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardSectionLabelText(text = stringResource(R.string.login_email_section_label))
                TertiaryButton(
                    text = stringResource(R.string.login_hide_email_form),
                    onClick = { onEvent(AuthenticationUiEvent.ToggleEmailForm) },
                    enabled = !anyLoading,
                    style = TertiaryButtonStyle.BORDERLESS
                )
            }
        }
        StyledOutlinedTextField(
            label = stringResource(R.string.login_email_label),
            value = uiState.email,
            onValueChange = { onEvent(AuthenticationUiEvent.EmailChanged(it)) },
            singleLine = true,
            enabled = !anyLoading,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            modifier = Modifier.fillMaxWidth()
        )
        PasswordTextField(
            label = stringResource(R.string.login_password_label),
            value = uiState.password,
            onValueChange = { onEvent(AuthenticationUiEvent.PasswordChanged(it)) },
            enabled = !anyLoading,
            imeAction = ImeAction.Done,
            modifier = Modifier.fillMaxWidth()
        )
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text(
                text = stringResource(R.string.login_forgot_password),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .debouncedClickable(enabled = !anyLoading, role = Role.Button, onClick = onForgotPasswordClick)
                    .padding(horizontal = MaterialTheme.spacing.Small, vertical = MaterialTheme.spacing.ExtraSmall)
            )
        }
        GradientButton(
            text = stringResource(R.string.login_button),
            onClick = { onEvent(AuthenticationUiEvent.SubmitLogin) },
            enabled = !anyLoading,
            isLoading = uiState.isLoading,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
