package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Check
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.User
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportChip
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SecondaryBodyText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SectionHeadingText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.MemberOptionUiModel
import kotlinx.collections.immutable.ImmutableList

/**
 * Horizon Narrative interactive member selector rendered directly on the foundation surface.
 *
 * Displays a section title, optional subtitle, and a wrapping row of [PassportChip]s so the user
 * can choose themselves or another group member without nesting soft fields inside a card.
 *
 * @param title             Section heading text.
 * @param subtitle          Optional supporting description shown below [title].
 * @param currentUserLabel  Localised label shown on the chip representing the current user.
 * @param members           Available group members to render as selectable chips.
 * @param selectedMemberId  User ID of the currently selected member, or `null` if none selected.
 * @param onMemberSelected  Callback invoked with the chosen member's user ID.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberChipSelector(
    title: String,
    subtitle: String,
    currentUserLabel: String,
    members: ImmutableList<MemberOptionUiModel>,
    selectedMemberId: String?,
    onMemberSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.ExtraSmall)
        ) {
            SectionHeadingText(text = title)
            if (subtitle.isNotBlank()) {
                SecondaryBodyText(
                    text = subtitle,
                    maxLines = Int.MAX_VALUE
                )
            }
        }

        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)
        ) {
            members.forEach { member ->
                val isSelected = member.userId == selectedMemberId
                val label = if (member.isCurrentUser) currentUserLabel else member.displayName
                PassportChip(
                    label = label,
                    selected = isSelected,
                    onClick = {
                        focusManager.clearFocus()
                        onMemberSelected(member.userId)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isSelected) TablerIcons.Outline.Check else TablerIcons.Outline.User,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    }
                )
            }
        }
    }
}
