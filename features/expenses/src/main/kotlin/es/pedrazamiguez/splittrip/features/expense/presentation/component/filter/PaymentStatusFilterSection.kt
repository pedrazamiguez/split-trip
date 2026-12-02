package es.pedrazamiguez.splittrip.features.expense.presentation.component.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportChip
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.model.ExpenseFilterCriteria
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.component.category.filterChipLeadingIcon
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toIconVector
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toStringRes
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentStatusFilterSection(
    availablePaymentStatuses: ImmutableList<PaymentStatus>,
    criteria: ExpenseFilterCriteria,
    onCriteriaChange: (ExpenseFilterCriteria) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleStatuses = remember(availablePaymentStatuses, criteria.selectedPaymentStatuses) {
        ExpenseFilterOptionLogic.resolveVisiblePaymentStatuses(
            availablePaymentStatuses = availablePaymentStatuses,
            selectedPaymentStatuses = criteria.selectedPaymentStatuses
        )
    }
    if (visibleStatuses.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
    ) {
        FilterSectionHeader(
            title = stringResource(R.string.expenses_filter_section_payment_status),
            selectedCount = criteria.selectedPaymentStatuses.size
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)
        ) {
            visibleStatuses.forEach { status ->
                val isSelected = status in criteria.selectedPaymentStatuses
                PassportChip(
                    label = stringResource(status.toStringRes()),
                    selected = isSelected,
                    onClick = {
                        onCriteriaChange(togglePaymentStatus(criteria, status))
                    },
                    leadingIcon = filterChipLeadingIcon(
                        isSelected = isSelected,
                        unselectedIcon = status.toIconVector()
                    )
                )
            }
        }
    }
}

private fun togglePaymentStatus(
    criteria: ExpenseFilterCriteria,
    paymentStatus: PaymentStatus
): ExpenseFilterCriteria {
    val isSelected = paymentStatus in criteria.selectedPaymentStatuses
    val updatedStatuses = if (isSelected) {
        criteria.selectedPaymentStatuses - paymentStatus
    } else {
        criteria.selectedPaymentStatuses + paymentStatus
    }
    return criteria.copy(selectedPaymentStatuses = updatedStatuses)
}
