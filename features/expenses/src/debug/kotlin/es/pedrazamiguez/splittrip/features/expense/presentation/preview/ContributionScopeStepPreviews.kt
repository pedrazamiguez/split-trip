package es.pedrazamiguez.splittrip.features.expense.presentation.preview

import androidx.compose.runtime.Composable
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.MemberOptionUiModel
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.SubunitOptionUiModel
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.features.expense.presentation.component.step.expense.ContributionScopeStep
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState
import kotlinx.collections.immutable.persistentListOf

private val sampleGroupMembers = persistentListOf(
    MemberOptionUiModel(userId = "user-1", displayName = "Andrés", isCurrentUser = true),
    MemberOptionUiModel(userId = "user-2", displayName = "María", isCurrentUser = false),
    MemberOptionUiModel(userId = "user-3", displayName = "Carlos", isCurrentUser = false)
)

@PreviewComplete
@Composable
private fun ContributionScopeStepCurrentUserSelectedPreview() {
    PreviewThemeWrapper {
        ContributionScopeStep(
            uiState = AddExpenseUiState(
                currentUserId = "user-1",
                selectedPayerMemberId = "user-1",
                groupMembers = sampleGroupMembers,
                contributionScope = PayerType.USER,
                contributionSubunitOptions = persistentListOf(
                    SubunitOptionUiModel(id = "subunit-1", name = "Couple")
                )
            ),
            onEvent = {}
        )
    }
}

@PreviewComplete
@Composable
private fun ContributionScopeStepOtherMemberSelectedPreview() {
    PreviewThemeWrapper {
        ContributionScopeStep(
            uiState = AddExpenseUiState(
                currentUserId = "user-1",
                selectedPayerMemberId = "user-2",
                groupMembers = sampleGroupMembers,
                contributionScope = PayerType.USER,
                contributionSubunitOptions = persistentListOf(
                    SubunitOptionUiModel(id = "subunit-2", name = "Family")
                )
            ),
            onEvent = {}
        )
    }
}

@PreviewComplete
@Composable
private fun ContributionScopeStepSingleMemberGroupPreview() {
    PreviewThemeWrapper {
        ContributionScopeStep(
            uiState = AddExpenseUiState(
                currentUserId = "user-1",
                selectedPayerMemberId = "user-1",
                groupMembers = persistentListOf(
                    MemberOptionUiModel(userId = "user-1", displayName = "Andrés", isCurrentUser = true)
                ),
                contributionScope = PayerType.USER
            ),
            onEvent = {}
        )
    }
}
