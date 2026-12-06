package es.pedrazamiguez.splittrip.features.settings.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.DestructiveButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButton
import es.pedrazamiguez.splittrip.features.settings.R

@Composable
internal fun ReauthGoogleButton(
    hasEmailProvider: Boolean,
    isBusy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val googleButtonText = stringResource(R.string.account_status_reauth_sheet_google_button)
    val googleIcon = ImageVector.vectorResource(id = DesignSystemR.drawable.ic_google_logo)

    if (hasEmailProvider) {
        SecondaryButton(
            text = googleButtonText,
            leadingIcon = googleIcon,
            onClick = onClick,
            enabled = !isBusy,
            isLoading = false,
            modifier = modifier
        )
    } else {
        DestructiveButton(
            text = googleButtonText,
            leadingIcon = googleIcon,
            onClick = onClick,
            enabled = !isBusy,
            isLoading = isBusy,
            modifier = modifier
        )
    }
}
