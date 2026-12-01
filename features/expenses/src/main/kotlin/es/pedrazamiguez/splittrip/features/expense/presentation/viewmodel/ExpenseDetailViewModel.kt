package es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.pedrazamiguez.splittrip.core.common.constant.AppConstants
import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.exception.TerminalDownloadException
import es.pedrazamiguez.splittrip.domain.model.CashWithdrawal
import es.pedrazamiguez.splittrip.domain.model.Expense
import es.pedrazamiguez.splittrip.domain.model.ReceiptAttachment
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.ExchangeRateCalculationService
import es.pedrazamiguez.splittrip.domain.service.RemainderDistributionService
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetCashWithdrawalsByIdsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.DeleteExpenseUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.DownloadReceiptUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetExpenseByIdFlowUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.StopExpenseRecurrenceUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.UpdateExpenseUseCase
import es.pedrazamiguez.splittrip.domain.usecase.group.GetGroupByIdLocalUseCase
import es.pedrazamiguez.splittrip.domain.usecase.subunit.GetGroupSubunitsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetMemberProfilesUseCase
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ExpenseDetailUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.action.ExpenseDetailUiAction
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.event.ExpenseDetailUiEvent
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.ExpenseDetailUiState
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * ViewModel for the Expense Detail screen.
 *
 * Mirrors the `_groupId`-gated `flatMapLatest + stateIn` pattern used in
 * [GroupDetailViewModel]: the expense ID is pushed via [setExpenseId], which
 * gates the reactive load. Deletion is handled by [DeleteExpenseUseCase] and
 * reported as a [ExpenseDetailUiAction.DeleteSuccess] side-effect so the
 * Feature can navigate back.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList")
