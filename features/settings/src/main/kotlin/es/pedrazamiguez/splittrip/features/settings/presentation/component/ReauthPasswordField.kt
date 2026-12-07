package es.pedrazamiguez.splittrip.features.settings.presentation.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.extension.asString
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Eye
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.EyeOff
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.StyledOutlinedTextField
import es.pedrazamiguez.splittrip.features.settings.R

@Composable
internal fun ReauthPasswordField(
    password: String,
    passwordError: UiText?,
    enabled: Boolean,
    onPasswordChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isPasswordVisible by remember { mutableStateOf(false) }

    StyledOutlinedTextField(
        label = stringResource(R.string.account_status_reauth_sheet_password),
        value = password,
        onValueChange = onPasswordChange,
        visualTransformation = if (isPasswordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        enabled = enabled,
        keyboardType = KeyboardType.Password,
        imeAction = ImeAction.Done,
        isError = passwordError != null,
        supportingText = passwordError?.asString(),
        trailingIcon = {
            IconButton(
                onClick = { isPasswordVisible = !isPasswordVisible },
                enabled = enabled
            ) {
                Icon(
                    imageVector = if (isPasswordVisible) {
                        TablerIcons.Outline.EyeOff
                    } else {
                        TablerIcons.Outline.Eye
                    },
                    contentDescription = stringResource(
                        if (isPasswordVisible) {
                            R.string.account_status_link_email_sheet_hide_password
                        } else {
                            R.string.account_status_link_email_sheet_show_password
                        }
                    )
                )
            }
        },
        modifier = modifier
    )
}
