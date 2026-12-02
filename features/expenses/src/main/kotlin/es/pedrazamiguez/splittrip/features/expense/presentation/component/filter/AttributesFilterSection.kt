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
import es.pedrazamiguez.splittrip.domain.enums.ExpenseAttribute
import es.pedrazamiguez.splittrip.domain.model.ExpenseFilterCriteria
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.component.category.filterChipLeadingIcon
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toIconVector
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toStringRes
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttributesFilterSection(
    availableAttributes: ImmutableList<ExpenseAttribute>,
    criteria: ExpenseFilterCriteria,
    onCriteriaChange: (ExpenseFilterCriteria) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleAttributes = remember(availableAttributes, criteria.selectedAttributes) {
        ExpenseFilterOptionLogic.resolveVisibleAttributes(
            availableAttributes = availableAttributes,
            selectedAttributes = criteria.selectedAttributes
        )
    }
    if (visibleAttributes.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
    ) {
        FilterSectionHeader(
            title = stringResource(R.string.expenses_filter_section_attributes),
            selectedCount = criteria.selectedAttributes.size
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)
        ) {
            visibleAttributes.forEach { attribute ->
                val isSelected = attribute in criteria.selectedAttributes
                PassportChip(
                    label = stringResource(attribute.toStringRes()),
                    selected = isSelected,
                    onClick = {
                        onCriteriaChange(toggleExpenseAttribute(criteria, attribute))
                    },
                    leadingIcon = filterChipLeadingIcon(
                        isSelected = isSelected,
                        unselectedIcon = attribute.toIconVector()
                    )
                )
            }
        }
    }
}

private fun toggleExpenseAttribute(
    criteria: ExpenseFilterCriteria,
    attribute: ExpenseAttribute
): ExpenseFilterCriteria {
    val isSelected = attribute in criteria.selectedAttributes
    val updatedAttributes = if (isSelected) {
        criteria.selectedAttributes - attribute
    } else {
        criteria.selectedAttributes + attribute
    }
    return criteria.copy(selectedAttributes = updatedAttributes)
}
