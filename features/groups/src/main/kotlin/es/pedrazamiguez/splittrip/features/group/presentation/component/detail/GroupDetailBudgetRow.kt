package es.pedrazamiguez.splittrip.features.group.presentation.component.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.extension.debouncedClickableNoRipple
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Edit
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.BodyText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SecondaryBodyText
import es.pedrazamiguez.splittrip.features.group.R

private val BUDGET_EDIT_ICON_SIZE = 16.dp

@Composable
internal fun GroupDetailBudgetRow(
    formattedBudget: String?,
    onConfigureBudget: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onConfigureBudget != null) {
                    Modifier.debouncedClickableNoRipple(onClick = onConfigureBudget)
                } else {
                    Modifier
                }
            )
            .padding(vertical = MaterialTheme.spacing.ExtraSmall),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SecondaryBodyText(
            text = stringResource(R.string.group_detail_budget_label),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.ExtraSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BodyText(
                text = formattedBudget ?: stringResource(R.string.group_detail_budget_not_set),
                color = if (formattedBudget != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            if (onConfigureBudget != null) {
                Icon(
                    imageVector = TablerIcons.Outline.Edit,
                    contentDescription = stringResource(R.string.action_configure_budget),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(BUDGET_EDIT_ICON_SIZE)
                )
            }
        }
    }
}
