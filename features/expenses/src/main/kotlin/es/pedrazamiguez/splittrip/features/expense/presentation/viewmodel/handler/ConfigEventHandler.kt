package es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.UserUiMapper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.SubunitOptionUiModel
import es.pedrazamiguez.splittrip.domain.enums.ExpenseCategory
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.enums.SplitType
import es.pedrazamiguez.splittrip.domain.model.ExtractionCapability
import es.pedrazamiguez.splittrip.domain.model.GroupExpenseConfig
import es.pedrazamiguez.splittrip.domain.model.Subunit
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.ReceiptExtractionService
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetGroupExpenseConfigUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedCategoryUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedPaymentMethodUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetMemberProfilesUseCase
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseOptionsUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseSplitUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AiReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ManualReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.availableRecurrenceFrequencies
import es.pedrazamiguez.splittrip.features.expense.presentation.model.CategoryUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.FundingSourceUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentMethodUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentStatusUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.SplitTypeUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.SubcategoryUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.action.AddExpenseUiAction
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseStep
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Handles group configuration loading events:
 * [LoadGroupConfig], [RetryLoadConfig].
 *
 * Post-config actions (exchange rate fetching, entity split initialization)
 * are emitted via [postConfigCallback] and routed by the ViewModel to the
 * appropriate handler — avoiding handler-to-handler constructor coupling.
 */