class ExpenseDetailViewModel(
    private val getExpenseByIdFlowUseCase: GetExpenseByIdFlowUseCase,
    private val getMemberProfilesUseCase: GetMemberProfilesUseCase,
    private val getCashWithdrawalsByIdsUseCase: GetCashWithdrawalsByIdsUseCase,
    private val getGroupSubunitsUseCase: GetGroupSubunitsUseCase,
    private val deleteExpenseUseCase: DeleteExpenseUseCase,
    private val downloadReceiptUseCase: DownloadReceiptUseCase,
    private val updateExpenseUseCase: UpdateExpenseUseCase,
    private val stopExpenseRecurrenceUseCase: StopExpenseRecurrenceUseCase,
    private val authenticationService: AuthenticationService,
    private val expenseDetailUiMapper: ExpenseDetailUiMapper,
    private val getGroupByIdLocalUseCase: GetGroupByIdLocalUseCase,
    private val exchangeRateCalculationService: ExchangeRateCalculationService,
    private val remainderDistributionService: RemainderDistributionService,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    companion object {
        internal const val SYNC_WAIT_TIMEOUT_MS = 5_000L
    }

    private class ExpenseMetadataCache {
        var cachedUserIds: Set<String> = emptySet()
        var cachedProfiles: Map<String, User> = emptyMap()
        var cachedWithdrawalIds: Set<String> = emptySet()
        var cachedWithdrawals: Map<String, CashWithdrawal> = emptyMap()
        var cachedSubunitGroupId: String = ""
        var cachedSubunits: Map<String, String> = emptyMap()
    }

    private val downloadJobs = ConcurrentHashMap<String, Job>()
    private val failedDownloads = ConcurrentHashMap.newKeySet<String>()

    private val _expenseId = MutableStateFlow("")

    private val _actions = Channel<ExpenseDetailUiAction>(Channel.BUFFERED)
    val actions = _actions.receiveAsFlow()

    val uiState: StateFlow<ExpenseDetailUiState> = _expenseId
        .filter { it.isNotBlank() }
        .flatMapLatest { expenseId ->
            observeExpenseState(expenseId)
        }
        .catch { e ->
            Timber.e(e, "Fatal error in ExpenseDetailViewModel flow")
            _actions.send(
                ExpenseDetailUiAction.ShowError(
                    UiText.StringResource(R.string.expense_detail_error_loading)
                )
            )
            emit(ExpenseDetailUiState(isLoading = false, hasError = true))
        }
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = AppConstants.FLOW_RETENTION_TIME,
                replayExpirationMillis = AppConstants.FLOW_REPLAY_EXPIRATION
            ),
            initialValue = ExpenseDetailUiState()
        )

    private fun observeExpenseState(expenseId: String): Flow<ExpenseDetailUiState> {
        var hasLoadedExpense = false
        val cache = ExpenseMetadataCache()

        return getExpenseByIdFlowUseCase(expenseId)
            // Ignore consecutive null emissions from unrelated Room table invalidations
            // so the sync wait window is not reset while waiting for the notified expense.
            .distinctUntilChanged { old, new -> old == null && new == null }
            .transformLatest { expense ->
                if (expense == null) {
                    if (!hasLoadedExpense) {
                        emit(ExpenseDetailUiState(isLoading = true))
                        delay(SYNC_WAIT_TIMEOUT_MS)
                    }
                    emit(ExpenseDetailUiState(isLoading = false, hasError = true))
                    return@transformLatest
                }

                hasLoadedExpense = true
                emit(buildLoadedUiState(expenseId = expenseId, expense = expense, cache = cache))
            }
    }

    private suspend fun buildLoadedUiState(
        expenseId: String,
        expense: Expense,
        cache: ExpenseMetadataCache
    ): ExpenseDetailUiState {
        val attachment = expense.receiptAttachment
        if (shouldDownloadPdf(attachment) && !failedDownloads.contains(expense.id)) {
            triggerReceiptDownload(expense.id, attachment?.remoteUrl.orEmpty())
        }

        resolveMemberProfiles(expenseId = expenseId, expense = expense, cache = cache)
        val currentUserId = authenticationService.currentUserId()
        resolveWithdrawals(expenseId = expenseId, expense = expense, cache = cache)
        resolveSubunits(expenseId = expenseId, expense = expense, cache = cache)

        val group = try {
            getGroupByIdLocalUseCase(expense.groupId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Failed to fetch group locally for expense $expenseId")
            null
        }
        val groupMemberIds = group?.members ?: emptyList()
        val uiModel = expenseDetailUiMapper.map(
            expense = expense,
            memberProfiles = cache.cachedProfiles,
            currentUserId = currentUserId,
            withdrawalLookup = cache.cachedWithdrawals,
            subunitNameLookup = cache.cachedSubunits,
            groupMemberIds = groupMemberIds
        )
        return ExpenseDetailUiState(
            expense = uiModel,
            isLoading = false,
            isGroupArchived = group?.status == GroupStatus.ARCHIVED
        )
    }

    private suspend fun resolveMemberProfiles(
        expenseId: String,
        expense: Expense,
        cache: ExpenseMetadataCache
    ) {
        val allUserIds = buildSet {
            add(expense.createdBy)
            expense.payerId?.let { add(it) }
            expense.splits.forEach { add(it.userId) }
        }
        if (allUserIds == cache.cachedUserIds) return

        cache.cachedUserIds = allUserIds
        cache.cachedProfiles = try {
            getMemberProfilesUseCase(allUserIds.toList())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Failed to fetch member profiles for expense $expenseId")
            emptyMap()
        }
    }

    private suspend fun resolveWithdrawals(
        expenseId: String,
        expense: Expense,
        cache: ExpenseMetadataCache
    ) {
        val withdrawalIds = expense.cashTranches.map { it.withdrawalId }.toSet()
        if (withdrawalIds.isEmpty()) {
            cache.cachedWithdrawalIds = emptySet()
            cache.cachedWithdrawals = emptyMap()
            return
        }
        if (withdrawalIds == cache.cachedWithdrawalIds) return

        cache.cachedWithdrawalIds = withdrawalIds
        cache.cachedWithdrawals = try {
            getCashWithdrawalsByIdsUseCase(withdrawalIds.toList())
                .associateBy { it.id }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Failed to fetch withdrawals for expense $expenseId")
            emptyMap()
        }
    }

    private suspend fun resolveSubunits(
        expenseId: String,
        expense: Expense,
        cache: ExpenseMetadataCache
    ) {
        val needsSubunits = cache.cachedWithdrawals.values.any {
            it.withdrawalScope == PayerType.SUBUNIT && !it.subunitId.isNullOrBlank()
        } ||
            expense.splits.any { !it.subunitId.isNullOrBlank() }

        if (!needsSubunits) {
            cache.cachedSubunitGroupId = ""
            cache.cachedSubunits = emptyMap()
            return
        }
        if (cache.cachedSubunitGroupId == expense.groupId) return

        cache.cachedSubunitGroupId = expense.groupId
        cache.cachedSubunits = try {
            getGroupSubunitsUseCase(expense.groupId)
                .associate { it.id to it.name }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Failed to fetch subunits for expense $expenseId")
            emptyMap()
        }
    }

    fun setExpenseId(expenseId: String) {
        if (expenseId != _expenseId.value) {
            _expenseId.value = expenseId
        }
    }

    fun onEvent(event: ExpenseDetailUiEvent) {
        when (event) {
            ExpenseDetailUiEvent.DeleteConfirmed -> handleDelete()
            ExpenseDetailUiEvent.RetryReceiptDownload -> handleRetryReceiptDownload()
            ExpenseDetailUiEvent.CancelConfirmed -> handleCancelReservation()
            is ExpenseDetailUiEvent.ConfirmPayment -> handleConfirmPayment(event.actualGroupAmountCents)
            ExpenseDetailUiEvent.StopRecurrenceClicked -> handleStopRecurrence()
        }
    }

    private fun handleDelete() {
        val expense = uiState.value.expense ?: return
        viewModelScope.launch {
            try {
                deleteExpenseUseCase(expense.groupId, expense.id)
                _actions.send(
                    ExpenseDetailUiAction.DeleteSuccess(
                        UiText.StringResource(R.string.expense_deleted_successfully)
                    )
                )
            } catch (e: Exception) {
                Timber.e(e, "Failed to delete expense: ${expense.id}")
                _actions.send(
                    ExpenseDetailUiAction.ShowError(
                        UiText.StringResource(R.string.error_deleting_expense)
                    )
                )
            }
        }
    }

    private fun handleCancelReservation() {
        val expenseUi = uiState.value.expense ?: return
        viewModelScope.launch {
            try {
                val domainExpense = getExpenseByIdFlowUseCase(expenseUi.id).first() ?: return@launch
                val updatedExpense = domainExpense.copy(
                    paymentStatus = PaymentStatus.CANCELLED,
                    refundedAt = LocalDateTime.now(),
                    recurrenceFrequency = RecurrenceFrequency.NONE
                )
                updateExpenseUseCase(
                    groupId = expenseUi.groupId,
                    expense = updatedExpense,
                    pairedContributionScope = PayerType.USER,
                    pairedSubunitId = null
                ).onSuccess {
                    _actions.send(
                        ExpenseDetailUiAction.CancelSuccess(
                            UiText.StringResource(R.string.expense_cancelled_successfully)
                        )
                    )
                }.onFailure { e ->
                    Timber.e(e, "Failed to cancel reservation expense: ${expenseUi.id}")
                    _actions.send(
                        ExpenseDetailUiAction.ShowError(
                            UiText.StringResource(R.string.error_cancelling_expense)
                        )
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Error cancelling reservation expense: ${expenseUi.id}")
                _actions.send(
                    ExpenseDetailUiAction.ShowError(
                        UiText.StringResource(R.string.error_cancelling_expense)
                    )
                )
            }
        }
    }

    private fun handleStopRecurrence() {
        val expenseUi = uiState.value.expense ?: return
        viewModelScope.launch {
            stopExpenseRecurrenceUseCase(expenseUi.groupId, expenseUi.id)
                .onSuccess {
                    _actions.send(
                        ExpenseDetailUiAction.StopRecurrenceSuccess(
                            UiText.StringResource(R.string.expense_stop_recurrence_success)
                        )
                    )
                }
                .onFailure { e ->
                    Timber.e(e, "Failed to stop expense recurrence: ${expenseUi.id}")
                    _actions.send(
                        ExpenseDetailUiAction.ShowError(
                            UiText.StringResource(R.string.expense_stop_recurrence_error)
                        )
                    )
                }
        }
    }

    private fun handleRetryReceiptDownload() {
        val expenseId = _expenseId.value
        if (expenseId.isBlank()) return
        failedDownloads.remove(expenseId)
        viewModelScope.launch {
            try {
                val expense = getExpenseByIdFlowUseCase(expenseId).first()
                if (expense != null) {
                    val attachment = expense.receiptAttachment
                    if (shouldDownloadPdf(attachment)) {
                        triggerReceiptDownload(expense.id, attachment?.remoteUrl.orEmpty())
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to retry receipt download for expense $expenseId")
            }
        }
    }

    private fun triggerReceiptDownload(expenseId: String, remoteUrl: String) {
        if (downloadJobs.containsKey(expenseId)) {
            return
        }
        downloadJobs[expenseId] = viewModelScope.launch {
            try {
                val result = downloadReceiptUseCase(expenseId, remoteUrl)
                result.onFailure { e ->
                    val isTerminal = when (e) {
                        is TerminalDownloadException -> e.responseCode in 400..499
                        else -> false
                    }
                    if (isTerminal) {
                        failedDownloads.add(expenseId)
                    }
                    _actions.send(
                        ExpenseDetailUiAction.ShowError(
                            UiText.StringResource(R.string.expense_detail_receipt_download_failed)
                        )
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to download receipt")
                failedDownloads.add(expenseId)
                _actions.send(
                    ExpenseDetailUiAction.ShowError(
                        UiText.StringResource(R.string.expense_detail_receipt_download_failed)
                    )
                )
            } finally {
                downloadJobs.remove(expenseId)
            }
        }
    }

    private fun shouldDownloadPdf(attachment: ReceiptAttachment?): Boolean {
        if (attachment == null) return false
        val isPdf = attachment.mimeType == "application/pdf"
        val hasNoLocal = attachment.localUri.isBlank()
        val hasRemote = !attachment.remoteUrl.isNullOrBlank()
        return isPdf && hasNoLocal && hasRemote
    }

    private fun handleConfirmPayment(actualGroupAmountCents: Long) {
        val expenseUi = uiState.value.expense ?: return
        viewModelScope.launch {
            try {
                val domainExpense = getExpenseByIdFlowUseCase(expenseUi.id).first() ?: return@launch
                val newRate = exchangeRateCalculationService.calculateImpliedRate(
                    BigDecimal(domainExpense.sourceAmount),
                    BigDecimal(actualGroupAmountCents)
                )
                val originalAmounts = domainExpense.splits.map { it.amountCents }
                val newAmounts = remainderDistributionService.rescaleAmounts(
                    originalTotal = domainExpense.groupAmount,
                    newTotal = actualGroupAmountCents,
                    amounts = originalAmounts
                )
                val updatedSplits = domainExpense.splits.mapIndexed { index, split ->
                    split.copy(amountCents = newAmounts[index])
                }
                val originalExpectedAmount = domainExpense.expectedGroupAmount ?: domainExpense.groupAmount
                val updatedExpense = domainExpense.copy(
                    groupAmount = actualGroupAmountCents,
                    expectedGroupAmount = originalExpectedAmount,
                    exchangeRate = newRate,
                    paymentStatus = PaymentStatus.FINISHED,
                    splits = updatedSplits
                )
                updateExpenseUseCase(
                    groupId = domainExpense.groupId,
                    expense = updatedExpense,
                    pairedContributionScope = PayerType.USER,
                    pairedSubunitId = null
                ).onSuccess {
                    _actions.send(
                        ExpenseDetailUiAction.ConfirmPaymentSuccess(
                            UiText.StringResource(R.string.expense_payment_confirmed_successfully)
                        )
                    )
                }.onFailure { e ->
                    Timber.e(e, "Failed to confirm payment for scheduled expense: ${expenseUi.id}")
                    _actions.send(
                        ExpenseDetailUiAction.ShowError(
                            UiText.StringResource(R.string.expense_error_confirm_payment_failed)
                        )
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Error confirming payment for scheduled expense: ${expenseUi.id}")
                _actions.send(
                    ExpenseDetailUiAction.ShowError(
                        UiText.StringResource(R.string.expense_error_confirm_payment_failed)
                    )
                )
            }
        }
    }
}
