package es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.domain.converter.CurrencyConverter
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.model.CashRatePreviewResult
import es.pedrazamiguez.splittrip.domain.model.CashTranche
import es.pedrazamiguez.splittrip.domain.service.ExpenseCalculatorService
import es.pedrazamiguez.splittrip.domain.service.split.SplitPreviewService
import es.pedrazamiguez.splittrip.domain.usecase.expense.PreviewCashExchangeRateUseCase
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseOptionsUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Delegate responsible for CASH-specific exchange rate fetching and result mapping.
 *
 * Extracted from [CurrencyEventHandler] to keep the handler within the 600-line production-file
 * limit enforced by the Konsist architecture test. This is a plain class (NOT an
 * [AddExpenseEventHandler]) — it does NOT implement `bind()` and is NOT wired into the `init`
 * block of [AddExpenseViewModel].
 *
 * Initialised via [setup] inside [CurrencyEventHandler.bind] so it shares the same
 * [MutableStateFlow] and [CoroutineScope] as the owning handler.
 *
 * **Responsibilities:**
 * - Fetching the blended ATM rate preview via [PreviewCashExchangeRateUseCase].
 * - Mapping [CashRatePreviewResult] variants into updated [AddExpenseUiState] snapshots.
 * - Debounced recalculation on source-amount keystrokes.
 * - Cancelling in-flight or debounced CASH rate jobs when leaving CASH payment.
 */
