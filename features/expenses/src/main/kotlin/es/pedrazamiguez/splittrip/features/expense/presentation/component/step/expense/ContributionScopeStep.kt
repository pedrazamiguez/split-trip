package es.pedrazamiguez.splittrip.features.expense.presentation.component.step.expense

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.MemberChipSelector
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.wizard.WizardStepLayout
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.component.form.payment.ContributionScopeSection
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.event.AddExpenseUiEvent
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState

/**
 * Wizard step for selecting who paid out of pocket (when the group has multiple members)
 * and whose balance the paired contribution counts towards (Personal / Subunit / Whole Group).
 */
@Composable
fun ContributionScopeStep(
    uiState: AddExpenseUiState,
    onEvent: (AddExpenseUiEvent) -> Unit,
    onAutoAdvance: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedPayer = uiState.groupMembers.firstOrNull { it.userId == uiState.effectivePayerMemberId }

    WizardStepLayout(modifier = modifier) {
        if (uiState.groupMembers.size > 1) {
            MemberChipSelector(
                title = stringResource(R.string.expense_payer_picker_title),
                subtitle = stringResource(R.string.expense_payer_picker_subtitle),
                currentUserLabel = stringResource(R.string.expense_payer_you_label),
                members = uiState.groupMembers,
                selectedMemberId = uiState.effectivePayerMemberId,
                onMemberSelected = { userId ->
                    onEvent(AddExpenseUiEvent.PayerMemberSelected(userId))
                }
            )
        }

        ContributionScopeSection(
            selectedPayerMember = selectedPayer,
            selectedScope = uiState.contributionScope,
            selectedSubunitId = uiState.selectedContributionSubunitId,
            subunitOptions = uiState.contributionSubunitOptions,
            onScopeSelected = { scope, subunitId ->
                onEvent(AddExpenseUiEvent.ContributionScopeSelected(scope, subunitId))
                onAutoAdvance()
            }
        )
    }
}
