package es.pedrazamiguez.splittrip.features.group.presentation.model

import es.pedrazamiguez.splittrip.domain.constant.DomainConstants
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle

/**
 * UI state for the quick group budget edit bottom sheet.
 */
data class GroupBudgetEditUiState(
    val showSheet: Boolean = false,
    val groupId: String = "",
    val groupName: String = "",
    val currencyCode: String = "",
    val currencySymbol: String = "",
    val decimalDigits: Int = DomainConstants.DEFAULT_DECIMAL_PLACES,
    val budgetAmountInput: String = "",
    val budgetCycle: BudgetCycle = BudgetCycle.TOTAL_TRIP,
    val isBudgetAmountValid: Boolean = true,
    val hasExistingBudget: Boolean = false,
    val isSaving: Boolean = false
)
