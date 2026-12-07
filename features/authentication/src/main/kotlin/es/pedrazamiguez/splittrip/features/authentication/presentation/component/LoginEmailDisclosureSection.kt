package es.pedrazamiguez.splittrip.features.authentication.presentation.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.isAppInDarkTheme
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Mail
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButtonDefaults
import es.pedrazamiguez.splittrip.features.authentication.R
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiEvent
import es.pedrazamiguez.splittrip.features.authentication.presentation.model.AuthenticationUiState

@Composable
internal fun LoginEmailDisclosureSection(
    modifier: Modifier = Modifier,
    uiState: AuthenticationUiState,
    anyLoading: Boolean,
    onEvent: (AuthenticationUiEvent) -> Unit,
    onForgotPasswordClick: () -> Unit
) {
    val isDark = isAppInDarkTheme()
    val secondaryButtonColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    AnimatedContent(
        targetState = uiState.isEmailFormExpanded,
        modifier = modifier.fillMaxWidth(),
        transitionSpec = {
            fadeIn() togetherWith fadeOut() using SizeTransform(clip = false)
        },
        label = "LoginEmailDisclosure"
    ) { isExpanded ->
        if (isExpanded) {
            LoginFormFields(
                uiState = uiState,
                anyLoading = anyLoading,
                showCollapseAction = true,
                autoFocusEmail = true,
                onEvent = onEvent,
                onForgotPasswordClick = onForgotPasswordClick
            )
        } else {
            SecondaryButton(
                text = stringResource(R.string.login_continue_with_email),
                onClick = { onEvent(AuthenticationUiEvent.ToggleEmailForm) },
                enabled = !anyLoading,
                leadingIcon = TablerIcons.Outline.Mail,
                containerColor = secondaryButtonColor,
                elevation = SecondaryButtonDefaults.TonalElevation,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
