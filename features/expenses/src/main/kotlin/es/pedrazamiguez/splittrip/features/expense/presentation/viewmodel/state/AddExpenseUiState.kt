package es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.MemberOptionUiModel
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.SubunitOptionUiModel
import es.pedrazamiguez.splittrip.domain.converter.CurrencyConverter
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.model.CashTranche
import es.pedrazamiguez.splittrip.domain.model.ExtractionSource
import es.pedrazamiguez.splittrip.domain.model.ReceiptAttachment
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.model.AddOnUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.CashTranchePreviewUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.CategoryUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.FundingSourceUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.LocalAiPackBannerUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentMethodUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentStatusUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.SplitTypeUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.SplitUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.SubcategoryUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.WithdrawalPoolOptionUiModel
import java.time.LocalDateTime
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class AddExpenseUiState(
    val isLoading: Boolean = false,
    val isLoadingRate: Boolean = false,
    val isConfigLoaded: Boolean = false,
    val configLoadFailed: Boolean = false,
    val loadedGroupId: String? = null,
    val groupName: String? = null,
    val groupContext: GroupContext = GroupContext.TRAVEL,
    val showAllCategories: Boolean = false,
    val currentUserId: String? = null,
    val screenTitleRes: Int = R.string.add_expense_title,
    val submitLabelRes: Int = R.string.add_expense_submit_button,
    val isEditMode: Boolean = false,

    // Inputs
    val expenseTitle: String = "",
    val sourceAmount: String = "",
    val vendor: String = "",
    val notes: String = "",

    // Selection
    val selectedCurrency: CurrencyUiModel? = null,
    val selectedPaymentMethod: PaymentMethodUiModel? = null,
    val selectedFundingSource: FundingSourceUiModel? = null,
    val selectedCategory: CategoryUiModel? = null,
    val selectedSubcategory: SubcategoryUiModel? = null,
    val selectedPaymentStatus: PaymentStatusUiModel? = null,

    // Calculated / Display Data
    val groupCurrency: CurrencyUiModel? = null,
    /**
     * User-friendly exchange rate displayed in the UI.
     * Represents "1 [GroupCurrency] = X [SourceCurrency]" (e.g., "1 EUR = 37 THB").
     * This is the INVERSE of the internal calculation rate.
     */
    val displayExchangeRate: String = "1.0",
    val calculatedGroupAmount: String = "", // "Cost in EUR"
    val expectedGroupAmount: Long? = null,
    val showExchangeRateSection: Boolean = false,
    /**
     * True when the exchange rate is determined by ATM withdrawal rates (CASH payment)
     * and should not be editable by the user.
     */
    val isExchangeRateLocked: Boolean = false,
    /**
     * Informational message explaining why the rate is locked.
     * Shown in the exchange rate section when [isExchangeRateLocked] is true.
     */
    val exchangeRateLockedHint: UiText? = null,
    /**
     * Snapshot of [displayExchangeRate] taken just before switching to CASH payment.
     * Restored when the user switches back to a non-CASH method so the custom
     * (or previously fetched) rate is not lost.
     * Cleared when the selected currency changes because the saved rate would
     * belong to a different currency pair.
     */
    val preCashExchangeRate: String? = null,
    /**
     * True when the entered source amount exceeds the available cash withdrawals.
     * Drives warning styling in the exchange rate hint.
     */
    val isInsufficientCash: Boolean = false,
    /**
     * True when no cash withdrawals exist at all for the selected currency and pool.
     * Distinct from [isInsufficientCash] (some cash exists, just not enough for the entered amount).
     */
    val isNoCashAvailable: Boolean = false,
    /**
     * Ordered list of ATM withdrawal tranches that will fund this cash expense,
     * derived from a simulated FIFO run in [PreviewCashExchangeRateUseCase].
     *
     * Non-empty when [selectedPaymentMethod] is CASH and the user has entered a positive
     * source amount that triggered a FIFO simulation. This includes ATM-backed CASH flows
     * where [isExchangeRateLocked] is true and same-currency CASH flows where tranche
     * previews are shown even though the rate is not locked.
     * Cleared on currency change, payment method change, or insufficient cash.
     */
    val cashTranchePreviews: ImmutableList<CashTranchePreviewUiModel> = persistentListOf(),
    /**
     * Original cash tranches persisted on the expense being edited.
     * Passed to cash pool/rate preview use cases as virtually refunded tranches
     * so edit-mode previews mirror UpdateExpensePersistStrategy's refund-before-FIFO behavior.
     * Always empty in create mode.
     */
    val originalCashTranches: ImmutableList<CashTranche> = persistentListOf(),
    /**
     * Available cash withdrawal pools for the current expense's scope and currency.
     *
     * Populated when the payment method is CASH and multiple pools have available funds.
     * This includes GROUP-scoped expenses when the user also holds personal (USER-scoped) cash.
     * Contains one entry per pool that has available funds. When this list has more than one
     * entry, a pool-selection widget is shown in the Exchange Rate step. When it has exactly
     * one entry the selection is applied automatically (no UI shown). Empty when no withdrawals
     * are available at all.
     */
    val availableWithdrawalPools: ImmutableList<WithdrawalPoolOptionUiModel> = persistentListOf(),
    /**
     * The pool the user has explicitly selected (or auto-selected when only one pool exists).
     * Passed to [PreviewCashExchangeRateUseCase] for the rate preview and to [AddExpenseUseCase]
     * at submission time to direct the FIFO deduction. Null when no pool has been resolved yet
     * (e.g., no withdrawals available or payment method is not CASH).
     */
    val selectedWithdrawalPool: WithdrawalPoolOptionUiModel? = null,
    /**
     * Non-null when a personal (USER/SUBUNIT) cash pool is selected and the current split includes
     * members outside that pool's natural scope. Contains the warning message to display.
     * Null when no warning should be shown.
     */
    val personalCashSplitWarning: UiText? = null,
    val showDueDateSection: Boolean = false,

    // Due date
    val dueDateMillis: Long? = null,
    val formattedDueDate: String = "",

    // Refund date
    val showRefundDateSection: Boolean = false,
    val refundDateMillis: Long? = null,
    val formattedRefundDate: String = "",

    // Receipt image
    // receiptUri holds the stable local file:// path for Coil display after AttachReceiptUseCase runs.
    val receiptUri: String? = null,
    val receiptAttachment: ReceiptAttachment? = null,

    // Pre-formatted labels for the exchange rate section
    val exchangeRateLabel: String = "",
    val groupAmountLabel: String = "",

    // Data Lists
    val availableCurrencies: ImmutableList<CurrencyUiModel> = persistentListOf(),
    val paymentMethods: ImmutableList<PaymentMethodUiModel> = persistentListOf(),
    val fundingSources: ImmutableList<FundingSourceUiModel> = persistentListOf(),
    val availableCategories: ImmutableList<CategoryUiModel> = persistentListOf(),
    val availableSubcategories: ImmutableList<SubcategoryUiModel> = persistentListOf(),
    val availablePaymentStatuses: ImmutableList<PaymentStatusUiModel> = persistentListOf(),
    val availableRecurrenceFrequencies: ImmutableList<RecurrenceFrequency> = persistentListOf(),
    val selectedRecurrenceFrequency: RecurrenceFrequency = RecurrenceFrequency.NONE,
    val recurringSourceExpenseId: String? = null,
    val lastMaterializedAt: LocalDateTime? = null,

    // Split Configuration
    val availableSplitTypes: ImmutableList<SplitTypeUiModel> = persistentListOf(),
    val selectedSplitType: SplitTypeUiModel? = null,
    val splits: ImmutableList<SplitUiModel> = persistentListOf(),
    val splitError: UiText? = null,
    val memberIds: ImmutableList<String> = persistentListOf(),

    // Add-On Configuration
    val addOns: ImmutableList<AddOnUiModel> = persistentListOf(),
    val addOnError: UiText? = null,
    /** Formatted effective total (base + ON_TOP add-ons − discounts) for display. */
    val effectiveTotal: String = "",
    /** Formatted base cost when INCLUDED add-ons are present. Empty otherwise. */
    val includedBaseCost: String = "",

    // Subunit split mode
    /** True when the group has subunits available (controls toggle visibility). */
    val hasSubunits: Boolean = false,
    /** True when "Split by subunit" toggle is active. */
    val isSubunitMode: Boolean = false,
    /** Entity-level splits (solo users + subunit headers) for subunit mode. */
    val entitySplits: ImmutableList<SplitUiModel> = persistentListOf(),

    // Contribution scope (out-of-pocket)
    /** Available active group members for out-of-pocket payer selection. */
    val groupMembers: ImmutableList<MemberOptionUiModel> = persistentListOf(),
    /** Member ID of who paid out of pocket (defaults to [currentUserId]). */
    val selectedPayerMemberId: String? = null,
    /** Selected contribution scope for the paired contribution (USER / SUBUNIT / GROUP). */
    val contributionScope: PayerType = PayerType.USER,
    /** Selected subunit ID when contribution scope is SUBUNIT. */
    val selectedContributionSubunitId: String? = null,
    /** Subunits the selected paying member belongs to — drives the scope step's subunit picker. */
    val contributionSubunitOptions: ImmutableList<SubunitOptionUiModel> = persistentListOf(),

    // Errors
    val error: UiText? = null,
    val isTitleValid: Boolean = true,
    val isAmountValid: Boolean = true,
    val isExchangeRateValid: Boolean = true,
    val isGroupAmountValid: Boolean = true,
    val isDueDateValid: Boolean = true,
    val formattedExpenseDate: String = "",
    val isExpenseDateValid: Boolean = true,
    val isExpenseDateModifiedByUser: Boolean = false,

    // ── AI Auto-fill ────────────────────────────────────────────────────
    val isAiCapable: Boolean = false,
    val isAiModeActive: Boolean = false,
    val isAiGated: Boolean = false,
    val isAiProFeature: Boolean = false,
    val aiRemainingScansLabel: String? = null,
    val isAnalyzingReceipt: Boolean = false,
    val autoFillBanner: AutoFillBanner? = null,
    val localAiPackBanner: LocalAiPackBannerUiModel? = null,
    val expenseDateMillis: Long? = null,

    // ── Manual Receipt Quota ────────────────────────────────────────────
    val isManualReceiptGated: Boolean = false,
    val isManualReceiptProFeature: Boolean = false,
    val manualReceiptRemainingLabel: String? = null,

    // ── Wizard ──────────────────────────────────────────────────────────
    val currentStep: AddExpenseStep = AddExpenseStep.TITLE,
    /**
     * Jumps from this step to REVIEW via "Skip to Review".
     * Back returns here instead of previous step.
     */
    val jumpedFromStep: AddExpenseStep? = null,
    val isStepInfoSheetVisible: Boolean = false,
    val initialFormSnapshot: AddExpenseFormSnapshot? = null
) {
    /**
     * Returns true when the screen is ready for user interaction.
     * The form should only be shown when config is loaded and not failed.
     */
    val isReady: Boolean
        get() = isConfigLoaded && !configLoadFailed && !isLoading

    /**
     * Returns a localized [UiText] explaining the first blocking validation issue for
     * [AddExpenseStep.REVIEW], or `null` when the form is valid and ready to submit.
     */
    val reviewValidationError: UiText?
        get() = when {
            !isTitleValid || expenseTitle.isBlank() ->
                UiText.StringResource(R.string.expense_review_error_title)

            !isAmountValid || sourceAmount.isBlank() ->
                UiText.StringResource(R.string.expense_review_error_amount)

            isNoCashAvailable -> noCashReviewError()

            isInsufficientCash ->
                UiText.StringResource(R.string.expense_review_error_insufficient_cash)

            showExchangeRateSection ->
                exchangeRateValidationError() ?: secondaryValidationError()

            else -> secondaryValidationError()
        }

    /**
     * Returns true when the form inputs are valid and ready for submission.
     */
    val isFormValid: Boolean
        get() = reviewValidationError == null

    private fun noCashReviewError(): UiText {
        val currencyCode = selectedCurrency?.code
        return if (!currencyCode.isNullOrBlank()) {
            UiText.StringResource(R.string.add_expense_cash_no_cash_available, currencyCode)
        } else {
            UiText.StringResource(R.string.add_expense_cash_no_cash_available_generic)
        }
    }

    private fun exchangeRateValidationError(): UiText? = when {
        !isExchangeRateValid || !CurrencyConverter.isPositiveAmount(displayExchangeRate) ->
            UiText.StringResource(R.string.expense_review_error_exchange_rate)

        !isGroupAmountValid || !CurrencyConverter.isPositiveAmount(calculatedGroupAmount) ->
            UiText.StringResource(R.string.expense_review_error_group_amount)

        else -> null
    }

    private fun secondaryValidationError(): UiText? = when {
        !isDueDateValid ->
            UiText.StringResource(R.string.expense_review_error_due_date)

        addOns.any { !it.isAmountValid } ->
            UiText.StringResource(R.string.expense_review_error_add_ons)

        else -> null
    }

    // ── Dirty tracking ──────────────────────────────────────────────────
    /**
     * True when the user has modified at least one field from its default value.
     * Covers mandatory and optional fields alike.
     */
    val isDirty: Boolean
        get() = initialFormSnapshot != null && toFormSnapshot() != initialFormSnapshot

    fun toFormSnapshot() = AddExpenseFormSnapshot(
        expenseTitle = expenseTitle,
        sourceAmount = sourceAmount,
        vendor = vendor,
        notes = notes,
        receiptUri = receiptUri,
        addOns = addOns,
        dueDateMillis = dueDateMillis,
        refundDateMillis = refundDateMillis,
        isAiModeActive = isAiModeActive,
        selectedCategory = selectedCategory,
        selectedSubcategory = selectedSubcategory,
        selectedPaymentStatus = selectedPaymentStatus,
        selectedCurrency = selectedCurrency,
        selectedPaymentMethod = selectedPaymentMethod,
        selectedFundingSource = selectedFundingSource,
        splits = splits,
        displayExchangeRate = displayExchangeRate,
        expenseDateMillis = expenseDateMillis,
        contributionScope = contributionScope,
        selectedContributionSubunitId = selectedContributionSubunitId,
        selectedPayerMemberId = selectedPayerMemberId,
        selectedRecurrenceFrequency = selectedRecurrenceFrequency
    )

    /** Effective payer ID for out-of-pocket flows, falling back to [currentUserId]. */
    val effectivePayerMemberId: String?
        get() = selectedPayerMemberId ?: currentUserId

    // ── Wizard computed properties ──────────────────────────────────────

    /** True when the contribution scope step should be shown (funding source = "Your Money"). */
    val showContributionScopeStep: Boolean
        get() = selectedFundingSource?.id == PayerType.USER.name

    /** Ordered list of steps that are currently applicable. */
    val applicableSteps: List<AddExpenseStep>
        get() {
            val baseSteps = AddExpenseStep.applicableSteps(
                showContributionScopeStep = showContributionScopeStep,
                showExchangeRateSection = showExchangeRateSection,
                hasSplit = memberIds.size > 1
            )
            return if (isAiCapable && isAiModeActive) {
                val withoutReceipt = baseSteps.filter { it != AddExpenseStep.RECEIPT }
                listOf(AddExpenseStep.RECEIPT) + withoutReceipt
            } else {
                baseSteps
            }
        }

    /** Zero-based index of the current step within [applicableSteps]. */
    val currentStepIndex: Int
        get() = applicableSteps.indexOf(currentStep).coerceAtLeast(0)

    /** Whether the wizard can navigate to the next step. */
    val canGoNext: Boolean
        get() = currentStepIndex < applicableSteps.lastIndex

    /** Whether the current step is the final review step. */
    val isOnReviewStep: Boolean
        get() = currentStep == AddExpenseStep.REVIEW

    /** Whether the current step is optional (can be skipped). */
    val isOnOptionalStep: Boolean
        get() = currentStep.isOptional

    /**
     * Whether the user can fast-track directly to the review step from [currentStep].
     *
     * Returns `true` when:
     * - Not already on [AddExpenseStep.REVIEW].
     * - No non-optional, non-review step remains ahead in [applicableSteps]
     *   (protects mandatory `TITLE`, `PAYMENT_METHOD`, and `AMOUNT`, including when
     *   AI receipt mode moves `RECEIPT` to index 0).
     * - On [AddExpenseStep.AMOUNT]: [isCurrentStepValid] is `true`, no exchange rate
     *   input is needed (`!showExchangeRateSection`), and no rate preview fetch is in flight.
     * - On [AddExpenseStep.EXCHANGE_RATE]: [isCurrentStepValid] is `true` and `!isLoadingRate`.
     * - On optional steps: [currentStep.isOptional], [isCurrentStepValid], and if
     *   [showExchangeRateSection] is `true`, [AddExpenseStep.EXCHANGE_RATE] is not still
     *   ahead (prevents skipping past rate verification on `CONTRIBUTION_SCOPE`).
     */
    val canSkipToReview: Boolean
        get() {
            if (currentStep.isReview) return false
            if (isNoCashAvailable || isInsufficientCash) return false
            val currentIndex = applicableSteps.indexOf(currentStep)
            if (currentIndex < 0) return false

            val hasMandatoryStepAhead = applicableSteps
                .drop(currentIndex + 1)
                .any { !it.isOptional && !it.isReview }
            if (hasMandatoryStepAhead) return false

            return when (currentStep) {
                AddExpenseStep.AMOUNT ->
                    isCurrentStepValid && !showExchangeRateSection && !isLoadingRate

                AddExpenseStep.EXCHANGE_RATE ->
                    isCurrentStepValid && !isLoadingRate

                else -> {
                    val exchangeRateAhead = showExchangeRateSection &&
                        applicableSteps.indexOf(AddExpenseStep.EXCHANGE_RATE) > currentIndex
                    currentStep.isOptional && isCurrentStepValid && !exchangeRateAhead
                }
            }
        }

    /**
     * Zero-based indices of optional steps within [applicableSteps].
     *
     * Passed to [WizardStepIndicator] so optional steps can render with
     * a dashed-border visual treatment.
     */
    val optionalStepIndices: Set<Int>
        get() = applicableSteps
            .mapIndexedNotNull { index, step -> if (step.isOptional) index else null }
            .toSet()

    /**
     * Returns a copy with [currentStep] clamped to the nearest applicable step.
     *
     * Called after any state change that may shrink [applicableSteps] (e.g. switching
     * back to the group currency removes the EXCHANGE_RATE step, or reducing members
     * removes the SPLIT step). Without clamping, [currentStep] could point to a step
     * that is no longer in [applicableSteps].
     */
    fun withStepClamped(): AddExpenseUiState {
        val steps = applicableSteps
        if (currentStep in steps) return this
        val clampedStep = steps.lastOrNull { it.ordinal < currentStep.ordinal } ?: steps.first()
        return copy(currentStep = clampedStep)
    }

    /** Whether the current step's fields pass validation (gates the "Next" button). */
    val isCurrentStepValid: Boolean
        get() = when (currentStep) {
            AddExpenseStep.TITLE ->
                expenseTitle.isNotBlank() && isTitleValid

            AddExpenseStep.PAYMENT_METHOD -> true // selection is provided by loaded config

            AddExpenseStep.FUNDING_SOURCE -> true // selection is provided by loaded config

            AddExpenseStep.CONTRIBUTION_SCOPE ->
                contributionScope != PayerType.SUBUNIT || selectedContributionSubunitId != null

            AddExpenseStep.AMOUNT ->
                sourceAmount.isNotBlank() &&
                    isAmountValid &&
                    !((isInsufficientCash || isNoCashAvailable) && !showExchangeRateSection) &&
                    // For same-currency CASH with multiple pools, a pool must be resolved (either
                    // auto-selected by WithdrawalPoolSelectionDelegate or explicitly by the user)
                    // before the user can advance. The pool selector is shown in AmountStep because
                    // there is no ExchangeRateStep for same-currency expenses.
                    (showExchangeRateSection || availableWithdrawalPools.size <= 1 || selectedWithdrawalPool != null)

            AddExpenseStep.EXCHANGE_RATE ->
                !isNoCashAvailable &&
                    !isInsufficientCash &&
                    isExchangeRateValid &&
                    isGroupAmountValid &&
                    CurrencyConverter.isPositiveAmount(displayExchangeRate) &&
                    CurrencyConverter.isPositiveAmount(calculatedGroupAmount)

            AddExpenseStep.SPLIT -> splitError == null

            AddExpenseStep.CATEGORY -> true // optional

            AddExpenseStep.VENDOR_NOTES -> true // optional

            AddExpenseStep.PAYMENT_STATUS ->
                !showDueDateSection || isDueDateValid

            AddExpenseStep.RECEIPT -> true // optional

            AddExpenseStep.ADD_ONS -> addOns.all { it.isAmountValid } && addOnError == null

            AddExpenseStep.REVIEW -> isFormValid
        }
}

