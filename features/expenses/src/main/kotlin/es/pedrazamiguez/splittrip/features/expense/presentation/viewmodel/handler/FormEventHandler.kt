package es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewPrompt
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewType
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.SubunitOptionUiModel
import es.pedrazamiguez.splittrip.core.designsystem.telemetry.trackLimitGateBlocked
import es.pedrazamiguez.splittrip.core.logging.MonetizationTelemetry
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.enums.ExpenseCategory
import es.pedrazamiguez.splittrip.domain.enums.ExpenseSubcategory
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.model.ReceiptAttachment
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.service.featuregate.GatedLimit
import es.pedrazamiguez.splittrip.domain.service.featuregate.ManualReceiptQuota
import es.pedrazamiguez.splittrip.domain.usecase.expense.AttachReceiptUseCase
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseOptionsUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ManualReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.availableRecurrenceFrequencies
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentStatusUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.action.AddExpenseUiAction
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Handles simple form field events that contain inline branching logic:
 * [SourceAmountChanged], [PaymentMethodSelected], [FundingSourceSelected],
 * [PaymentStatusSelected], [DueDateSelected], and other direct state updates.
 *
 * Cross-handler coordination (e.g., recalculating splits after amount changes)
 * is routed via [formPostCallback], following the same pattern as
 * [ConfigEventHandler]'s [PostConfigAction] callback.
 */
