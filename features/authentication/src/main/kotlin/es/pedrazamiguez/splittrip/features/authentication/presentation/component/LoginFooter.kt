package es.pedrazamiguez.splittrip.features.authentication.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.extension.debouncedClickable
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.BodyText
import es.pedrazamiguez.splittrip.features.authentication.R

private val FOOTER_ACTION_MIN_HEIGHT = 48.dp
private const val DISABLED_ACTION_ALPHA = 0.38f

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
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .defaultMinSize(minHeight = FOOTER_ACTION_MIN_HEIGHT)
                .clip(CircleShape)
                .debouncedClickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onStartJourneyClick
                )
                .padding(horizontal = MaterialTheme.spacing.Small)
        ) {
            Text(
                text = stringResource(R.string.login_start_journey),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ACTION_ALPHA)
                }
            )
        }
    }
}