/**
 * Visual model for the receipt auto-fill banner showing which fields were pre-filled.
 */
data class AutoFillBanner(
    val fields: ImmutableList<UiText>,
    val source: ExtractionSource
)

data class AddExpenseFormSnapshot(
    val expenseTitle: String,
    val sourceAmount: String,
    val vendor: String,
    val notes: String,
    val receiptUri: String?,
    val addOns: ImmutableList<AddOnUiModel>,
    val dueDateMillis: Long?,
    val refundDateMillis: Long?,
    val isAiModeActive: Boolean,
    val selectedCategory: CategoryUiModel?,
    val selectedSubcategory: SubcategoryUiModel?,
    val selectedPaymentStatus: PaymentStatusUiModel?,
    val selectedCurrency: CurrencyUiModel?,
    val selectedPaymentMethod: PaymentMethodUiModel?,
    val selectedFundingSource: FundingSourceUiModel?,
    val splits: ImmutableList<SplitUiModel>,
    val displayExchangeRate: String,
    val expenseDateMillis: Long?,
    val contributionScope: PayerType,
    val selectedContributionSubunitId: String?,
    val selectedPayerMemberId: String? = null,
    val selectedRecurrenceFrequency: RecurrenceFrequency = RecurrenceFrequency.NONE
)
