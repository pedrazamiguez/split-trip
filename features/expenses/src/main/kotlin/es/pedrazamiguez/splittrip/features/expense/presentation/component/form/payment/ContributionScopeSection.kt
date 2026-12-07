package es.pedrazamiguez.splittrip.features.expense.presentation.component.form.payment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.SelectableOptionCard
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SecondaryBodyText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SectionHeadingText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.extensions.toIconVector
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.MemberOptionUiModel
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.SubunitOptionUiModel
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.features.expense.R
import kotlinx.collections.immutable.ImmutableList

/**
 * Contribution scope selection using Horizon Narrative option cards.
 * Explains whose balance an out-of-pocket payment counts towards: personal (for you / member),
 * a subunit the selected payer belongs to, or the whole group.
 */
@Composable
internal fun ContributionScopeSection(
    selectedPayerMember: MemberOptionUiModel?,
    selectedScope: PayerType,
    selectedSubunitId: String?,
    subunitOptions: ImmutableList<SubunitOptionUiModel>,
    onScopeSelected: (PayerType, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val otherName = selectedPayerMember?.takeUnless { it.isCurrentUser }?.displayName
    val selectScope: (PayerType, String?) -> Unit = { scope, subunitId ->
        focusManager.clearFocus()
        onScopeSelected(scope, subunitId)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Default)) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.ExtraSmall)) {
            SectionHeadingText(text = stringResource(R.string.expense_contribution_scope_title))
            SecondaryBodyText(
                text = stringResource(R.string.expense_contribution_scope_subtitle),
                maxLines = Int.MAX_VALUE
            )
        }
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
        ) {
            SelectableOptionCard(
                title = otherName?.let { stringResource(R.string.expense_contribution_scope_for_member, it) }
                    ?: stringResource(R.string.expense_contribution_scope_for_you),
                description = otherName?.let {
                    stringResource(R.string.expense_contribution_scope_for_member_description, it)
                } ?: stringResource(R.string.expense_contribution_scope_for_you_description),
                icon = PayerType.USER.toIconVector(),
                isSelected = selectedScope == PayerType.USER,
                onClick = { selectScope(PayerType.USER, null) }
            )
            subunitOptions.forEach { option ->
                SelectableOptionCard(
                    title = stringResource(R.string.expense_contribution_scope_for_subunit, option.name),
                    description = stringResource(
                        R.string.expense_contribution_scope_for_subunit_description,
                        option.name
                    ),
                    icon = PayerType.SUBUNIT.toIconVector(),
                    isSelected = selectedScope == PayerType.SUBUNIT && selectedSubunitId == option.id,
                    onClick = { selectScope(PayerType.SUBUNIT, option.id) }
                )
            }
            SelectableOptionCard(
                title = stringResource(R.string.expense_contribution_scope_for_group),
                description = stringResource(R.string.expense_contribution_scope_for_group_description),
                icon = PayerType.GROUP.toIconVector(),
                isSelected = selectedScope == PayerType.GROUP,
                onClick = { selectScope(PayerType.GROUP, null) }
            )
        }
    }
}