class CashRateDelegate(
    private val previewCashExchangeRateUseCase: PreviewCashExchangeRateUseCase,
    private val expenseCalculatorService: ExpenseCalculatorService,
    private val splitPreviewService: SplitPreviewService,
    private val addExpenseOptionsMapper: AddExpenseOptionsUiMapper
) {

    private lateinit var _uiState: MutableStateFlow<AddExpenseUiState>
    private lateinit var scope: CoroutineScope

    /** Debounce job for cash rate preview recalculations on amount changes. */
    private var cashPreviewJob: Job? = null

    /** Tracked coroutine for in-flight cash rate fetch (prevents stale/duplicate results). */
    private var cashRateJob: Job? = null

    companion object {
        private const val CASH_PREVIEW_DEBOUNCE_MS = 300L

        /**
         * Placeholder shown in locked exchange-rate fields when no value is available
         * (e.g. insufficient cash, no withdrawals). Keeps the OutlinedTextField label
         * floating above the field instead of collapsing into the field body.
         */
        internal const val EMPTY_FIELD_PLACEHOLDER = "—"
    }

    /**
     * Wires this delegate to the state flow and coroutine scope owned by the parent handler.
     * Must be called from [CurrencyEventHandler.bind] before any other method.
     */
    fun setup(stateFlow: MutableStateFlow<AddExpenseUiState>, coroutineScope: CoroutineScope) {
        _uiState = stateFlow
        scope = coroutineScope
    }

    /**
     * Fetches the blended ATM exchange rate preview for the current source currency and amount.
     * Shows a weighted-average when no amount is entered yet.
     * Cancels any previous in-flight request and applies a stale-result guard.
     *
     * When the user has explicitly selected a pool via the pool-selection widget,
     * uses that pool's exact scope by passing [preferredWithdrawalScope] and
     * [preferredWithdrawalOwnerId] to [PreviewCashExchangeRateUseCase]. Otherwise,
     * uses the automatic scope-priority logic (personal pool first, GROUP fallback).
     */
    fun fetchCashRate() {
        if (buildCashRateRequest(_uiState.value) == null) return

        cashPreviewJob?.cancel()
        cashRateJob?.cancel()
        cashRateJob = scope.launch {
            suspendFetchCashRate()
        }
    }

    /**
     * Suspends while fetching and applying the blended ATM exchange rate preview.
     * Shared by [fetchCashRate] and [CurrencyEventHandler.loadCashPoolsForEdit].
     */
    internal suspend fun suspendFetchCashRate() {
        val ctx = buildCashRateRequest(_uiState.value) ?: return

        _uiState.update { it.copy(isLoadingRate = true) }
        try {
            val result = previewCashExchangeRateUseCase(
                groupId = ctx.groupId,
                sourceCurrency = ctx.sourceCurrency,
                sourceAmountCents = ctx.sourceAmountCents,
                payerType = ctx.payerType,
                payerId = ctx.payerId,
                preferredWithdrawalScope = ctx.preferredScope,
                preferredWithdrawalOwnerId = ctx.preferredOwnerId,
                refundedTranches = ctx.refundedTranches
            )

            _uiState.update { current ->
                // Stale-result check: ignore if group, currency, or payment method changed
                // while the request was in-flight.
                if (current.loadedGroupId != ctx.groupId ||
                    current.selectedCurrency?.code != ctx.sourceCurrency ||
                    !isCashPaymentMethod(current)
                ) {
                    return@update current.copy(isLoadingRate = false)
                }

                mapCashRateResult(
                    current,
                    result,
                    ctx.targetDecimalDigits,
                    ctx.sourceCurrency,
                    !ctx.isSameCurrency
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Failed to preview cash exchange rate for ${ctx.groupId}")
            _uiState.update { it.copy(isLoadingRate = false) }
        }
    }

    private fun isCashPaymentMethod(state: AddExpenseUiState): Boolean {
        val methodId = state.selectedPaymentMethod?.id ?: return false
        return runCatching { PaymentMethod.fromString(methodId) == PaymentMethod.CASH }
            .getOrDefault(false)
    }

    /**
     * Collects all input values needed for a cash rate preview call.
     * Returns `null` when the request should be skipped (not CASH payment, missing required
     * state, or the pool selector is visible but no pool has been chosen yet).
     */
    private fun buildCashRateRequest(state: AddExpenseUiState): CashRateRequestContext? {
        if (!isCashPaymentMethod(state)) return null
        val groupId = state.loadedGroupId ?: return null
        val selectedCurrency = state.selectedCurrency ?: return null
        val groupCurrency = state.groupCurrency ?: return null

        val sourceCurrency = selectedCurrency.code
        val groupCurrencyCode = groupCurrency.code
        val isSameCurrency = sourceCurrency == groupCurrencyCode
        val sourceDecimalDigits = selectedCurrency.decimalDigits
        val targetDecimalDigits = groupCurrency.decimalDigits

        val sourceAmountCents = splitPreviewService.parseAmountToCents(state.sourceAmount, sourceDecimalDigits)

        val payerType = try {
            state.selectedFundingSource?.id?.let { PayerType.fromString(it) } ?: PayerType.GROUP
        } catch (_: IllegalArgumentException) {
            PayerType.GROUP
        }
        // Mirrors CurrencyEventHandler.currentPayerId():
        // - GROUP: pass currentUserId so the use case can probe personal supplements.
        // - USER: pass effectivePayerMemberId so the selected payer's personal pool is probed.
        // - SUBUNIT: pass selectedContributionSubunitId so the use case can resolve the subunit pool.
        val payerId = when (payerType) {
            PayerType.GROUP -> state.currentUserId
            PayerType.USER -> state.effectivePayerMemberId
            PayerType.SUBUNIT -> state.selectedContributionSubunitId
        }

        val selectedPool = state.selectedWithdrawalPool
        // Pool selector is shown but no pool chosen yet — skip to avoid a false InsufficientCash
        // from the GROUP-only fallback path while the user's personal cash is still selectable.
        if (selectedPool == null && state.availableWithdrawalPools.isNotEmpty()) return null

        return CashRateRequestContext(
            groupId = groupId,
            sourceCurrency = sourceCurrency,
            sourceAmountCents = sourceAmountCents,
            payerType = payerType,
            payerId = payerId,
            preferredScope = selectedPool?.scope,
            preferredOwnerId = selectedPool?.ownerId,
            isSameCurrency = isSameCurrency,
            targetDecimalDigits = targetDecimalDigits,
            refundedTranches = state.originalCashTranches
        )
    }

    /** Bundles derived request parameters to avoid a large local-variable list in [fetchCashRate]. */
    private data class CashRateRequestContext(
        val groupId: String,
        val sourceCurrency: String,
        val sourceAmountCents: Long,
        val payerType: PayerType,
        val payerId: String?,
        val preferredScope: PayerType?,
        val preferredOwnerId: String?,
        val isSameCurrency: Boolean,
        val targetDecimalDigits: Int,
        val refundedTranches: List<CashTranche>
    )

    /**
     * Maps a [CashRatePreviewResult] into an updated [AddExpenseUiState].
     *
     * Extracted from [fetchCashRate] to reduce method length and complexity.
     * Each sealed variant is delegated to a private mapping method.
     */
    internal fun mapCashRateResult(
        current: AddExpenseUiState,
        result: CashRatePreviewResult,
        targetDecimalDigits: Int,
        sourceCurrencyCode: String = "",
        updateRateFields: Boolean = true
    ): AddExpenseUiState = when (result) {
        is CashRatePreviewResult.Available -> mapAvailableResult(
            current,
            result,
            targetDecimalDigits,
            sourceCurrencyCode,
            updateRateFields
        )
        is CashRatePreviewResult.InsufficientCash -> mapInsufficientCashResult(current, updateRateFields)
        is CashRatePreviewResult.NoWithdrawals -> mapNoWithdrawalsResult(current, sourceCurrencyCode, updateRateFields)
    }

    private fun mapAvailableResult(
        current: AddExpenseUiState,
        result: CashRatePreviewResult.Available,
        targetDecimalDigits: Int,
        sourceCurrencyCode: String,
        updateRateFields: Boolean
    ): AddExpenseUiState {
        val preview = result.preview
        val tranchePreviews = if (preview.tranches.isNotEmpty() && sourceCurrencyCode.isNotBlank()) {
            addExpenseOptionsMapper.mapCashTranchePreviews(preview.tranches, sourceCurrencyCode)
        } else {
            persistentListOf()
        }

        // Same-currency CASH: only update tranche preview and clear insufficient/no-cash flags.
        if (!updateRateFields) {
            return current.copy(
                isLoadingRate = false,
                isInsufficientCash = false,
                isNoCashAvailable = false,
                cashTranchePreviews = tranchePreviews
            )
        }

        val rawRate = preview.displayRate.stripTrailingZeros().toPlainString()
        val isRateValid = CurrencyConverter.isPositiveAmount(rawRate)

        return if (preview.groupAmountCents > 0) {
            // FIFO-simulated: update both rate and group amount
            val rawAmount = expenseCalculatorService.centsToBigDecimalString(
                preview.groupAmountCents,
                targetDecimalDigits
            )
            val isAmountValid = CurrencyConverter.isPositiveAmount(rawAmount)
            current.copy(
                isLoadingRate = false,
                displayExchangeRate = rawRate,
                calculatedGroupAmount = rawAmount,
                isExchangeRateValid = isRateValid,
                isGroupAmountValid = isAmountValid,
                isExchangeRateLocked = true,
                isInsufficientCash = false,
                isNoCashAvailable = false,
                exchangeRateLockedHint = UiText.StringResource(R.string.add_expense_cash_rate_locked_hint),
                cashTranchePreviews = tranchePreviews
            )
        } else {
            // Weighted-average preview (no amount entered yet).
            current.copy(
                isLoadingRate = false,
                displayExchangeRate = rawRate,
                calculatedGroupAmount = "",
                isExchangeRateValid = isRateValid,
                isGroupAmountValid = false,
                isExchangeRateLocked = true,
                isInsufficientCash = false,
                isNoCashAvailable = false,
                exchangeRateLockedHint = UiText.StringResource(R.string.add_expense_cash_rate_locked_hint),
                cashTranchePreviews = persistentListOf()
            )
        }
    }

    private fun mapInsufficientCashResult(
        current: AddExpenseUiState,
        updateRateFields: Boolean
    ): AddExpenseUiState = current.copy(
        isLoadingRate = false,
        displayExchangeRate = if (updateRateFields) EMPTY_FIELD_PLACEHOLDER else current.displayExchangeRate,
        calculatedGroupAmount = if (updateRateFields) EMPTY_FIELD_PLACEHOLDER else current.calculatedGroupAmount,
        isExchangeRateValid = !updateRateFields && current.isExchangeRateValid,
        isGroupAmountValid = !updateRateFields && current.isGroupAmountValid,
        isExchangeRateLocked = updateRateFields || current.isExchangeRateLocked,
        isInsufficientCash = true,
        isNoCashAvailable = false,
        exchangeRateLockedHint = if (updateRateFields) {
            UiText.StringResource(R.string.add_expense_cash_insufficient_hint)
        } else {
            current.exchangeRateLockedHint
        },
        cashTranchePreviews = persistentListOf()
    )

    private fun mapNoWithdrawalsResult(
        current: AddExpenseUiState,
        sourceCurrencyCode: String,
        updateRateFields: Boolean
    ): AddExpenseUiState = current.copy(
        isLoadingRate = false,
        displayExchangeRate = if (updateRateFields) EMPTY_FIELD_PLACEHOLDER else current.displayExchangeRate,
        calculatedGroupAmount = if (updateRateFields) EMPTY_FIELD_PLACEHOLDER else current.calculatedGroupAmount,
        isExchangeRateValid = !updateRateFields && current.isExchangeRateValid,
        isGroupAmountValid = !updateRateFields && current.isGroupAmountValid,
        isExchangeRateLocked = updateRateFields,
        isInsufficientCash = false,
        isNoCashAvailable = true,
        exchangeRateLockedHint = if (updateRateFields) {
            noWithdrawalsHint(sourceCurrencyCode)
        } else {
            current.exchangeRateLockedHint
        },
        cashTranchePreviews = persistentListOf()
    )

    private fun noWithdrawalsHint(sourceCurrencyCode: String): UiText =
        if (sourceCurrencyCode.isNotBlank()) {
            UiText.StringResource(R.string.add_expense_cash_no_withdrawals_hint, sourceCurrencyCode)
        } else {
            UiText.StringResource(R.string.add_expense_cash_no_withdrawals_generic_hint)
        }

    /** Debounced CASH rate recalculation — avoids hitting Room on every keystroke. */
    fun recalculateCashForward() {
        cashPreviewJob?.cancel()
        cashPreviewJob = scope.launch {
            delay(CASH_PREVIEW_DEBOUNCE_MS)
            fetchCashRate()
        }
    }

    /**
     * Cancels any in-flight or debounced CASH rate jobs.
     * Called when leaving CASH payment to prevent a stale result from
     * re-locking the exchange rate after the user has switched away.
     */
    fun cancelPendingCashJobs() {
        val hadActiveCashRateJob = cashRateJob?.isActive == true
        cashRateJob?.cancel()
        cashRateJob = null
        cashPreviewJob?.cancel()
        cashPreviewJob = null
        if (hadActiveCashRateJob && ::_uiState.isInitialized) {
            _uiState.update { it.copy(isLoadingRate = false) }
        }
    }
}
