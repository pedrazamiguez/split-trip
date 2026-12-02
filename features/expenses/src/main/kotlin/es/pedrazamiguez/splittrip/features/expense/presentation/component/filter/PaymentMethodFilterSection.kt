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
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.model.ExpenseFilterCriteria
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.component.category.filterChipLeadingIcon
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toIconVector
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toStringRes
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentMethodFilterSection(
    availablePaymentMethods: ImmutableList<PaymentMethod>,
    criteria: ExpenseFilterCriteria,
    onCriteriaChange: (ExpenseFilterCriteria) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleMethods = remember(availablePaymentMethods, criteria.selectedPaymentMethods) {
        ExpenseFilterOptionLogic.resolveVisiblePaymentMethods(
            availablePaymentMethods = availablePaymentMethods,
            selectedPaymentMethods = criteria.selectedPaymentMethods
        )
    }
    if (visibleMethods.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
    ) {
        FilterSectionHeader(
            title = stringResource(R.string.expenses_filter_section_payment_method),
            selectedCount = criteria.selectedPaymentMethods.size
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)
        ) {
            visibleMethods.forEach { method ->
                val isSelected = method in criteria.selectedPaymentMethods
                PassportChip(
                    label = stringResource(method.toStringRes()),
                    selected = isSelected,
                    onClick = {
                        onCriteriaChange(togglePaymentMethod(criteria, method))
                    },
                    leadingIcon = filterChipLeadingIcon(
                        isSelected = isSelected,
                        unselectedIcon = method.toIconVector()
                    )
                )
            }
        }
    }
}

private fun togglePaymentMethod(
    criteria: ExpenseFilterCriteria,
    paymentMethod: PaymentMethod
): ExpenseFilterCriteria {
    val isSelected = paymentMethod in criteria.selectedPaymentMethods
    val updatedMethods = if (isSelected) {
        criteria.selectedPaymentMethods - paymentMethod
    } else {
        criteria.selectedPaymentMethods + paymentMethod
    }
    return criteria.copy(selectedPaymentMethods = updatedMethods)
}