@Suppress("TooManyFunctions", "LongParameterList")
class FormEventHandler(
    private val addExpenseUiMapper: AddExpenseUiMapper,
    private val addExpenseOptionsUiMapper: AddExpenseOptionsUiMapper,
    private val attachReceiptUseCase: AttachReceiptUseCase,
    private val featureGateService: FeatureGateService,
    private val manualReceiptQuotaUiMapper: ManualReceiptQuotaUiMapper,
    private val telemetryTracker: TelemetryTracker
) : AddExpenseEventHandler {

    private lateinit var _uiState: MutableStateFlow<AddExpenseUiState>
    private lateinit var _actionsFlow: MutableSharedFlow<AddExpenseUiAction>
    private lateinit var _scope: CoroutineScope

    /**
     * Callback for post-form-update actions that require cross-handler communication.
     * Set by the ViewModel during initialization via [setFormPostCallback].
     */
    private var formPostCallback: ((FormPostAction) -> Unit)? = null
    private var onReceiptAttached: ((ReceiptAttachment) -> Unit)? = null

    private var attachReceiptJob: Job? = null
    private var quotaObserverJob: Job? = null

    fun startObservingManualReceiptQuota() {
        quotaObserverJob?.cancel()
        quotaObserverJob = _scope.launch {
            featureGateService.observeManualReceiptQuota().collectLatest { quota ->
                val quotaUi = manualReceiptQuotaUiMapper.mapQuotaToUiModel(quota)
                _uiState.update { state ->
                    state.copy(
                        isManualReceiptGated = quotaUi.isManualReceiptGated,
                        isManualReceiptProFeature = quotaUi.isManualReceiptProFeature,
                        manualReceiptRemainingLabel = quotaUi.remainingAttachmentsLabel
                    )
                }
            }
        }
    }

    fun handleRequestReceiptPicker() {
        if (_uiState.value.isAiModeActive) {
            _scope.launch {
                _actionsFlow.emit(AddExpenseUiAction.OpenReceiptPickerSource)
            }
            return
        }
        _scope.launch {
            val quota = featureGateService.observeManualReceiptQuota().first()
            if (!quota.canAttach) {
                handleManualReceiptQuotaBlocked(quota)
            } else {
                _actionsFlow.emit(AddExpenseUiAction.OpenReceiptPickerSource)
            }
        }
    }

    override fun bind(
        stateFlow: MutableStateFlow<AddExpenseUiState>,
        actionsFlow: MutableSharedFlow<AddExpenseUiAction>,
        scope: CoroutineScope
    ) {
        _uiState = stateFlow
        _actionsFlow = actionsFlow
        _scope = scope
    }

    /**
     * Registers the callback the ViewModel uses to route post-form-update actions
     * to the appropriate sibling handlers.
     */
    fun setFormPostCallback(callback: (FormPostAction) -> Unit) {
        formPostCallback = callback
    }

    /**
     * Registers the callback for receipt attachment success.
     */
    fun setOnReceiptAttached(callback: (ReceiptAttachment) -> Unit) {
        onReceiptAttached = callback
    }

    fun handleTitleChanged(title: String) {
        _uiState.update {
            it.copy(
                expenseTitle = title,
                isTitleValid = title.isNotBlank(),
                error = null
            )
        }
    }

    fun handleSourceAmountChanged(amount: String) {
        val isValid = validateAmountInput(amount)
        _uiState.update {
            it.copy(
                sourceAmount = amount,
                isAmountValid = isValid,
                error = null
            )
        }
        val state = _uiState.value
        val isCash = state.selectedPaymentMethod?.id?.let {
            try {
                PaymentMethod.fromString(it) == PaymentMethod.CASH
            } catch (_: IllegalArgumentException) {
                false
            }
        } ?: false
        formPostCallback?.invoke(
            FormPostAction.RecalculateAfterAmount(
                isExchangeRateLocked = state.isExchangeRateLocked,
                isCash = isCash
            )
        )
    }

    fun handlePaymentMethodSelected(methodId: String) {
        val currentState = _uiState.value
        val selectedMethod = currentState.paymentMethods
            .find { it.id == methodId } ?: return

        val selectedPaymentMethodEnum = runCatching { PaymentMethod.fromString(selectedMethod.id) }.getOrNull()
        val isCash = selectedPaymentMethodEnum == PaymentMethod.CASH
        val updatedAvailablePaymentStatuses = addExpenseOptionsUiMapper.mapPaymentStatuses(
            statuses = PaymentStatus.entries,
            paymentMethod = selectedPaymentMethodEnum,
            isEditMode = currentState.isEditMode
        )
        val newSelectedPaymentStatus = resolvePaymentStatusOnMethodChange(
            isCash = isCash,
            currentStatus = currentState.selectedPaymentStatus,
            availableStatuses = updatedAvailablePaymentStatuses
        )
        val showDueDate = newSelectedPaymentStatus?.id in DUE_DATE_STATUS_IDS
        val isCancelled = newSelectedPaymentStatus?.id == PaymentStatus.CANCELLED.name
        val recurrenceState = resolveRecurrenceSelection(
            paymentMethod = selectedPaymentMethodEnum,
            paymentStatusId = newSelectedPaymentStatus?.id,
            currentSelection = currentState.selectedRecurrenceFrequency
        )

        _uiState.update {
            it.copy(
                selectedPaymentMethod = selectedMethod,
                availablePaymentStatuses = updatedAvailablePaymentStatuses,
                selectedPaymentStatus = newSelectedPaymentStatus,
                availableRecurrenceFrequencies = recurrenceState.available,
                selectedRecurrenceFrequency = recurrenceState.selected,
                showDueDateSection = showDueDate,
                dueDateMillis = if (showDueDate) it.dueDateMillis else null,
                formattedDueDate = if (showDueDate) it.formattedDueDate else "",
                showRefundDateSection = isCancelled,
                refundDateMillis = if (isCancelled) it.refundDateMillis else null,
                formattedRefundDate = if (isCancelled) it.formattedRefundDate else ""
            )
        }

        val isGroupPocket = resolveIsGroupPocket(_uiState.value.selectedFundingSource?.id)
        formPostCallback?.invoke(FormPostAction.PaymentMethodChanged(isCash, isGroupPocket))
    }

    private fun resolveIsGroupPocket(fundingSourceId: String?): Boolean =
        fundingSourceId?.let {
            runCatching { PayerType.fromString(it) }.getOrDefault(PayerType.GROUP) == PayerType.GROUP
        } ?: true

    private fun resolveRecurrenceSelection(
        paymentMethod: PaymentMethod?,
        paymentStatusId: String?,
        currentSelection: RecurrenceFrequency
    ): RecurrenceSelectionState {
        val statusEnum = paymentStatusId?.let { runCatching { PaymentStatus.fromString(it) }.getOrNull() }
        val available = availableRecurrenceFrequencies(
            paymentMethod = paymentMethod,
            paymentStatus = statusEnum
        )
        val selected = if (currentSelection in available) currentSelection else RecurrenceFrequency.NONE
        return RecurrenceSelectionState(available = available, selected = selected)
    }

    private data class RecurrenceSelectionState(
        val available: ImmutableList<RecurrenceFrequency>,
        val selected: RecurrenceFrequency
    )

    private companion object {
        val DUE_DATE_STATUS_IDS = setOf(PaymentStatus.SCHEDULED.name, PaymentStatus.REFUNDABLE.name)
    }

    fun handleFundingSourceSelected(fundingSourceId: String) {
        val selectedSource = _uiState.value.fundingSources
            .find { it.id == fundingSourceId } ?: return
        val isUserMoney = fundingSourceId == PayerType.USER.name
        _uiState.update {
            it.copy(
                selectedFundingSource = selectedSource,
                selectedPayerMemberId = if (isUserMoney) it.selectedPayerMemberId else it.currentUserId,
                contributionScope = if (isUserMoney) it.contributionScope else PayerType.USER,
                selectedContributionSubunitId = if (isUserMoney) {
                    it.selectedContributionSubunitId
                } else {
                    null
                }
            ).withStepClamped()
        }
        formPostCallback?.invoke(FormPostAction.FundingSourceChanged(isGroupPocket = !isUserMoney))
    }

    fun handlePayerMemberSelected(
        userId: String,
        subunitOptions: ImmutableList<SubunitOptionUiModel>
    ) {
        val currentState = _uiState.value
        if (currentState.groupMembers.none { it.userId == userId }) return

        val keepSubunitSelection = currentState.contributionScope == PayerType.SUBUNIT &&
            currentState.selectedContributionSubunitId != null &&
            subunitOptions.any { it.id == currentState.selectedContributionSubunitId }

        val nextScope = if (currentState.contributionScope == PayerType.SUBUNIT && !keepSubunitSelection) {
            PayerType.USER
        } else {
            currentState.contributionScope
        }
        val nextSubunitId = if (keepSubunitSelection) {
            currentState.selectedContributionSubunitId
        } else {
            null
        }

        _uiState.update {
            it.copy(
                selectedPayerMemberId = userId,
                contributionSubunitOptions = subunitOptions,
                contributionScope = nextScope,
                selectedContributionSubunitId = nextSubunitId
            )
        }
        formPostCallback?.invoke(FormPostAction.PayerMemberChanged)
    }

    fun handleContributionScopeSelected(scope: PayerType, subunitId: String?) {
        _uiState.update {
            it.copy(
                contributionScope = scope,
                selectedContributionSubunitId = subunitId
            )
        }
    }

    fun handleCategorySelected(categoryId: String) {
        val categoryEnum = runCatching { ExpenseCategory.fromString(categoryId) }.getOrNull() ?: return
        val currentState = _uiState.value
        val existingMatch = currentState.availableCategories.find { it.id == categoryId }
        val nextShowAll = existingMatch == null || currentState.showAllCategories
        val updatedCategories = addExpenseOptionsUiMapper.mapCategoriesForContext(
            context = currentState.groupContext,
            showAll = nextShowAll,
            alwaysInclude = if (existingMatch == null) null else categoryEnum
        )
        val selectedCategory = updatedCategories.find { it.id == categoryEnum.name } ?: return
        val availableSubcategories = addExpenseOptionsUiMapper.mapSubcategories(
            category = categoryEnum,
            context = currentState.groupContext,
            showAll = nextShowAll
        )

        _uiState.update {
            it.copy(
                showAllCategories = nextShowAll,
                availableCategories = updatedCategories,
                selectedCategory = selectedCategory,
                selectedSubcategory = null,
                availableSubcategories = availableSubcategories
            )
        }
    }

    fun handleToggleShowAllCategories() {
        val currentState = _uiState.value
        val nextShowAll = !currentState.showAllCategories
        val currentCategoryEnum = currentState.selectedCategory?.id?.let { catId ->
            runCatching { ExpenseCategory.fromString(catId) }.getOrNull()
        }
        val categoryAppliesToContext = currentCategoryEnum?.appliesTo(currentState.groupContext) ?: true
        val effectiveCategoryEnum = if (!nextShowAll && !categoryAppliesToContext) {
            ExpenseCategory.OTHER
        } else {
            currentCategoryEnum
        }

        val updatedCategories = addExpenseOptionsUiMapper.mapCategoriesForContext(
            context = currentState.groupContext,
            showAll = nextShowAll,
            alwaysInclude = effectiveCategoryEnum.takeIf { nextShowAll }
        )
        val effectiveSelectedCategory = if (!nextShowAll && !categoryAppliesToContext) {
            updatedCategories.find { it.id == ExpenseCategory.OTHER.name } ?: updatedCategories.lastOrNull()
        } else {
            currentState.selectedCategory
        }

        val currentSubcategory = currentState.selectedSubcategory
        val subcategoryAppliesToContext =
            currentSubcategory?.subcategory?.appliesTo(currentState.groupContext) == true
        val keepSelectedSubcategory =
            currentSubcategory != null && (nextShowAll || (categoryAppliesToContext && subcategoryAppliesToContext))
        val effectiveSelectedSubcategory = currentSubcategory.takeIf { keepSelectedSubcategory }

        val updatedSubcategories = if (effectiveCategoryEnum != null) {
            addExpenseOptionsUiMapper.mapSubcategories(
                category = effectiveCategoryEnum,
                context = currentState.groupContext,
                showAll = nextShowAll,
                alwaysInclude = effectiveSelectedSubcategory?.subcategory
            )
        } else {
            currentState.availableSubcategories
        }

        _uiState.update {
            it.copy(
                showAllCategories = nextShowAll,
                availableCategories = updatedCategories,
                selectedCategory = effectiveSelectedCategory,
                selectedSubcategory = effectiveSelectedSubcategory,
                availableSubcategories = updatedSubcategories
            )
        }
    }

    @Suppress("ReturnCount")
    fun handleSubcategorySelected(subcategoryId: String?) {
        if (subcategoryId == null) {
            _uiState.update { it.copy(selectedSubcategory = null) }
            return
        }
        val currentState = _uiState.value
        val existingMatch = currentState.availableSubcategories
            .find { it.subcategory.name.equals(subcategoryId, ignoreCase = true) }
        if (existingMatch != null) {
            _uiState.update { it.copy(selectedSubcategory = existingMatch) }
            return
        }

        val currentCategoryEnum = currentState.selectedCategory?.id
            ?.let { runCatching { ExpenseCategory.fromString(it) }.getOrNull() }
            ?: return
        val subcategoryEnum = runCatching { ExpenseSubcategory.fromString(subcategoryId) }
            .getOrNull()
            ?.takeIf { it != ExpenseSubcategory.UNSPECIFIED && it.parentCategory == currentCategoryEnum }
            ?: return

        val nextShowAll = currentState.showAllCategories || !subcategoryEnum.appliesTo(currentState.groupContext)
        val updatedCategories = addExpenseOptionsUiMapper.mapCategoriesForContext(
            context = currentState.groupContext,
            showAll = nextShowAll,
            alwaysInclude = currentCategoryEnum
        )
        val updatedSubcategories = addExpenseOptionsUiMapper.mapSubcategories(
            category = currentCategoryEnum,
            context = currentState.groupContext,
            showAll = nextShowAll,
            alwaysInclude = subcategoryEnum
        )
        val selectedSubcategory = updatedSubcategories.find { it.subcategory == subcategoryEnum } ?: return

        _uiState.update {
            it.copy(
                showAllCategories = nextShowAll,
                availableCategories = updatedCategories,
                availableSubcategories = updatedSubcategories,
                selectedSubcategory = selectedSubcategory
            )
        }
    }

    fun handleVendorChanged(vendor: String) {
        _uiState.update { it.copy(vendor = vendor) }
    }

    fun handleNotesChanged(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }

    fun handlePaymentStatusSelected(statusId: String) {
        val selectedStatus = _uiState.value.availablePaymentStatuses
            .find { it.id == statusId } ?: return
        val isScheduled = statusId == PaymentStatus.SCHEDULED.name
        val isRefundable = statusId == PaymentStatus.REFUNDABLE.name
        val isCancelled = statusId == PaymentStatus.CANCELLED.name
        val showDueDate = isScheduled || isRefundable
        val defaultRefundDateMillis = if (isCancelled) {
            _uiState.value.refundDateMillis ?: System.currentTimeMillis()
        } else {
            null
        }
        val formattedRefundDate = if (defaultRefundDateMillis != null) {
            addExpenseUiMapper.formatRefundDateForDisplay(defaultRefundDateMillis)
        } else {
            ""
        }
        val currentPaymentMethodEnum = _uiState.value.selectedPaymentMethod?.id?.let {
            runCatching { PaymentMethod.fromString(it) }.getOrNull()
        }
        _uiState.update {
            val recurrenceState = resolveRecurrenceSelection(
                paymentMethod = currentPaymentMethodEnum,
                paymentStatusId = selectedStatus.id,
                currentSelection = it.selectedRecurrenceFrequency
            )
            it.copy(
                selectedPaymentStatus = selectedStatus,
                availableRecurrenceFrequencies = recurrenceState.available,
                selectedRecurrenceFrequency = recurrenceState.selected,
                showDueDateSection = showDueDate,
                dueDateMillis = if (showDueDate) it.dueDateMillis else null,
                formattedDueDate = if (showDueDate) it.formattedDueDate else "",
                isDueDateValid = true,
                showRefundDateSection = isCancelled,
                refundDateMillis = defaultRefundDateMillis,
                formattedRefundDate = formattedRefundDate
            )
        }
    }

    fun handleRecurrenceFrequencySelected(frequency: RecurrenceFrequency) {
        _uiState.update {
            it.copy(selectedRecurrenceFrequency = frequency)
        }
    }

    fun handleRefundDateSelected(dateMillis: Long) {
        val formattedDate = addExpenseUiMapper.formatRefundDateForDisplay(dateMillis)
        _uiState.update {
            it.copy(
                refundDateMillis = dateMillis,
                formattedRefundDate = formattedDate
            )
        }
    }

    fun handleDueDateSelected(dateMillis: Long) {
        val formattedDate = addExpenseUiMapper.formatDueDateForDisplay(dateMillis)
        _uiState.update {
            it.copy(
                dueDateMillis = dateMillis,
                formattedDueDate = formattedDate,
                isDueDateValid = true
            )
        }
    }

    fun handleExpenseDateSelected(dateMillis: Long) {
        val isValid = dateMillis <= System.currentTimeMillis()
        val formattedDate = addExpenseUiMapper.formatExpenseDateForDisplay(dateMillis)
        _uiState.update {
            it.copy(
                expenseDateMillis = dateMillis,
                formattedExpenseDate = formattedDate,
                isExpenseDateValid = isValid,
                isExpenseDateModifiedByUser = true,
                error = if (!isValid) UiText.StringResource(R.string.expense_error_date_future) else null
            )
        }
    }

    fun handleReceiptImageChanged(uri: String?) {
        attachReceiptJob?.cancel()
        if (uri == null) {
            _uiState.update { it.copy(receiptUri = null, receiptAttachment = null) }
            return
        }
        // Copy + compress the file asynchronously so the UI thread is not blocked.
        // The state is updated when the use case resolves; if it fails a pill error is shown.
        attachReceiptJob = _scope.launch {
            if (!_uiState.value.isAiModeActive) {
                val quota = featureGateService.observeManualReceiptQuota().first()
                if (!quota.canAttach) {
                    handleManualReceiptQuotaBlocked(quota)
                    return@launch
                }
            }
            attachReceiptUseCase(uri)
                .onSuccess { attachment ->
                    _uiState.update {
                        it.copy(
                            receiptUri = attachment.localUri,
                            receiptAttachment = attachment
                        )
                    }
                    onReceiptAttached?.invoke(attachment)
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    Timber.e(e, "Failed to attach receipt from URI: $uri")
                    _actionsFlow.emit(
                        AddExpenseUiAction.ShowError(UiText.StringResource(R.string.add_expense_receipt_attach_error))
                    )
                }
        }
    }

    private suspend fun handleManualReceiptQuotaBlocked(quota: ManualReceiptQuota) {
        telemetryTracker.trackLimitGateBlocked(
            limit = GatedLimit.MANUAL_RECEIPT_MONTHLY_ATTACHMENTS,
            entryPoint = MonetizationTelemetry.GateEntryPoint.MANUAL_RECEIPT_ATTACH,
            upgradePrompted = quota.requiresUpgrade
        )
        if (quota.requiresUpgrade) {
            _actionsFlow.emit(
                AddExpenseUiAction.ShowProFeaturePreview(
                    ProFeaturePreviewPrompt(
                        previewType = ProFeaturePreviewType.UNLIMITED_RECEIPTS,
                        entrySource = MonetizationTelemetry.EntrySource.MANUAL_RECEIPT_ATTACHMENT
                    )
                )
            )
        } else {
            _actionsFlow.emit(
                AddExpenseUiAction.ShowPill(manualReceiptQuotaUiMapper.mapBlockedMessage(quota))
            )
        }
    }

    private fun resolvePaymentStatusOnMethodChange(
        isCash: Boolean,
        currentStatus: PaymentStatusUiModel?,
        availableStatuses: List<PaymentStatusUiModel>
    ): PaymentStatusUiModel? {
        val shouldReset = isCash && currentStatus?.id == PaymentStatus.SCHEDULED.name
        return if (shouldReset) {
            availableStatuses.find { it.id == PaymentStatus.FINISHED.name } ?: availableStatuses.firstOrNull()
        } else {
            availableStatuses.find { it.id == currentStatus?.id } ?: currentStatus
        }
    }
}
