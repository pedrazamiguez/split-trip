package es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.constant.DomainConstants
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupByIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.UpdateGroupUseCase
import es.pedrazamiguez.splittrip.features.group.R
import es.pedrazamiguez.splittrip.features.group.presentation.mapper.GroupUiMapper
import es.pedrazamiguez.splittrip.features.group.presentation.model.GroupBudgetEditUiState
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.support.isValidOptionalBudgetAmount
import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.support.parseOptionalBudgetAmount
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.Currency
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Shared implementation for quick-editing a group's budget from Group Detail or Groups List.
 */
class GroupBudgetEditEventHandlerImpl(
    private val getGroupByIdUseCase: GetGroupByIdUseCase,
    private val updateGroupUseCase: UpdateGroupUseCase,
    private val groupUiMapper: GroupUiMapper
) : GroupBudgetEditEventHandler {

    private val _budgetEditState = MutableStateFlow(GroupBudgetEditUiState())
    override val budgetEditState: StateFlow<GroupBudgetEditUiState> = _budgetEditState.asStateFlow()

    private var boundScope: CoroutineScope? = null
    private var onSaveSuccessCallback: (suspend (UiText) -> Unit)? = null
    private var onErrorCallback: (suspend (UiText) -> Unit)? = null

    override fun bind(
        scope: CoroutineScope,
        onSaveSuccess: suspend (UiText) -> Unit,
        onError: suspend (UiText) -> Unit
    ) {
        boundScope = scope
        onSaveSuccessCallback = onSaveSuccess
        onErrorCallback = onError
    }

    override fun openForGroup(groupId: String) {
        val scope = boundScope ?: return
        scope.launch {
            try {
                val group = getGroupByIdUseCase(groupId)
                if (group == null || group.status != GroupStatus.ACTIVE) {
                    onErrorCallback?.invoke(UiText.StringResource(R.string.error_updating_group_budget))
                    return@launch
                }
                val decimalDigits = resolveDecimalDigits(group.currency)
                _budgetEditState.value = GroupBudgetEditUiState(
                    showSheet = true,
                    groupId = group.id,
                    groupName = group.name,
                    currencyCode = group.currency,
                    currencySymbol = groupUiMapper.resolveCurrencySymbol(group.currency),
                    decimalDigits = decimalDigits,
                    budgetAmountInput = groupUiMapper.formatBudgetAmountForInput(group.budgetAmount),
                    budgetCycle = group.budgetCycle,
                    isBudgetAmountValid = true,
                    hasExistingBudget = group.budgetAmount != null,
                    isSaving = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to load group $groupId for budget editing")
                onErrorCallback?.invoke(UiText.StringResource(R.string.error_updating_group_budget))
            }
        }
    }

    override fun onAmountChanged(input: String) {
        _budgetEditState.update { state ->
            state.copy(
                budgetAmountInput = input,
                isBudgetAmountValid = isValidOptionalBudgetAmount(input, state.decimalDigits)
            )
        }
    }

    override fun onCycleSelected(cycle: BudgetCycle) {
        _budgetEditState.update { it.copy(budgetCycle = cycle) }
    }

    override fun onSave() {
        val state = _budgetEditState.value
        if (state.isSaving || state.groupId.isBlank()) return
        if (!isValidOptionalBudgetAmount(state.budgetAmountInput, state.decimalDigits)) {
            _budgetEditState.update { it.copy(isBudgetAmountValid = false) }
            return
        }
        val parsedAmount = parseOptionalBudgetAmount(state.budgetAmountInput, state.decimalDigits)
        persistBudget(groupId = state.groupId, budgetAmount = parsedAmount, budgetCycle = state.budgetCycle)
    }

    override fun onClearBudget() {
        val state = _budgetEditState.value
        if (state.isSaving || state.groupId.isBlank()) return
        persistBudget(groupId = state.groupId, budgetAmount = null, budgetCycle = state.budgetCycle)
    }

    override fun onDismiss() {
        _budgetEditState.value = GroupBudgetEditUiState()
    }

    private fun persistBudget(
        groupId: String,
        budgetAmount: BigDecimal?,
        budgetCycle: BudgetCycle
    ) {
        val scope = boundScope ?: return
        _budgetEditState.update { it.copy(isSaving = true) }
        scope.launch {
            try {
                val currentGroup = getGroupByIdUseCase(groupId)
                if (currentGroup == null) {
                    _budgetEditState.update { it.copy(isSaving = false) }
                    onErrorCallback?.invoke(UiText.StringResource(R.string.error_updating_group_budget))
                    return@launch
                }
                val updatedGroup = currentGroup.copy(
                    budgetAmount = budgetAmount,
                    budgetCycle = budgetCycle,
                    lastUpdatedAt = LocalDateTime.now()
                )
                updateGroupUseCase(updatedGroup)
                    .onSuccess {
                        _budgetEditState.value = GroupBudgetEditUiState()
                        onSaveSuccessCallback?.invoke(
                            UiText.StringResource(R.string.group_budget_updated_successfully)
                        )
                    }
                    .onFailure { throwable ->
                        Timber.e(throwable, "Failed to update budget for group $groupId")
                        _budgetEditState.update { it.copy(isSaving = false) }
                        onErrorCallback?.invoke(UiText.StringResource(R.string.error_updating_group_budget))
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to update budget for group $groupId")
                _budgetEditState.update { it.copy(isSaving = false) }
                onErrorCallback?.invoke(UiText.StringResource(R.string.error_updating_group_budget))
            }
        }
    }

    private fun resolveDecimalDigits(currencyCode: String): Int =
        runCatching { Currency.getInstance(currencyCode).defaultFractionDigits }
            .getOrDefault(DomainConstants.DEFAULT_DECIMAL_PLACES)
            .takeIf { it >= 0 } ?: DomainConstants.DEFAULT_DECIMAL_PLACES
}
