package es.pedrazamiguez.splittrip.features.authentication.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButtonStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.BodyText
import es.pedrazamiguez.splittrip.features.authentication.R

@Composable
internal fun LoginFooter(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onStartJourneyClick: () -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(
            MaterialTheme.spacing.ExtraSmall,
            Alignment.CenterHorizontally
        ),
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        BodyText(
            text = stringResource(R.string.login_new_explorer),
            color = MaterialTheme.colorScheme.onSurface
        )
        TertiaryButton(
            text = stringResource(R.string.login_start_journey),
            onClick = onStartJourneyClick,
            enabled = enabled,
            contentColor = MaterialTheme.colorScheme.primary,
            style = TertiaryButtonStyle.BORDERLESS,
            contentPadding = PaddingValues(MaterialTheme.spacing.Small)
        )
    }
}