@Suppress("LongParameterList")
class ConfigEventHandler(
    private val getGroupExpenseConfigUseCase: GetGroupExpenseConfigUseCase,
    private val getGroupLastUsedCurrencyUseCase: GetGroupLastUsedCurrencyUseCase,
    private val getGroupLastUsedPaymentMethodUseCase: GetGroupLastUsedPaymentMethodUseCase,
    private val getGroupLastUsedCategoryUseCase: GetGroupLastUsedCategoryUseCase,
    private val getMemberProfilesUseCase: GetMemberProfilesUseCase,
    private val authenticationService: AuthenticationService,
    private val addExpenseOptionsMapper: AddExpenseOptionsUiMapper,
    private val addExpenseSplitMapper: AddExpenseSplitUiMapper,
    private val addExpenseUiMapper: AddExpenseUiMapper,
    private val receiptExtractionService: ReceiptExtractionService,
    private val featureGateService: FeatureGateService,
    private val aiReceiptQuotaUiMapper: AiReceiptQuotaUiMapper,
    private val manualReceiptQuotaUiMapper: ManualReceiptQuotaUiMapper,
    private val userUiMapper: UserUiMapper
) : AddExpenseEventHandler {

    private lateinit var _uiState: MutableStateFlow<AddExpenseUiState>
    private lateinit var _actions: MutableSharedFlow<AddExpenseUiAction>
    private lateinit var scope: CoroutineScope

    /**
     * Callback for post-config actions that require cross-handler communication.
     * Set by the ViewModel during initialization via [setPostConfigCallback].
     */
    private var postConfigCallback: ((PostConfigAction) -> Unit)? = null

    /** Cached group subunits for dynamic re-filtering on payer member change. */
    private var allSubunits: List<Subunit> = emptyList()

    override fun bind(
        stateFlow: MutableStateFlow<AddExpenseUiState>,
        actionsFlow: MutableSharedFlow<AddExpenseUiAction>,
        scope: CoroutineScope
    ) {
        _uiState = stateFlow
        _actions = actionsFlow
        this.scope = scope
    }

    /**
     * Registers the callback the ViewModel uses to route post-config actions
     * to the appropriate sibling handlers.
     */
    fun setPostConfigCallback(callback: (PostConfigAction) -> Unit) {
        postConfigCallback = callback
    }

    suspend fun suspendLoadGroupConfig(groupId: String, forceRefresh: Boolean = false) {
        val currentState = _uiState.value
        val isGroupChanged = currentState.loadedGroupId != groupId

        // Optimization: Don't reload if we already have data for the SAME group (e.g., on screen rotation)
        // unless forceRefresh is explicitly requested (e.g., retry after error)
        // Always reload if the groupId has changed
        if (!forceRefresh && !isGroupChanged && currentState.isConfigLoaded) return

        // Reset form state when loading a different group's config, but preserve the
        // edit-mode bootstrap fields set by the ViewModel constructor from the strategy.
        // Wiping these would cause the screen to revert to "add expense" titles/labels,
        // re-enable the AI receipt-scan step, and disable forward step jumps.
        if (isGroupChanged) {
            allSubunits = emptyList()
            _uiState.update { current ->
                AddExpenseUiState(
                    isLoading = true,
                    configLoadFailed = false,
                    isEditMode = current.isEditMode,
                    screenTitleRes = current.screenTitleRes,
                    submitLabelRes = current.submitLabelRes,
                    isAiCapable = current.isAiCapable,
                    localAiPackBanner = current.localAiPackBanner
                )
            }
            postConfigCallback?.invoke(PostConfigAction.ResetCategorySuggestion)
        } else {
            _uiState.update { it.copy(isLoading = true, configLoadFailed = false) }
        }

        val config = getGroupExpenseConfigUseCase(groupId, forceRefresh).getOrElse { e ->
            Timber.e(e, "Failed to load group configuration for groupId: $groupId")
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isConfigLoaded = false,
                    configLoadFailed = true,
                    error = UiText.StringResource(R.string.expense_error_load_group_config)
                )
            }
            return
        }
        applyConfig(groupId, config)
    }

    fun loadGroupConfig(groupId: String?, forceRefresh: Boolean = false) {
        if (groupId == null) return
        scope.launch {
            suspendLoadGroupConfig(groupId, forceRefresh)
        }
    }

    /**
     * Maps the loaded [GroupExpenseConfig] into UI state, resolves user preferences
     * (last-used currency, payment method, category), and emits post-config actions.
     */
    // Single sequential state-assembly function: each `copy(...)` field is a distinct
    // mapping from the loaded config; splitting would obscure the data-flow with no benefit.
    @Suppress("LongMethod")
    internal suspend fun applyConfig(
        groupId: String,
        config: GroupExpenseConfig
    ) {
        val defaults = resolveDefaults(groupId, config)

        allSubunits = config.subunits
        val memberIds = config.group.members
        val memberProfiles = getMemberProfilesUseCase(memberIds)
        val currentUserId = authenticationService.currentUserId()
        val groupMembers = userUiMapper.toMemberOptions(
            memberIds = memberIds,
            memberProfiles = memberProfiles,
            currentUserId = currentUserId
        )
        val initialSplits = addExpenseSplitMapper.buildInitialSplits(
            memberIds = memberIds,
            shares = emptyList(),
            currencyCode = defaults.initialCurrency.code,
            memberProfiles = memberProfiles,
            currentUserId = currentUserId
        )
        val userSubunitOptions = filterSubunitsForMember(currentUserId)

        val isAiCapable = receiptExtractionService.capability() == ExtractionCapability.ON_DEVICE_AI ||
            _uiState.value.isAiCapable
        val aiQuota = featureGateService.observeAiReceiptQuota().first()
        val aiQuotaUi = aiReceiptQuotaUiMapper.mapQuotaToUiModel(aiQuota)
        val manualReceiptQuota = featureGateService.observeManualReceiptQuota().first()
        val manualReceiptQuotaUi = manualReceiptQuotaUiMapper.mapQuotaToUiModel(manualReceiptQuota)
        val effectiveAiMode = resolveEffectiveAiMode(isAiCapable, aiQuota.canScan)
        val currentMillis = System.currentTimeMillis()
        val formattedDate = addExpenseUiMapper.formatExpenseDateForDisplay(currentMillis)

        _uiState.update {
            it.copy(
                isLoading = it.isEditMode && it.isLoading,
                isConfigLoaded = true,
                configLoadFailed = false,
                loadedGroupId = groupId,
                isAiCapable = isAiCapable,
                isAiModeActive = effectiveAiMode,
                isAiGated = aiQuotaUi.isAiGated,
                isAiProFeature = aiQuotaUi.isAiProFeature,
                aiRemainingScansLabel = aiQuotaUi.remainingScansLabel,
                isManualReceiptGated = manualReceiptQuotaUi.isManualReceiptGated,
                isManualReceiptProFeature = manualReceiptQuotaUi.isManualReceiptProFeature,
                manualReceiptRemainingLabel = manualReceiptQuotaUi.remainingAttachmentsLabel,
                currentStep = if (effectiveAiMode) AddExpenseStep.RECEIPT else AddExpenseStep.TITLE,
                groupName = config.group.name,
                groupContext = config.group.context,
                showAllCategories = false,
                currentUserId = currentUserId,
                expenseDateMillis = currentMillis,
                formattedExpenseDate = formattedDate,
                isExpenseDateValid = true,
                isExpenseDateModifiedByUser = false,
                groupCurrency = defaults.mappedGroupCurrency,
                availableCurrencies = defaults.mappedCurrencies,
                paymentMethods = defaults.reorderedPaymentMethods,
                fundingSources = defaults.mappedFundingSources,
                selectedFundingSource = defaults.defaultFundingSource,
                availableCategories = defaults.mappedCategories,
                availableSubcategories = defaults.availableSubcategories,
                availablePaymentStatuses = defaults.mappedPaymentStatuses,
                availableRecurrenceFrequencies = defaults.mappedRecurrenceFrequencies,
                selectedCurrency = defaults.initialCurrency,
                selectedPaymentMethod = defaults.defaultPaymentMethod,
                selectedCategory = defaults.defaultCategory,
                selectedPaymentStatus = defaults.defaultPaymentStatus,
                selectedRecurrenceFrequency = RecurrenceFrequency.NONE,
                showExchangeRateSection = defaults.isForeign,
                exchangeRateLabel = defaults.exchangeRateLabel,
                groupAmountLabel = defaults.groupAmountLabel,
                availableSplitTypes = defaults.mappedSplitTypes,
                selectedSplitType = defaults.defaultSplitType,
                splits = initialSplits,
                memberIds = memberIds.toImmutableList(),
                groupMembers = groupMembers,
                selectedPayerMemberId = currentUserId,
                contributionSubunitOptions = userSubunitOptions,
                error = null
            ).withStepClamped().let { updatedState ->
                updatedState.copy(initialFormSnapshot = updatedState.toFormSnapshot())
            }
        }

        emitPostConfigActions(
            defaults.isForeign,
            defaults.defaultPaymentMethod,
            config,
            memberIds,
            memberProfiles
        )
    }

    /**
     * Resolves whether AI auto-fill mode should be active.
     *
     * AI mode is suppressed in edit mode because the expense already exists, so
     * re-uploading a receipt to extract fields would be nonsensical and would
     * cause a FOUC where the wizard briefly opens on the RECEIPT step before
     * the mapper restores TITLE as the current step.
     */
    private fun resolveEffectiveAiMode(isAiCapable: Boolean, isAiEnabled: Boolean): Boolean =
        isAiCapable && isAiEnabled && !_uiState.value.isEditMode

    private suspend fun resolveDefaults(
        groupId: String,
        config: GroupExpenseConfig
    ): ConfigDefaults {
        val lastUsedCode = getGroupLastUsedCurrencyUseCase(groupId).firstOrNull()
        val recentPaymentMethodIds =
            getGroupLastUsedPaymentMethodUseCase(groupId).firstOrNull() ?: emptyList()
        val recentCategoryIds =
            getGroupLastUsedCategoryUseCase(groupId).firstOrNull() ?: emptyList()

        return resolveDefaultSelections(
            config,
            lastUsedCode,
            recentPaymentMethodIds,
            recentCategoryIds
        )
    }

    /**
     * Filters cached group subunits to only those where [memberId] belongs.
     */
    fun filterSubunitsForMember(memberId: String?): ImmutableList<SubunitOptionUiModel> =
        filterSubunitsByMember(memberId, allSubunits)

    /**
     * Filters subunits from the config to only those where the current user is a member,
     * returning them as [SubunitOptionUiModel]s for the contribution scope picker.
     */
    internal fun filterSubunitsForCurrentUser(
        currentUserId: String?,
        config: GroupExpenseConfig
    ): ImmutableList<SubunitOptionUiModel> =
        filterSubunitsByMember(currentUserId, config.subunits)

    /**
     * Maps domain config into UI option lists and resolves default selections
     * based on last-used preferences (MRU reordering).
     */
    // Sequential enum/config → UI-model mapping with preference resolution;
    // length is proportional to the number of option categories
    @Suppress("LongMethod")
    internal fun resolveDefaultSelections(
        config: GroupExpenseConfig,
        lastUsedCode: String?,
        recentPaymentMethodIds: List<String>,
        recentCategoryIds: List<String>
    ): ConfigDefaults {
        val mappedCurrencies = addExpenseOptionsMapper.mapCurrencies(config.availableCurrencies)
        val mappedGroupCurrency = addExpenseOptionsMapper.mapCurrency(config.groupCurrency)
        val groupContext = config.group.context
        val paymentDefaults = resolvePaymentDefaults(recentPaymentMethodIds, groupContext)

        val mappedCategories = addExpenseOptionsMapper.mapCategoriesForContext(
            context = groupContext,
            showAll = false
        )
        val defaultCategory = resolveDefaultCategory(mappedCategories, recentCategoryIds)
        val defaultCategoryEnum = defaultCategory?.id?.let { catId ->
            runCatching { ExpenseCategory.fromString(catId) }.getOrNull()
        } ?: ExpenseCategory.OTHER
        val availableSubcategories = addExpenseOptionsMapper.mapSubcategories(
            category = defaultCategoryEnum,
            context = groupContext,
            showAll = false
        )

        val initialCurrencyDomain =
            config.availableCurrencies.find { it.code == lastUsedCode }
                ?: config.groupCurrency
        val initialCurrency = addExpenseOptionsMapper.mapCurrency(initialCurrencyDomain)

        val isForeign = initialCurrency.code != mappedGroupCurrency.code
        val exchangeRateLabel = if (isForeign) {
            addExpenseOptionsMapper.buildExchangeRateLabel(mappedGroupCurrency, initialCurrency)
        } else {
            ""
        }
        val groupAmountLabel = addExpenseOptionsMapper.buildGroupAmountLabel(mappedGroupCurrency)

        val mappedSplitTypes = addExpenseOptionsMapper.mapSplitTypes(SplitType.entries)
        val defaultSplitType =
            mappedSplitTypes.find { it.id == SplitType.EQUAL.name }
                ?: mappedSplitTypes.firstOrNull()

        val mappedFundingSources = addExpenseOptionsMapper.mapFundingSources(PayerType.entries)
        val defaultFundingSource = resolveDefaultFundingSource(config, mappedFundingSources)

        return ConfigDefaults(
            mappedCurrencies = mappedCurrencies,
            mappedGroupCurrency = mappedGroupCurrency,
            reorderedPaymentMethods = paymentDefaults.reorderedPaymentMethods,
            defaultPaymentMethod = paymentDefaults.defaultPaymentMethod,
            mappedFundingSources = mappedFundingSources,
            defaultFundingSource = defaultFundingSource,
            mappedCategories = mappedCategories,
            availableSubcategories = availableSubcategories,
            defaultCategory = defaultCategory,
            mappedPaymentStatuses = paymentDefaults.mappedPaymentStatuses,
            defaultPaymentStatus = paymentDefaults.defaultPaymentStatus,
            mappedRecurrenceFrequencies = paymentDefaults.mappedRecurrenceFrequencies,
            initialCurrency = initialCurrency,
            isForeign = isForeign,
            exchangeRateLabel = exchangeRateLabel,
            groupAmountLabel = groupAmountLabel,
            mappedSplitTypes = mappedSplitTypes,
            defaultSplitType = defaultSplitType
        )
    }

    private fun resolveDefaultCategory(
        mappedCategories: ImmutableList<CategoryUiModel>,
        recentCategoryIds: List<String>
    ): CategoryUiModel? = recentCategoryIds.firstOrNull()?.let { lastId ->
        mappedCategories.find { it.id == lastId }
    } ?: mappedCategories.find { it.id == ExpenseCategory.OTHER.name }
        ?: mappedCategories.lastOrNull()

    private fun resolvePaymentDefaults(
        recentPaymentMethodIds: List<String>,
        groupContext: GroupContext
    ): PaymentDefaults {
        val mappedPaymentMethods = addExpenseOptionsMapper.mapPaymentMethods(
            PaymentMethod.orderedForContext(groupContext)
        )
        val reorderedPaymentMethods =
            reorderByRecent(mappedPaymentMethods, recentPaymentMethodIds) { it.id }
        val defaultPaymentMethod =
            recentPaymentMethodIds.firstOrNull()?.let { lastId ->
                reorderedPaymentMethods.find { it.id == lastId }
            } ?: reorderedPaymentMethods.find { it.id == PaymentMethod.DEBIT_CARD.name }
                ?: reorderedPaymentMethods.firstOrNull()
        val defaultPaymentMethodEnum = defaultPaymentMethod?.id?.let {
            runCatching { PaymentMethod.fromString(it) }.getOrNull()
        }
        val mappedPaymentStatuses = addExpenseOptionsMapper.mapPaymentStatuses(
            PaymentStatus.entries,
            defaultPaymentMethodEnum
        )
        val defaultPaymentStatus =
            mappedPaymentStatuses.find { it.id == PaymentStatus.FINISHED.name }
                ?: mappedPaymentStatuses.firstOrNull()
        val defaultPaymentStatusEnum = defaultPaymentStatus?.id?.let {
            runCatching { PaymentStatus.fromString(it) }.getOrNull()
        }
        val mappedRecurrenceFrequencies = availableRecurrenceFrequencies(
            paymentMethod = defaultPaymentMethodEnum,
            paymentStatus = defaultPaymentStatusEnum
        )
        return PaymentDefaults(
            reorderedPaymentMethods = reorderedPaymentMethods,
            defaultPaymentMethod = defaultPaymentMethod,
            mappedPaymentStatuses = mappedPaymentStatuses,
            defaultPaymentStatus = defaultPaymentStatus,
            mappedRecurrenceFrequencies = mappedRecurrenceFrequencies
        )
    }

    private data class PaymentDefaults(
        val reorderedPaymentMethods: ImmutableList<PaymentMethodUiModel>,
        val defaultPaymentMethod: PaymentMethodUiModel?,
        val mappedPaymentStatuses: ImmutableList<PaymentStatusUiModel>,
        val defaultPaymentStatus: PaymentStatusUiModel?,
        val mappedRecurrenceFrequencies: ImmutableList<RecurrenceFrequency>
    )

    /**
     * Emits post-config actions via [postConfigCallback] — exchange rate fetching
     * and entity split initialization.
     */
    internal fun emitPostConfigActions(
        isForeign: Boolean,
        defaultPaymentMethod: PaymentMethodUiModel?,
        config: GroupExpenseConfig,
        memberIds: List<String>,
        memberProfiles: Map<String, User>
    ) {
        if (!_uiState.value.isEditMode) {
            val isCash = defaultPaymentMethod?.let {
                try {
                    PaymentMethod.fromString(it.id) == PaymentMethod.CASH
                } catch (_: IllegalArgumentException) {
                    false
                }
            } ?: false

            if (isForeign) {
                if (isCash) {
                    postConfigCallback?.invoke(PostConfigAction.FetchCashRate)
                } else {
                    postConfigCallback?.invoke(PostConfigAction.FetchRate)
                }
            } else if (isCash) {
                // Same-currency CASH: fetch tranche preview for the "Funded from" section on AmountStep
                postConfigCallback?.invoke(PostConfigAction.FetchCashRate)
            }
        }

        if (config.subunits.isNotEmpty()) {
            postConfigCallback?.invoke(
                PostConfigAction.InitEntitySplits(
                    memberIds,
                    config.subunits,
                    memberProfiles
                )
            )
        } else {
            postConfigCallback?.invoke(PostConfigAction.ClearEntitySplits)
        }
    }

    /**
     * Holds all mapped option lists and default selections resolved from
     * [GroupExpenseConfig] and user preferences.
     */
    internal data class ConfigDefaults(
        val mappedCurrencies: ImmutableList<CurrencyUiModel>,
        val mappedGroupCurrency: CurrencyUiModel,
        val reorderedPaymentMethods: ImmutableList<PaymentMethodUiModel>,
        val defaultPaymentMethod: PaymentMethodUiModel?,
        val mappedFundingSources: ImmutableList<FundingSourceUiModel>,
        val defaultFundingSource: FundingSourceUiModel?,
        val mappedCategories: ImmutableList<CategoryUiModel>,
        val availableSubcategories: ImmutableList<SubcategoryUiModel>,
        val defaultCategory: CategoryUiModel?,
        val mappedPaymentStatuses: ImmutableList<PaymentStatusUiModel>,
        val defaultPaymentStatus: PaymentStatusUiModel?,
        val mappedRecurrenceFrequencies: ImmutableList<RecurrenceFrequency> = persistentListOf(),
        val initialCurrency: CurrencyUiModel,
        val isForeign: Boolean,
        val exchangeRateLabel: String,
        val groupAmountLabel: String,
        val mappedSplitTypes: ImmutableList<SplitTypeUiModel>,
        val defaultSplitType: SplitTypeUiModel?
    )
}

private fun filterSubunitsByMember(
    memberId: String?,
    subunits: List<Subunit>
): ImmutableList<SubunitOptionUiModel> =
    subunits
        .filter { memberId != null && memberId in it.memberIds }
        .map { SubunitOptionUiModel(id = it.id, name = it.name) }
        .toImmutableList()

private fun <T> reorderByRecent(
    items: List<T>,
    recentIds: List<String>,
    idSelector: (T) -> String
): ImmutableList<T> {
    val recentIdSet = recentIds.toSet()
    val recent = recentIds.mapNotNull { id -> items.find { idSelector(it) == id } }
    val rest = items.filter { idSelector(it) !in recentIdSet }
    return (recent + rest).toImmutableList()
}

private fun resolveDefaultFundingSource(
    config: GroupExpenseConfig,
    mappedFundingSources: List<FundingSourceUiModel>
): FundingSourceUiModel? {
    val defaultPayerType = if (config.hasManualPocketContributions) {
        PayerType.GROUP
    } else {
        PayerType.USER
    }
    return mappedFundingSources.find { it.id == defaultPayerType.name }
        ?: mappedFundingSources.firstOrNull()
}
