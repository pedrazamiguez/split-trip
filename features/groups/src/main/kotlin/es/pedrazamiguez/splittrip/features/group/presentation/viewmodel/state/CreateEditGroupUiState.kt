package es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.state

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewPrompt
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.domain.exception.CannotRemoveMemberException
import es.pedrazamiguez.splittrip.domain.model.User
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

data class CreateEditGroupUiState(
    val isLoading: Boolean = false,
    val isLoadingCurrencies: Boolean = false,
    val isSaving: Boolean = false,
    val isEditMode: Boolean = false,
    val groupId: String? = null,
    val groupName: String = "",
    val groupDescription: String = "",
    val groupContext: GroupContext = GroupContext.TRAVEL,
    val groupMembers: ImmutableList<String> = persistentListOf(),

    // Currency selection
    val availableCurrencies: ImmutableList<CurrencyUiModel> = persistentListOf(),
    val selectedCurrency: CurrencyUiModel? = null,
    val extraCurrencies: ImmutableList<CurrencyUiModel> = persistentListOf(),
    val currenciesInUse: ImmutableSet<String> = persistentSetOf(),
    val budgetAmountInput: String = "",
    val budgetCycle: BudgetCycle = BudgetCycle.TOTAL_TRIP,
    val isBudgetAmountValid: Boolean = true,

    // Member search
    val memberSearchResults: ImmutableList<User> = persistentListOf(),
    val selectedMembers: ImmutableList<User> = persistentListOf(),
    val nonRemovableMembers: ImmutableMap<String, CannotRemoveMemberException.Reason> = persistentMapOf(),
    val isSearchingMembers: Boolean = false,
    val currentUserEmail: String? = null,

    // Errors
    val error: UiText? = null,
    val isNameValid: Boolean = true,
    val proPreviewPrompt: ProFeaturePreviewPrompt? = null,
    val isCreationBlocked: Boolean = false,
    val maxMembersLimit: Int = 4,
    val isGroupPro: Boolean = false,

    // Wizard
    val currentStep: CreateEditGroupStep = CreateEditGroupStep.INFO,
    val isStepInfoSheetVisible: Boolean = false,
    val imageUrl: String? = null,
    val localGroupImagePath: String? = null,
    val showImageSourceSheet: Boolean = false,
    val isCoverUploadEnabled: Boolean = false,
    val initialFormSnapshot: CreateEditGroupFormSnapshot? = null
) {
    val isDirty: Boolean
        get() = initialFormSnapshot != null && toFormSnapshot() != initialFormSnapshot

    fun toFormSnapshot() = CreateEditGroupFormSnapshot(
        groupName = groupName,
        groupDescription = groupDescription,
        groupContext = groupContext,
        selectedCurrency = selectedCurrency,
        extraCurrencies = extraCurrencies,
        budgetAmountInput = budgetAmountInput,
        budgetCycle = budgetCycle,
        selectedMembers = selectedMembers,
        localGroupImagePath = localGroupImagePath
    )
    val steps: List<CreateEditGroupStep>
        get() = if (isEditMode) {
            if (selectedMembers.any { it.isPending }) {
                listOf(
                    CreateEditGroupStep.INFO,
                    CreateEditGroupStep.CONTEXT,
                    CreateEditGroupStep.CURRENCY,
                    CreateEditGroupStep.BUDGET,
                    CreateEditGroupStep.MEMBERS,
                    CreateEditGroupStep.UNREGISTERED_NAMES,
                    CreateEditGroupStep.IMAGE,
                    CreateEditGroupStep.REVIEW
                )
            } else {
                listOf(
                    CreateEditGroupStep.INFO,
                    CreateEditGroupStep.CONTEXT,
                    CreateEditGroupStep.CURRENCY,
                    CreateEditGroupStep.BUDGET,
                    CreateEditGroupStep.MEMBERS,
                    CreateEditGroupStep.IMAGE,
                    CreateEditGroupStep.REVIEW
                )
            }
        } else if (selectedMembers.any { it.isPending }) {
            CreateEditGroupStep.entries
        } else {
            CreateEditGroupStep.entries.filter { it != CreateEditGroupStep.UNREGISTERED_NAMES }
        }

    val currentStepIndex: Int
        get() = steps.indexOf(currentStep).coerceAtLeast(0)

    val canGoNext: Boolean
        get() = !isCreationBlocked && currentStepIndex < steps.lastIndex

    val isOnReviewStep: Boolean
        get() = currentStep == CreateEditGroupStep.REVIEW

    val isCurrentStepValid: Boolean
        get() {
            if (isCreationBlocked) return false
            return when (currentStep) {
                CreateEditGroupStep.INFO -> groupName.isNotBlank() && isNameValid
                CreateEditGroupStep.CONTEXT -> true
                CreateEditGroupStep.CURRENCY -> selectedCurrency != null
                CreateEditGroupStep.BUDGET -> isBudgetAmountValid
                CreateEditGroupStep.MEMBERS -> true
                CreateEditGroupStep.UNREGISTERED_NAMES -> true
                CreateEditGroupStep.IMAGE -> true
                CreateEditGroupStep.REVIEW ->
                    groupName.isNotBlank() && isNameValid && selectedCurrency != null && isBudgetAmountValid
            }
        }
}

data class CreateEditGroupFormSnapshot(
    val groupName: String,
    val groupDescription: String,
    val groupContext: GroupContext,
    val selectedCurrency: CurrencyUiModel?,
    val extraCurrencies: ImmutableList<CurrencyUiModel>,
    val budgetAmountInput: String = "",
    val budgetCycle: BudgetCycle = BudgetCycle.TOTAL_TRIP,
    val selectedMembers: ImmutableList<User>,
    val localGroupImagePath: String?
)
