package es.pedrazamiguez.splittrip.core.designsystem.preview.input

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.MemberChipSelector
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.MemberOptionUiModel
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import kotlinx.collections.immutable.persistentListOf

private val sampleMembers = persistentListOf(
    MemberOptionUiModel(userId = "user-1", displayName = "Andrés", isCurrentUser = true),
    MemberOptionUiModel(userId = "user-2", displayName = "María", isCurrentUser = false),
    MemberOptionUiModel(userId = "user-3", displayName = "Carlos", isCurrentUser = false)
)

@PreviewComplete
@Composable
private fun MemberChipSelectorCurrentUserSelectedPreview() {
    PreviewThemeWrapper {
        MemberChipSelector(
            title = "Who paid?",
            subtitle = "Choose yourself or log this expense on behalf of another group member.",
            currentUserLabel = "You",
            members = sampleMembers,
            selectedMemberId = "user-1",
            onMemberSelected = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

@PreviewComplete
@Composable
private fun MemberChipSelectorOtherMemberSelectedPreview() {
    PreviewThemeWrapper {
        MemberChipSelector(
            title = "Who paid?",
            subtitle = "Choose yourself or log this expense on behalf of another group member.",
            currentUserLabel = "You",
            members = sampleMembers,
            selectedMemberId = "user-2",
            onMemberSelected = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}
