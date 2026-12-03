package es.pedrazamiguez.splittrip.features.settings.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.User
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.FormErrorBanner
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.FlatCard
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SecondaryBodyText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SectionHeadingText
import es.pedrazamiguez.splittrip.features.settings.R

@Composable
internal fun AccountStatusExistingAccountSection(
    collisionError: UiText?,
    isSigningOut: Boolean,
    isActionInProgress: Boolean,
    onSignInExistingAccountClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeadingText(
            text = stringResource(R.string.account_status_existing_account_section_title)
        )
        Spacer(modifier = Modifier.height(MaterialTheme.spacing.Small))
        FlatCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(MaterialTheme.spacing.Default),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Default)
            ) {
                FormErrorBanner(error = collisionError)
                SecondaryBodyText(
                    text = stringResource(R.string.account_status_existing_account_section_description),
                    maxLines = Int.MAX_VALUE
                )
                SecondaryButton(
                    text = stringResource(R.string.account_status_existing_account_button),
                    leadingIcon = TablerIcons.Outline.User,
                    onClick = onSignInExistingAccountClick,
                    enabled = !isActionInProgress,
                    isLoading = isSigningOut,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
