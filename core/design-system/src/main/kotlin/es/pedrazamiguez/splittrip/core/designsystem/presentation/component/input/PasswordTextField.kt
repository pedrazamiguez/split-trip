package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import es.pedrazamiguez.splittrip.core.designsystem.R
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Eye
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.EyeOff

/**
 * Reusable Horizon password text field wrapping [StyledOutlinedTextField] with a
 * show/hide password visibility toggle icon button.
 */
@Suppress("LongParameterList")
@Composable
fun PasswordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    isRequired: Boolean = false,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    colors: TextFieldColors = softFieldColors(),
    showPasswordContentDescription: String = stringResource(R.string.content_description_show_password),
    hidePasswordContentDescription: String = stringResource(R.string.content_description_hide_password)
) {
    var isPasswordVisible by remember { mutableStateOf(false) }

    StyledOutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        supportingText = supportingText,
        isError = isError,
        isRequired = isRequired,
        enabled = enabled,
        singleLine = true,
        visualTransformation = if (isPasswordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        keyboardType = KeyboardType.Password,
        imeAction = imeAction,
        keyboardActions = keyboardActions,
        focusRequester = focusRequester,
        colors = colors,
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
                    contentDescription = if (isPasswordVisible) {
                        hidePasswordContentDescription
                    } else {
                        showPasswordContentDescription
                    }
                )
            }
        }
    )
}
