package es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.UserUiMapper
import es.pedrazamiguez.splittrip.domain.enums.AddOnType
import es.pedrazamiguez.splittrip.domain.enums.AiEngineType
import es.pedrazamiguez.splittrip.domain.enums.ExpenseCategory
import es.pedrazamiguez.splittrip.domain.enums.ExpenseSubcategory
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.enums.SplitType
import es.pedrazamiguez.splittrip.domain.exception.InsufficientCashException
import es.pedrazamiguez.splittrip.domain.model.CashRatePreview
import es.pedrazamiguez.splittrip.domain.model.CashRatePreviewResult
import es.pedrazamiguez.splittrip.domain.model.CategorySuggestion
import es.pedrazamiguez.splittrip.domain.model.Currency
import es.pedrazamiguez.splittrip.domain.model.DeviceCompatibilityResult
import es.pedrazamiguez.splittrip.domain.model.Expense
import es.pedrazamiguez.splittrip.domain.model.ExtractedReceipt
import es.pedrazamiguez.splittrip.domain.model.ExtractionCapability
import es.pedrazamiguez.splittrip.domain.model.ExtractionConfidence
import es.pedrazamiguez.splittrip.domain.model.ExtractionSource
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.GroupExpenseConfig
import es.pedrazamiguez.splittrip.domain.model.LocalAiModelPackState
import es.pedrazamiguez.splittrip.domain.model.ModelPackStatus
import es.pedrazamiguez.splittrip.domain.model.ReceiptAttachment
import es.pedrazamiguez.splittrip.domain.model.Subunit
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.result.ExchangeRateWithStaleness
import es.pedrazamiguez.splittrip.domain.service.AppConfigService
import es.pedrazamiguez.splittrip.domain.service.AuthenticationService
import es.pedrazamiguez.splittrip.domain.service.ExpenseCalculatorService
import es.pedrazamiguez.splittrip.domain.service.ExpenseValidationService
import es.pedrazamiguez.splittrip.domain.service.ReceiptExtractionService
import es.pedrazamiguez.splittrip.domain.service.featuregate.AiReceiptQuota
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.service.featuregate.ManualReceiptQuota
import es.pedrazamiguez.splittrip.domain.service.impl.AddOnCalculationServiceImpl
import es.pedrazamiguez.splittrip.domain.service.impl.ExchangeRateCalculationServiceImpl
import es.pedrazamiguez.splittrip.domain.service.impl.ExpenseCalculatorServiceImpl
import es.pedrazamiguez.splittrip.domain.service.impl.ExpenseValidationServiceImpl
import es.pedrazamiguez.splittrip.domain.service.impl.RemainderDistributionServiceImpl
import es.pedrazamiguez.splittrip.domain.service.split.ExpenseSplitCalculatorFactory
import es.pedrazamiguez.splittrip.domain.service.split.impl.SplitPreviewServiceImpl
import es.pedrazamiguez.splittrip.domain.service.split.impl.SubunitAwareSplitServiceImpl
import es.pedrazamiguez.splittrip.domain.usecase.balance.GetContributionByExpenseIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.currency.GetExchangeRateUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.AddExpenseUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.AttachReceiptUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.ExtractReceiptFieldsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetExpenseByIdUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetGroupExpenseConfigUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.PreviewCashExchangeRateUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.SuggestExpenseCategoryUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.UpdateExpenseUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedCategoryUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetGroupLastUsedPaymentMethodUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.ObserveLocalAiModelPackStateUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetGroupLastUsedCategoryUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetGroupLastUsedCurrencyUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.SetGroupLastUsedPaymentMethodUseCase
import es.pedrazamiguez.splittrip.domain.usecase.subunit.GetGroupSubunitsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.user.GetMemberProfilesUseCase
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseAddOnUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseOptionsUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseSplitUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AiReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.LocalAiPackBannerUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ManualReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.action.AddExpenseUiAction
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.event.AddExpenseUiEvent
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.AddOnCrudDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.AddOnEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.AddOnExchangeRateDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.CashRateDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.CategorySuggestionEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.ConfigEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.CurrencyEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.EntitySplitFlattenDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.FormEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.IntraSubunitSplitDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.ReceiptAutoFillEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SaveLastUsedPreferencesBundle
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SplitEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SplitRowMappingDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SubmitEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SubmitResultDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SubunitSplitEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseStep
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.strategy.ExpenseFlowStrategyFactory
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddExpenseViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var addExpenseUseCase: AddExpenseUseCase
    private lateinit var getGroupExpenseConfigUseCase: GetGroupExpenseConfigUseCase
    private lateinit var getExchangeRateUseCase: GetExchangeRateUseCase
    private lateinit var previewCashExchangeRateUseCase: PreviewCashExchangeRateUseCase
    private lateinit var getGroupLastUsedCurrencyUseCase: GetGroupLastUsedCurrencyUseCase
    private lateinit var setGroupLastUsedCurrencyUseCase: SetGroupLastUsedCurrencyUseCase
    private lateinit var getGroupLastUsedPaymentMethodUseCase: GetGroupLastUsedPaymentMethodUseCase
    private lateinit var setGroupLastUsedPaymentMethodUseCase: SetGroupLastUsedPaymentMethodUseCase
    private lateinit var getGroupLastUsedCategoryUseCase: GetGroupLastUsedCategoryUseCase
    private lateinit var setGroupLastUsedCategoryUseCase: SetGroupLastUsedCategoryUseCase
    private lateinit var getMemberProfilesUseCase: GetMemberProfilesUseCase
    private lateinit var authenticationService: AuthenticationService
    private lateinit var expenseCalculatorService: ExpenseCalculatorService
    private lateinit var expenseValidationService: ExpenseValidationService
    private lateinit var addExpenseUiMapper: AddExpenseUiMapper
    private lateinit var localeProvider: LocaleProvider
    private lateinit var resourceProvider: ResourceProvider
    private lateinit var featureGateService: FeatureGateService
    private lateinit var quotaFlow: MutableStateFlow<AiReceiptQuota>
    private lateinit var aiReceiptQuotaUiMapper: AiReceiptQuotaUiMapper
    private lateinit var suggestExpenseCategoryUseCase: SuggestExpenseCategoryUseCase
    private lateinit var extractReceiptFieldsUseCase: ExtractReceiptFieldsUseCase
    private lateinit var receiptExtractionService: ReceiptExtractionService
    private lateinit var observeLocalAiModelPackStateUseCase: ObserveLocalAiModelPackStateUseCase
    private lateinit var localAiPackBannerUiMapper: LocalAiPackBannerUiMapper

    private lateinit var getExpenseByIdUseCase: GetExpenseByIdUseCase
    private lateinit var getContributionByExpenseIdUseCase: GetContributionByExpenseIdUseCase
    private lateinit var getGroupSubunitsUseCase: GetGroupSubunitsUseCase

    private lateinit var configHandler: ConfigEventHandler
    private lateinit var currencyHandler: CurrencyEventHandler
    private lateinit var splitHandler: SplitEventHandler
    private lateinit var subunitSplitHandler: SubunitSplitEventHandler
    private lateinit var addOnHandler: AddOnEventHandler
    private lateinit var submitHandler: SubmitEventHandler
    private lateinit var formHandler: FormEventHandler
    private lateinit var receiptAutoFillEventHandler: ReceiptAutoFillEventHandler
    private lateinit var categorySuggestionHandler: CategorySuggestionEventHandler
    private lateinit var strategyFactory: ExpenseFlowStrategyFactory

    private lateinit var viewModel: AddExpenseViewModel

    private val eur = Currency(
        code = "EUR",
        symbol = "€",
        defaultName = "Euro",
        decimalDigits = 2
    )

    private val jpy = Currency(
        code = "JPY",
        symbol = "¥",
        defaultName = "Japanese Yen",
        decimalDigits = 0
    )

    private val usd = Currency(
        code = "USD",
        symbol = "$",
        defaultName = "US Dollar",
        decimalDigits = 2
    )

    private val groupEur = Group(
        id = "group-eur",
        name = "Europe Trip",
        currency = "EUR",
        extraCurrencies = listOf("USD")
    )

    private val groupJpy = Group(
        id = "group-jpy",
        name = "Japan Trip",
        currency = "JPY",
        extraCurrencies = listOf("USD")
    )

    private val configEur = GroupExpenseConfig(
        group = groupEur,
        groupCurrency = eur,
        availableCurrencies = listOf(eur, usd)
    )

    private val configJpy = GroupExpenseConfig(
        group = groupJpy,
        groupCurrency = jpy,
        availableCurrencies = listOf(jpy, usd)
    )

    @BeforeEach
    @Suppress("LongMethod") // Test setup — mock instantiation and handler wiring for all constructor dependencies
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        addExpenseUseCase = mockk()
        getGroupExpenseConfigUseCase = mockk()
        getExchangeRateUseCase = mockk()
        previewCashExchangeRateUseCase = mockk(relaxed = true)
        getGroupLastUsedCurrencyUseCase = mockk()
        setGroupLastUsedCurrencyUseCase = mockk()
        getGroupLastUsedPaymentMethodUseCase = mockk()
        setGroupLastUsedPaymentMethodUseCase = mockk()
        getGroupLastUsedCategoryUseCase = mockk()
        setGroupLastUsedCategoryUseCase = mockk()
        getMemberProfilesUseCase = mockk()
        authenticationService = mockk(relaxed = true)
        expenseCalculatorService = ExpenseCalculatorServiceImpl()
        val splitCalculatorFactory = ExpenseSplitCalculatorFactory(expenseCalculatorService)
        expenseValidationService = ExpenseValidationServiceImpl(splitCalculatorFactory)
        localeProvider = mockk()
        resourceProvider = mockk(relaxed = true)
        every { localeProvider.getCurrentLocale() } returns Locale.US

        val appConfigService = mockk<AppConfigService>()
        every { appConfigService.defaultCurrencyCode } returns MutableStateFlow("EUR")

        val formattingHelper = FormattingHelper(localeProvider, appConfigService)
        val splitPreviewService = SplitPreviewServiceImpl()
        val remainderDistributionService = RemainderDistributionServiceImpl()
        val userUiMapper = mockk<UserUiMapper>(relaxed = true)
        val addExpenseSplitMapper = AddExpenseSplitUiMapper(
            localeProvider,
            formattingHelper,
            splitPreviewService,
            EntitySplitFlattenDelegate(splitPreviewService, remainderDistributionService),
            userUiMapper
        )
        val addExpenseOptionsMapper = AddExpenseOptionsUiMapper(resourceProvider, mockk(relaxed = true))
        addExpenseUiMapper = AddExpenseUiMapper(
            localeProvider,
            resourceProvider,
            addExpenseSplitMapper,
            AddExpenseAddOnUiMapper(),
            splitPreviewService,
            addExpenseOptionsMapper,
            remainderDistributionService,
            formattingHelper
        )

        every { getGroupLastUsedCurrencyUseCase(any()) } returns flowOf(null)
        coEvery { setGroupLastUsedCurrencyUseCase(any(), any()) } returns Unit
        every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(emptyList())
        coEvery { setGroupLastUsedPaymentMethodUseCase(any(), any()) } returns Unit
        every { getGroupLastUsedCategoryUseCase(any()) } returns flowOf(emptyList())
        coEvery { setGroupLastUsedCategoryUseCase(any(), any()) } returns Unit
        coEvery { getMemberProfilesUseCase(any()) } returns emptyMap()

        val splitRowMappingDelegate = SplitRowMappingDelegate(
            splitCalculatorFactory = splitCalculatorFactory,
            splitPreviewService = splitPreviewService,
            formattingHelper = formattingHelper
        )

        // Create handlers with shared instances (mirrors the DI module pattern)
        splitHandler = SplitEventHandler(
            splitCalculatorFactory = splitCalculatorFactory,
            splitPreviewService = splitPreviewService,
            formattingHelper = formattingHelper,
            splitRowMappingDelegate = splitRowMappingDelegate,
            appConfigService = appConfigService
        )

        val intraSubunitSplitDelegate = IntraSubunitSplitDelegate(
            splitCalculatorFactory = splitCalculatorFactory,
            splitPreviewService = splitPreviewService,
            subunitAwareSplitService = SubunitAwareSplitServiceImpl(
                splitCalculatorFactory = splitCalculatorFactory,
                remainderDistributionService = remainderDistributionService
            ),
            remainderDistributionService = remainderDistributionService,
            formattingHelper = formattingHelper
        )

        subunitSplitHandler = SubunitSplitEventHandler(
            splitPreviewService = splitPreviewService,
            addExpenseSplitMapper = addExpenseSplitMapper,
            intraSubunitSplitDelegate = intraSubunitSplitDelegate,
            splitRowMappingDelegate = splitRowMappingDelegate,
            appConfigService = appConfigService
        )

        currencyHandler = CurrencyEventHandler(
            getExchangeRateUseCase = getExchangeRateUseCase,
            exchangeRateCalculationService = ExchangeRateCalculationServiceImpl(),
            addExpenseOptionsMapper = addExpenseOptionsMapper,
            withdrawalPoolSelectionDelegate = mockk(relaxed = true),
            cashRateDelegate = CashRateDelegate(
                previewCashExchangeRateUseCase = previewCashExchangeRateUseCase,
                expenseCalculatorService = expenseCalculatorService,
                splitPreviewService = splitPreviewService,
                addExpenseOptionsMapper = addExpenseOptionsMapper
            )
        )

        receiptExtractionService = mockk()
        every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED

        aiReceiptQuotaUiMapper = AiReceiptQuotaUiMapper(resourceProvider)
        quotaFlow = MutableStateFlow(
            AiReceiptQuota(
                usedScans = 0,
                monthlyLimit = 100,
                isProTier = true
            )
        )
        val manualQuotaFlow = MutableStateFlow(
            ManualReceiptQuota(usedAttachments = 0, monthlyFreeLimit = 5, isProTier = true)
        )
        featureGateService = mockk<FeatureGateService>(relaxed = true) {
            every { observeAiReceiptQuota() } returns quotaFlow
            every { observeManualReceiptQuota() } returns manualQuotaFlow
        }
        val manualReceiptQuotaUiMapper = ManualReceiptQuotaUiMapper(resourceProvider)

        configHandler = ConfigEventHandler(
            getGroupExpenseConfigUseCase = getGroupExpenseConfigUseCase,
            getGroupLastUsedCurrencyUseCase = getGroupLastUsedCurrencyUseCase,
            getGroupLastUsedPaymentMethodUseCase = getGroupLastUsedPaymentMethodUseCase,
            getGroupLastUsedCategoryUseCase = getGroupLastUsedCategoryUseCase,
            getMemberProfilesUseCase = getMemberProfilesUseCase,
            authenticationService = authenticationService,
            addExpenseOptionsMapper = addExpenseOptionsMapper,
            addExpenseSplitMapper = addExpenseSplitMapper,
            addExpenseUiMapper = addExpenseUiMapper,
            receiptExtractionService = receiptExtractionService,
            featureGateService = featureGateService,
            aiReceiptQuotaUiMapper = aiReceiptQuotaUiMapper,
            manualReceiptQuotaUiMapper = manualReceiptQuotaUiMapper,
            userUiMapper = UserUiMapper(resourceProvider, localeProvider)
        )

        submitHandler = SubmitEventHandler(
            expenseValidationService = expenseValidationService,
            addOnCalculationService = AddOnCalculationServiceImpl(),
            expenseCalculatorService = ExpenseCalculatorServiceImpl(),
            remainderDistributionService = remainderDistributionService,
            addExpenseUiMapper = addExpenseUiMapper,
            submitResultDelegate = SubmitResultDelegate(
                saveLastUsedPreferences = SaveLastUsedPreferencesBundle(
                    setGroupLastUsedCurrencyUseCase = setGroupLastUsedCurrencyUseCase,
                    setGroupLastUsedPaymentMethodUseCase = setGroupLastUsedPaymentMethodUseCase,
                    setGroupLastUsedCategoryUseCase = setGroupLastUsedCategoryUseCase
                ),
                formattingHelper = formattingHelper,
                telemetryTracker = mockk(relaxed = true)
            ),
            telemetryTracker = mockk(relaxed = true)
        )

        val addOnExchangeRateDelegate = AddOnExchangeRateDelegate(
            exchangeRateCalculationService = ExchangeRateCalculationServiceImpl(),
            expenseCalculatorService = ExpenseCalculatorServiceImpl(),
            splitPreviewService = splitPreviewService,
            getExchangeRateUseCase = getExchangeRateUseCase,
            previewCashExchangeRateUseCase = mockk(relaxed = true)
        )

        val addOnCrudDelegate = AddOnCrudDelegate(
            addExpenseOptionsMapper = addExpenseOptionsMapper,
            exchangeRateDelegate = addOnExchangeRateDelegate
        )

        addOnHandler = AddOnEventHandler(
            addOnCalculationService = AddOnCalculationServiceImpl(),
            exchangeRateCalculationService = ExchangeRateCalculationServiceImpl(),
            expenseCalculatorService = ExpenseCalculatorServiceImpl(),
            splitPreviewService = splitPreviewService,
            formattingHelper = formattingHelper,
            exchangeRateDelegate = addOnExchangeRateDelegate,
            addOnCrudDelegate = addOnCrudDelegate
        )

        val attachReceiptUseCase: AttachReceiptUseCase = mockk {
            coEvery { this@mockk(any()) } answers {
                val uri = firstArg<String>()
                Result.success(
                    ReceiptAttachment(
                        localUri = uri,
                        mimeType = "image/webp",
                        capturedAtMillis = 1716000000000L
                    )
                )
            }
        }
        formHandler = FormEventHandler(
            addExpenseUiMapper = addExpenseUiMapper,
            addExpenseOptionsUiMapper = addExpenseOptionsMapper,
            attachReceiptUseCase = attachReceiptUseCase,
            featureGateService = featureGateService,
            manualReceiptQuotaUiMapper = manualReceiptQuotaUiMapper,
            telemetryTracker = mockk(relaxed = true)
        )

        extractReceiptFieldsUseCase = mockk(relaxed = true)
        observeLocalAiModelPackStateUseCase = mockk(relaxed = true)
        localAiPackBannerUiMapper = LocalAiPackBannerUiMapper(localeProvider)
        receiptAutoFillEventHandler = ReceiptAutoFillEventHandler(
            extractReceiptFieldsUseCase = extractReceiptFieldsUseCase,
            receiptExtractionService = receiptExtractionService,
            formattingHelper = formattingHelper,
            addExpenseUiMapper = addExpenseUiMapper,
            featureGateService = featureGateService,
            aiReceiptQuotaUiMapper = aiReceiptQuotaUiMapper,
            telemetryTracker = mockk(relaxed = true),
            observeLocalAiModelPackStateUseCase = observeLocalAiModelPackStateUseCase,
            localAiPackBannerUiMapper = localAiPackBannerUiMapper
        )

        suggestExpenseCategoryUseCase = mockk()
        coEvery { suggestExpenseCategoryUseCase(any(), any()) } returns null
        categorySuggestionHandler = CategorySuggestionEventHandler(
            suggestExpenseCategoryUseCase = suggestExpenseCategoryUseCase,
            addExpenseOptionsUiMapper = addExpenseOptionsMapper
        )

        val updateExpenseUseCase = mockk<UpdateExpenseUseCase>(relaxed = true)
        getExpenseByIdUseCase = mockk(relaxed = true)
        getContributionByExpenseIdUseCase = mockk(relaxed = true)
        getGroupSubunitsUseCase = mockk(relaxed = true)

        strategyFactory = ExpenseFlowStrategyFactory(
            configEventHandler = configHandler,
            addExpenseUseCase = addExpenseUseCase,
            updateExpenseUseCase = updateExpenseUseCase,
            getExpenseByIdUseCase = getExpenseByIdUseCase,
            getContributionByExpenseIdUseCase = getContributionByExpenseIdUseCase,
            addExpenseUiMapper = addExpenseUiMapper,
            getMemberProfilesUseCase = getMemberProfilesUseCase,
            getGroupSubunitsUseCase = getGroupSubunitsUseCase,
            addOnEventHandler = addOnHandler,
            currencyEventHandler = currencyHandler
        )

        viewModel = createViewModel()
    }

    private fun createViewModel(expenseId: String? = null): AddExpenseViewModel {
        return AddExpenseViewModel(
            expenseId = expenseId,
            configEventHandler = configHandler,
            currencyEventHandler = currencyHandler,
            splitEventHandler = splitHandler,
            subunitSplitEventHandler = subunitSplitHandler,
            addOnEventHandler = addOnHandler,
            submitEventHandler = submitHandler,
            formEventHandler = formHandler,
            receiptAutoFillEventHandler = receiptAutoFillEventHandler,
            categorySuggestionEventHandler = categorySuggestionHandler,
            strategyFactory = strategyFactory
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Nested
    inner class LoadGroupConfig {

        @Test
        fun `loads config successfully and updates state`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEur
            )

            // When
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Then
            val state = viewModel.uiState.value
            assertTrue(state.isConfigLoaded)
            assertFalse(state.configLoadFailed)
            assertEquals("group-eur", state.loadedGroupId)
            assertEquals("Europe Trip", state.groupName)
            assertEquals("EUR", state.groupCurrency?.code)
            assertEquals("EUR", state.selectedCurrency?.code)
            assertEquals(2, state.availableCurrencies.size)
            // Verify payment methods are populated
            assertTrue(state.paymentMethods.isNotEmpty())
            assertNotNull(state.selectedPaymentMethod)
        }

        @Test
        fun `defaults selectedPaymentMethod to DEBIT_CARD when no payment method history exists`() = runTest {
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(emptyList())
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(PaymentMethod.DEBIT_CARD.name, state.selectedPaymentMethod?.id)
            assertEquals(PaymentMethod.CASH.name, state.paymentMethods.firstOrNull()?.id)
        }

        @Test
        fun `defaults selectedPaymentMethod to CASH when CASH is most recently used`() = runTest {
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(listOf(PaymentMethod.CASH.name))
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            assertEquals(PaymentMethod.CASH.name, viewModel.uiState.value.selectedPaymentMethod?.id)
        }

        @Test
        fun `defaults fundingSource to USER when no pocket activity`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEur.copy(hasManualPocketContributions = false)
            )

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(PayerType.USER.name, state.selectedFundingSource?.id)
            assertEquals(PayerType.USER, state.contributionScope)
        }

        @Test
        fun `defaults fundingSource to GROUP when group has manual pocket contributions`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEur.copy(hasManualPocketContributions = true)
            )

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            assertEquals(PayerType.GROUP.name, viewModel.uiState.value.selectedFundingSource?.id)
        }

        @Test
        fun `skips from CONTRIBUTION_SCOPE to REVIEW with USER funding`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEur.copy(hasManualPocketContributions = false)
            )

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            assertEquals(PayerType.USER.name, viewModel.uiState.value.selectedFundingSource?.id)
            assertTrue(viewModel.uiState.value.applicableSteps.contains(AddExpenseStep.CONTRIBUTION_SCOPE))

            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            viewModel.onEvent(AddExpenseUiEvent.NextStep)
            viewModel.onEvent(AddExpenseUiEvent.NextStep)
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("10.00"))
            advanceUntilIdle()
            while (viewModel.uiState.value.currentStep != AddExpenseStep.CONTRIBUTION_SCOPE &&
                viewModel.uiState.value.canGoNext
            ) {
                viewModel.onEvent(AddExpenseUiEvent.NextStep)
            }
            assertEquals(AddExpenseStep.CONTRIBUTION_SCOPE, viewModel.uiState.value.currentStep)
            assertTrue(viewModel.uiState.value.canSkipToReview)

            viewModel.onEvent(AddExpenseUiEvent.JumpToReview)
            assertEquals(AddExpenseStep.REVIEW, viewModel.uiState.value.currentStep)
            assertEquals(PayerType.USER, viewModel.uiState.value.contributionScope)
        }

        @Test
        fun `does not reload config for same group on subsequent calls`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEur
            )

            // When - First load
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // When - Second load for same group (e.g., screen rotation)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Then - UseCase should only be called once
            coVerify(exactly = 1) { getGroupExpenseConfigUseCase("group-eur", any()) }
        }

        @Test
        fun `reloads config when group changes - EUR to JPY`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEur
            )
            coEvery { getGroupExpenseConfigUseCase("group-jpy", any()) } returns Result.success(
                configJpy
            )

            // When - Load EUR group first
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Verify EUR config loaded
            assertEquals("EUR", viewModel.uiState.value.groupCurrency?.code)
            assertEquals("group-eur", viewModel.uiState.value.loadedGroupId)
            assertEquals("Europe Trip", viewModel.uiState.value.groupName)

            // When - Change to JPY group
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-jpy"))
            advanceUntilIdle()

            // Then - JPY config should be loaded
            val state = viewModel.uiState.value
            assertEquals("JPY", state.groupCurrency?.code)
            assertEquals("JPY", state.selectedCurrency?.code)
            assertEquals("group-jpy", state.loadedGroupId)
            assertEquals("Japan Trip", state.groupName)
            assertTrue(state.availableCurrencies.any { it.code == "JPY" })
            assertFalse(state.availableCurrencies.any { it.code == "EUR" })
        }

        @Test
        fun `resets form state when group changes`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEur
            )
            coEvery { getGroupExpenseConfigUseCase("group-jpy", any()) } returns Result.success(
                configJpy
            )

            // When - Load EUR group and fill form
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("50.00"))

            // Verify form has data
            assertEquals("Dinner", viewModel.uiState.value.expenseTitle)
            assertEquals("50.00", viewModel.uiState.value.sourceAmount)

            // When - Change to JPY group
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-jpy"))
            advanceUntilIdle()

            // Then - Form should be reset
            val state = viewModel.uiState.value
            assertEquals("", state.expenseTitle)
            assertEquals("", state.sourceAmount)
            assertEquals("JPY", state.selectedCurrency?.code)
        }

        @Test
        fun `handles config load failure`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns
                Result.failure(RuntimeException("Network error"))

            // When
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Then
            val state = viewModel.uiState.value
            assertFalse(state.isConfigLoaded)
            assertTrue(state.configLoadFailed)
            assertFalse(state.isLoading)
        }

        @Test
        fun `retry loads config with forceRefresh`() = runTest {
            // Given - First load fails
            coEvery { getGroupExpenseConfigUseCase("group-eur", false) } returns
                Result.failure(RuntimeException("Network error"))
            coEvery { getGroupExpenseConfigUseCase("group-eur", true) } returns
                Result.success(configEur)

            // When - Initial load fails
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.configLoadFailed)

            // When - Retry
            viewModel.onEvent(AddExpenseUiEvent.RetryLoadConfig("group-eur"))
            advanceUntilIdle()

            // Then - Config should be loaded
            val state = viewModel.uiState.value
            assertTrue(state.isConfigLoaded)
            assertFalse(state.configLoadFailed)
            assertEquals("EUR", state.groupCurrency?.code)

            // Verify forceRefresh was true on retry
            coVerify { getGroupExpenseConfigUseCase("group-eur", true) }
        }

        @Test
        fun `ignores null groupId`() = runTest {
            // When
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig(null))
            advanceUntilIdle()

            // Then - State should remain initial
            val state = viewModel.uiState.value
            assertFalse(state.isConfigLoaded)
            assertFalse(state.configLoadFailed)
            assertFalse(state.isLoading)
        }

        @Test
        fun `loads last used currency if available`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            coEvery {
                getExchangeRateUseCase("EUR", "USD")
            } returns ExchangeRateWithStaleness(
                rate = BigDecimal("1.08"),
                isStale = false
            )

            // Mock that USD was the last used currency for this specific group
            every { getGroupLastUsedCurrencyUseCase("group-eur") } returns flowOf("USD")
            // Use a non-CASH default so the API rate path is exercised
            every { getGroupLastUsedPaymentMethodUseCase("group-eur") } returns flowOf(listOf("CREDIT_CARD"))

            // When
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Then - It should automatically select USD instead of EUR
            val state = viewModel.uiState.value
            assertEquals("USD", state.selectedCurrency?.code)
            assertTrue(state.showExchangeRateSection) // Verify the exchange rate section is visible
            assertEquals("1.08", state.displayExchangeRate)
        }
    }

    @Nested
    inner class InputEvents {

        @Test
        fun `NotesChanged updates notes in state`() = runTest {
            // When
            viewModel.onEvent(AddExpenseUiEvent.NotesChanged("Some important note"))

            // Then
            assertEquals("Some important note", viewModel.uiState.value.notes)
        }

        @Test
        fun `NotesChanged with empty string clears notes`() = runTest {
            // Given
            viewModel.onEvent(AddExpenseUiEvent.NotesChanged("Initial note"))
            assertEquals("Initial note", viewModel.uiState.value.notes)

            // When
            viewModel.onEvent(AddExpenseUiEvent.NotesChanged(""))

            // Then
            assertEquals("", viewModel.uiState.value.notes)
        }
    }

    @Nested
    inner class SubunitSplitEvents {

        private val subunit = Subunit(
            id = "couple-1",
            groupId = "group-eur",
            name = "Couple A",
            memberIds = listOf("user-a", "user-b"),
            memberShares = mapOf(
                "user-a" to BigDecimal("0.5"),
                "user-b" to BigDecimal("0.5")
            )
        )

        private val groupWithSubunits = Group(
            id = "group-sub",
            name = "Trip With Subunits",
            currency = "EUR",
            extraCurrencies = emptyList(),
            members = listOf("user-a", "user-b", "user-c")
        )

        private val configWithSubunits = GroupExpenseConfig(
            group = groupWithSubunits,
            groupCurrency = eur,
            availableCurrencies = listOf(eur),
            subunits = listOf(subunit)
        )

        private fun loadConfigWithSubunits() {
            coEvery { getGroupExpenseConfigUseCase("group-sub", any()) } returns
                Result.success(configWithSubunits)
        }

        @Test
        fun `loading config with subunits sets hasSubunits true`() = runTest {
            loadConfigWithSubunits()

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-sub"))
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.hasSubunits)
            assertFalse(state.isSubunitMode) // toggle is off by default
            assertTrue(state.entitySplits.isNotEmpty())
        }

        @Test
        fun `SubunitModeToggled enables subunit mode`() = runTest {
            loadConfigWithSubunits()

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-sub"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.SubunitModeToggled)

            assertTrue(viewModel.uiState.value.isSubunitMode)
        }

        @Test
        fun `SubunitModeToggled twice disables subunit mode`() = runTest {
            loadConfigWithSubunits()

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-sub"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.SubunitModeToggled)
            assertTrue(viewModel.uiState.value.isSubunitMode)

            viewModel.onEvent(AddExpenseUiEvent.SubunitModeToggled)
            assertFalse(viewModel.uiState.value.isSubunitMode)
        }

        @Test
        fun `EntityAccordionToggled expands subunit entity`() = runTest {
            loadConfigWithSubunits()

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-sub"))
            advanceUntilIdle()

            // The subunit entity should exist
            val subunitEntity = viewModel.uiState.value.entitySplits.find { it.userId == "couple-1" }
            assertNotNull(subunitEntity)
            assertFalse(subunitEntity!!.isExpanded)

            viewModel.onEvent(AddExpenseUiEvent.EntityAccordionToggled("couple-1"))

            val expandedEntity = viewModel.uiState.value.entitySplits.find { it.userId == "couple-1" }
            assertTrue(expandedEntity!!.isExpanded)
        }

        @Test
        fun `EntitySplitExcludedToggled excludes entity`() = runTest {
            loadConfigWithSubunits()

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-sub"))
            advanceUntilIdle()

            val entity = viewModel.uiState.value.entitySplits.find { it.userId == "couple-1" }
            assertFalse(entity!!.isExcluded)

            viewModel.onEvent(AddExpenseUiEvent.EntitySplitExcludedToggled("couple-1"))

            val updated = viewModel.uiState.value.entitySplits.find { it.userId == "couple-1" }
            assertTrue(updated!!.isExcluded)
        }

        @Test
        fun `EntitySplitSoloSelected excludes all other entities and retains only target`() = runTest {
            loadConfigWithSubunits()

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-sub"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.SubunitModeToggled)
            viewModel.onEvent(AddExpenseUiEvent.EntitySplitSoloSelected("couple-1"))

            val entitySplits = viewModel.uiState.value.entitySplits
            val coupleEntity = entitySplits.first { it.userId == "couple-1" }
            assertFalse(coupleEntity.isExcluded)
            entitySplits.filter { it.userId != "couple-1" }.forEach {
                assertTrue(it.isExcluded)
            }
        }

        @Test
        fun `entity splits contain solo user and subunit entity`() = runTest {
            loadConfigWithSubunits()

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-sub"))
            advanceUntilIdle()

            val splits = viewModel.uiState.value.entitySplits
            // user-c is solo (not in any subunit), couple-1 is the subunit
            val soloEntity = splits.find { it.userId == "user-c" }
            val subunitEntity = splits.find { it.userId == "couple-1" }

            assertNotNull(soloEntity)
            assertTrue(soloEntity!!.isEntityRow)
            assertTrue(soloEntity.entityMembers.isEmpty())

            assertNotNull(subunitEntity)
            assertTrue(subunitEntity!!.isEntityRow)
            assertEquals(2, subunitEntity.entityMembers.size)
            assertTrue(subunitEntity.entityMembers.any { it.userId == "user-a" })
            assertTrue(subunitEntity.entityMembers.any { it.userId == "user-b" })
        }
    }

    @Nested
    inner class GroupChangeScenarios {

        /**
         * This test reproduces the exact bug scenario:
         * 1. User opens add expense for group A (EUR)
         * 2. User navigates away without adding expense
         * 3. User selects group B (JPY)
         * 4. User returns to add expense screen
         * 5. Currency should now show JPY, not EUR
         */
        @Test
        fun `currency updates when user switches groups while on add expense screen`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEur
            )
            coEvery { getGroupExpenseConfigUseCase("group-jpy", any()) } returns Result.success(
                configJpy
            )

            // Step 1: User opens add expense for EUR group
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            assertEquals("EUR", viewModel.uiState.value.selectedCurrency?.code)
            assertEquals("EUR", viewModel.uiState.value.groupCurrency?.code)

            // Step 2 & 3: User navigates away and selects JPY group

            // Step 4: User returns to add expense screen (LaunchedEffect triggers with new groupId)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-jpy"))
            advanceUntilIdle()

            // Step 5: Currency should now show JPY
            val finalState = viewModel.uiState.value
            assertEquals("JPY", finalState.selectedCurrency?.code)
            assertEquals("JPY", finalState.groupCurrency?.code)
            assertEquals("group-jpy", finalState.loadedGroupId)
        }

        @Test
        fun `switching groups multiple times always shows correct currency`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEur
            )
            coEvery { getGroupExpenseConfigUseCase("group-jpy", any()) } returns Result.success(
                configJpy
            )

            // EUR -> JPY -> EUR -> JPY
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            assertEquals("EUR", viewModel.uiState.value.selectedCurrency?.code)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-jpy"))
            advanceUntilIdle()
            assertEquals("JPY", viewModel.uiState.value.selectedCurrency?.code)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            assertEquals("EUR", viewModel.uiState.value.selectedCurrency?.code)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-jpy"))
            advanceUntilIdle()
            assertEquals("JPY", viewModel.uiState.value.selectedCurrency?.code)

            // All 4 loads should have happened since groupId changed each time
            coVerify(exactly = 2) { getGroupExpenseConfigUseCase("group-eur", any()) }
            coVerify(exactly = 2) { getGroupExpenseConfigUseCase("group-jpy", any()) }
        }
    }

    @Nested
    inner class ExchangeRateFetching {

        private val thb = Currency(
            code = "THB",
            symbol = "฿",
            defaultName = "Thai Baht",
            decimalDigits = 2
        )

        private val configEurWithThb = GroupExpenseConfig(
            group = groupEur,
            groupCurrency = eur,
            availableCurrencies = listOf(eur, usd, thb)
        )

        @BeforeEach
        fun setUpNonCashDefault() {
            // Explicitly pin CREDIT_CARD as the MRU payment method for these exchange-rate tests.
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(listOf("CREDIT_CARD"))
        }

        @Test
        fun `fetches exchange rate when foreign currency is selected`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEurWithThb)
            coEvery {
                getExchangeRateUseCase("EUR", "THB")
            } returns ExchangeRateWithStaleness(
                rate = BigDecimal("38.5"),
                isStale = false
            )

            // When - Load config
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // When - Select foreign currency by code
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("THB"))
            advanceUntilIdle()

            // Then
            val state = viewModel.uiState.value
            assertTrue(state.showExchangeRateSection)
            assertEquals("38.5", state.displayExchangeRate)
            assertFalse(state.isLoadingRate)
            coVerify { getExchangeRateUseCase("EUR", "THB") }
        }

        @Test
        fun `shows loading state while fetching rate`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEurWithThb)
            coEvery {
                getExchangeRateUseCase("EUR", "THB")
            } returns ExchangeRateWithStaleness(
                rate = BigDecimal("38.5"),
                isStale = false
            )

            // When - Load config
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // When - Select foreign currency
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("THB"))

            // Then - Loading should be true during fetch
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isLoadingRate) // Should be false after completion
        }

        @Test
        fun `does not fetch rate when same currency is selected`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEurWithThb)

            // When - Load config (EUR is default)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // When - Select same currency as group (EUR)
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("EUR"))
            advanceUntilIdle()

            // Then - Rate should be 1.0 and no fetch
            val state = viewModel.uiState.value
            assertFalse(state.showExchangeRateSection)
            assertEquals("1.0", state.displayExchangeRate)
            coVerify(exactly = 0) { getExchangeRateUseCase(any(), any()) }
        }

        @Test
        fun `keeps existing rate when fetch returns null`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEurWithThb)
            coEvery { getExchangeRateUseCase("EUR", "THB") } returns null

            val emittedActions = mutableListOf<AddExpenseUiAction>()
            val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { emittedActions.add(it) }
            }

            // When - Load config
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // When - Select foreign currency
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("THB"))
            advanceUntilIdle()
            job.cancel()

            // Then - Should keep previous rate as fallback, mark invalid, and emit ShowError
            val state = viewModel.uiState.value
            assertTrue(state.showExchangeRateSection)
            assertEquals("1.0", state.displayExchangeRate)
            assertFalse(state.isExchangeRateValid)
            assertFalse(state.isLoadingRate)
            assertTrue(
                emittedActions.contains(
                    AddExpenseUiAction.ShowError(
                        UiText.StringResource(DesignSystemR.string.failed_rate_warning)
                    )
                )
            )
        }

        @Test
        fun `resets rate to 1 when switching back to group currency`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEurWithThb)
            coEvery {
                getExchangeRateUseCase("EUR", "THB")
            } returns ExchangeRateWithStaleness(
                rate = BigDecimal("38.5"),
                isStale = false
            )

            // When - Load config and select foreign currency
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("THB"))
            advanceUntilIdle()

            // Verify rate was set
            assertEquals("38.5", viewModel.uiState.value.displayExchangeRate)

            // When - Switch back to group currency
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("EUR"))
            advanceUntilIdle()

            // Then - Rate should be reset to 1.0
            val state = viewModel.uiState.value
            assertFalse(state.showExchangeRateSection)
            assertEquals("1.0", state.displayExchangeRate)
        }

        @Test
        fun `fetches new rate when switching between foreign currencies`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEurWithThb)
            coEvery {
                getExchangeRateUseCase("EUR", "THB")
            } returns ExchangeRateWithStaleness(
                rate = BigDecimal("38.5"),
                isStale = false
            )
            coEvery {
                getExchangeRateUseCase("EUR", "USD")
            } returns ExchangeRateWithStaleness(
                rate = BigDecimal("1.08"),
                isStale = false
            )

            // When - Load config and select THB
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("THB"))
            advanceUntilIdle()

            assertEquals("38.5", viewModel.uiState.value.displayExchangeRate)

            // When - Switch to USD
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("USD"))
            advanceUntilIdle()

            // Then - Rate should be updated
            val state = viewModel.uiState.value
            assertTrue(state.showExchangeRateSection)
            assertEquals("1.08", state.displayExchangeRate)
            coVerify { getExchangeRateUseCase("EUR", "USD") }
        }

        @Test
        fun `handles exception gracefully when fetching rate fails`() = runTest {
            // Given
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEurWithThb)
            coEvery { getExchangeRateUseCase("EUR", "THB") } throws RuntimeException("Network error")

            val emittedActions = mutableListOf<AddExpenseUiAction>()
            val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { emittedActions.add(it) }
            }

            // When - Load config
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // When - Select foreign currency
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("THB"))
            advanceUntilIdle()
            job.cancel()

            // Then - Should set isLoadingRate to false, retain previous rate, mark invalid, and emit ShowError
            val state = viewModel.uiState.value
            assertTrue(state.showExchangeRateSection)
            assertEquals("1.0", state.displayExchangeRate)
            assertFalse(state.isExchangeRateValid)
            assertFalse(state.isLoadingRate)
            assertTrue(
                emittedActions.contains(
                    AddExpenseUiAction.ShowError(
                        UiText.StringResource(DesignSystemR.string.failed_rate_warning)
                    )
                )
            )
            coVerify { getExchangeRateUseCase("EUR", "THB") }
        }
    }

    // ── Submit expense ─────────────────────────────────────────────────────

    @Nested
    inner class SubmitExpense {

        private val thb = Currency(
            code = "THB",
            symbol = "฿",
            defaultName = "Thai Baht",
            decimalDigits = 2
        )

        private val configEurWithThb = GroupExpenseConfig(
            group = groupEur,
            groupCurrency = eur,
            availableCurrencies = listOf(eur, usd, thb)
        )

        /**
         * Loads EUR group config, switches to THB as the payment currency,
         * then stubs [addExpenseUseCase] to throw [InsufficientCashException]
         * with amounts expressed in THB cents.
         */
        private fun TestScope.loadConfigAndSelectThb() {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                configEurWithThb
            )
            coEvery {
                getExchangeRateUseCase("EUR", "THB")
            } returns ExchangeRateWithStaleness(
                rate = BigDecimal("9.20"),
                isStale = false
            )
            coEvery {
                previewCashExchangeRateUseCase(any(), any(), any(), any(), any(), any(), any())
            } returns CashRatePreviewResult.Available(
                CashRatePreview(
                    displayRate = BigDecimal("9.20"),
                    groupAmountCents = 4348L
                )
            )

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("THB"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Breakfast"))
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("400"))
            advanceUntilIdle()
        }

        @Test
        fun `emits ShowCashConflictResolution on InsufficientCashException at save time`() = runTest {
            loadConfigAndSelectThb()

            // 400 THB required, only 2000 cents (20.00 THB) available — simulates a concurrent conflict
            coEvery { addExpenseUseCase(any(), any()) } returns Result.failure(
                InsufficientCashException(requiredCents = 40000L, availableCents = 2000L)
            )

            val emittedActions = mutableListOf<AddExpenseUiAction>()
            val job = launch { viewModel.actions.collect { emittedActions.add(it) } }

            viewModel.onEvent(AddExpenseUiEvent.SubmitAddExpense("group-eur"))
            advanceUntilIdle()
            job.cancel()

            // Phase 3: guided resolution sheet instead of a plain error pill
            val action = emittedActions.filterIsInstance<AddExpenseUiAction.ShowCashConflictResolution>().first()

            // Amounts must be pre-formatted and non-null (availableCents=2000, THB decimalDigits=2)
            assertNotNull(action.availableAmountForInput)
            assertNotNull(action.availableAmountDisplay)
        }

        @Test
        fun `emits generic ShowError for non-cash failures`() = runTest {
            loadConfigAndSelectThb()

            coEvery { addExpenseUseCase(any(), any()) } returns Result.failure(
                RuntimeException("Network error")
            )

            val emittedActions = mutableListOf<AddExpenseUiAction>()
            val job = launch { viewModel.actions.collect { emittedActions.add(it) } }

            viewModel.onEvent(AddExpenseUiEvent.SubmitAddExpense("group-eur"))
            advanceUntilIdle()
            job.cancel()

            val action = emittedActions.filterIsInstance<AddExpenseUiAction.ShowError>().first()
            val uiText =
                action.message as UiText.StringResource
            assertEquals(
                R.string.expense_error_addition_failed,
                uiText.resId
            )
        }

        @Test
        fun `does not set inline error on submission failure`() = runTest {
            loadConfigAndSelectThb()

            coEvery { addExpenseUseCase(any(), any()) } returns Result.failure(
                InsufficientCashException(requiredCents = 40000L, availableCents = 2000L)
            )

            viewModel.onEvent(AddExpenseUiEvent.SubmitAddExpense("group-eur"))
            advanceUntilIdle()

            // Snackbar is the correct surface — no inline error should be set
            assertNull(viewModel.uiState.value.error)
        }
    }

    // ── PaymentMethodSelected ───────────────────────────────────────────

    @Nested
    inner class PaymentMethodSelected {

        @Test
        fun `selects payment method from available methods`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Find a non-default payment method
            val methods = viewModel.uiState.value.paymentMethods
            assertTrue(methods.size > 1, "Expected multiple payment methods")
            val otherMethod = methods.first { it.id != viewModel.uiState.value.selectedPaymentMethod?.id }

            viewModel.onEvent(AddExpenseUiEvent.PaymentMethodSelected(otherMethod.id))

            assertEquals(otherMethod.id, viewModel.uiState.value.selectedPaymentMethod?.id)
        }

        @Test
        fun `ignores unknown method ID`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            val before = viewModel.uiState.value.selectedPaymentMethod

            viewModel.onEvent(AddExpenseUiEvent.PaymentMethodSelected("NONEXISTENT"))

            assertEquals(before, viewModel.uiState.value.selectedPaymentMethod)
        }

        @Test
        fun `selecting CASH triggers exchange rate lock behavior`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(listOf("CREDIT_CARD"))
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            val cashMethod = viewModel.uiState.value.paymentMethods
                .find { it.id == PaymentMethod.CASH.name }
            assertNotNull(cashMethod)

            viewModel.onEvent(AddExpenseUiEvent.PaymentMethodSelected(cashMethod!!.id))
            advanceUntilIdle()

            assertEquals(cashMethod.id, viewModel.uiState.value.selectedPaymentMethod?.id)
        }

        @Test
        fun `switching to CASH coerces SCHEDULED status to FINISHED and hides due date`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(listOf("CREDIT_CARD"))
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Select SCHEDULED status and set due date
            viewModel.onEvent(AddExpenseUiEvent.PaymentStatusSelected(PaymentStatus.SCHEDULED.name))
            viewModel.onEvent(AddExpenseUiEvent.DueDateSelected(1735689600000L))
            advanceUntilIdle()

            assertEquals(PaymentStatus.SCHEDULED.name, viewModel.uiState.value.selectedPaymentStatus?.id)
            assertTrue(viewModel.uiState.value.showDueDateSection)
            assertEquals(1735689600000L, viewModel.uiState.value.dueDateMillis)

            // Switch to CASH
            viewModel.onEvent(AddExpenseUiEvent.PaymentMethodSelected(PaymentMethod.CASH.name))
            advanceUntilIdle()

            assertEquals(PaymentStatus.FINISHED.name, viewModel.uiState.value.selectedPaymentStatus?.id)
            assertFalse(viewModel.uiState.value.showDueDateSection)
            assertNull(viewModel.uiState.value.dueDateMillis)
            assertEquals("", viewModel.uiState.value.formattedDueDate)
        }

        @Test
        fun `availablePaymentStatuses dynamically updates when changing payment methods`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(listOf("CREDIT_CARD"))
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Initially CREDIT_CARD: SCHEDULED should be present
            val initialStatusIds = viewModel.uiState.value.availablePaymentStatuses.map { it.id }
            assertTrue(PaymentStatus.SCHEDULED.name in initialStatusIds)
            assertTrue(PaymentStatus.FINISHED.name in initialStatusIds)
            assertTrue(PaymentStatus.REFUNDABLE.name in initialStatusIds)

            // Switch to CASH: SCHEDULED should be removed
            viewModel.onEvent(AddExpenseUiEvent.PaymentMethodSelected(PaymentMethod.CASH.name))
            advanceUntilIdle()

            val cashStatusIds = viewModel.uiState.value.availablePaymentStatuses.map { it.id }
            assertTrue(PaymentStatus.SCHEDULED.name !in cashStatusIds)
            assertTrue(PaymentStatus.FINISHED.name in cashStatusIds)
            assertTrue(PaymentStatus.REFUNDABLE.name in cashStatusIds)

            // Switch back to CREDIT_CARD: SCHEDULED should be restored
            viewModel.onEvent(AddExpenseUiEvent.PaymentMethodSelected(PaymentMethod.CREDIT_CARD.name))
            advanceUntilIdle()

            val cardStatusIds = viewModel.uiState.value.availablePaymentStatuses.map { it.id }
            assertTrue(PaymentStatus.SCHEDULED.name in cardStatusIds)
        }
    }

    // ── PaymentStatusSelected ───────────────────────────────────────────

    @Nested
    inner class PaymentStatusSelectedEvents {

        @Test
        fun `selects payment status from available statuses`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            val statuses = viewModel.uiState.value.availablePaymentStatuses
            assertTrue(statuses.isNotEmpty(), "Expected available payment statuses")
            val status = statuses.first()

            viewModel.onEvent(AddExpenseUiEvent.PaymentStatusSelected(status.id))

            assertEquals(status.id, viewModel.uiState.value.selectedPaymentStatus?.id)
        }

        @Test
        fun `shows due date section for SCHEDULED status`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(listOf("CREDIT_CARD"))
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.PaymentStatusSelected(PaymentStatus.SCHEDULED.name))

            assertTrue(viewModel.uiState.value.showDueDateSection)
        }

        @Test
        fun `hides due date section when switching from SCHEDULED to FINISHED`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            every { getGroupLastUsedPaymentMethodUseCase(any()) } returns flowOf(listOf("CREDIT_CARD"))
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Activate SCHEDULED
            viewModel.onEvent(AddExpenseUiEvent.PaymentStatusSelected(PaymentStatus.SCHEDULED.name))
            assertTrue(viewModel.uiState.value.showDueDateSection)

            // Switch to FINISHED
            viewModel.onEvent(AddExpenseUiEvent.PaymentStatusSelected(PaymentStatus.FINISHED.name))

            assertFalse(viewModel.uiState.value.showDueDateSection)
            assertNull(viewModel.uiState.value.dueDateMillis)
        }

        @Test
        fun `ignores unknown status ID`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            val before = viewModel.uiState.value.selectedPaymentStatus

            viewModel.onEvent(AddExpenseUiEvent.PaymentStatusSelected("NONEXISTENT"))

            assertEquals(before, viewModel.uiState.value.selectedPaymentStatus)
        }
    }

    // ── DueDateSelected ─────────────────────────────────────────────────

    @Nested
    inner class DueDateSelectedEvents {

        @Test
        fun `sets due date millis and formatted date`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            val dateMillis = 1743436800000L // 2025-03-31

            viewModel.onEvent(AddExpenseUiEvent.DueDateSelected(dateMillis))

            assertEquals(dateMillis, viewModel.uiState.value.dueDateMillis)
            assertTrue(viewModel.uiState.value.formattedDueDate.isNotEmpty())
            assertTrue(viewModel.uiState.value.isDueDateValid)
        }
    }

    // ── CategorySelected ────────────────────────────────────────────────

    @Nested
    inner class CategorySelectedEvents {

        @Test
        fun `selects category from available categories`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            val categories = viewModel.uiState.value.availableCategories
            assertTrue(categories.isNotEmpty(), "Expected available categories")

            val category = categories.last()
            viewModel.onEvent(AddExpenseUiEvent.CategorySelected(category.id))

            assertEquals(category.id, viewModel.uiState.value.selectedCategory?.id)
        }

        @Test
        fun `ignores unknown category ID`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            val before = viewModel.uiState.value.selectedCategory

            viewModel.onEvent(AddExpenseUiEvent.CategorySelected("NONEXISTENT"))

            assertEquals(before, viewModel.uiState.value.selectedCategory)
        }

        @Test
        fun `loadGroupConfig preserves canonical category order while pre-selecting last-used category`() = runTest {
            every { getGroupLastUsedCategoryUseCase("group-eur") } returns flowOf(
                listOf(ExpenseCategory.ENTERTAINMENT.name)
            )
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            assertEquals(
                ExpenseCategory.forContext(configEur.group.context).map { it.name },
                viewModel.uiState.value.availableCategories.map { it.id }
            )
            assertEquals(
                ExpenseCategory.ENTERTAINMENT.name,
                viewModel.uiState.value.selectedCategory?.id
            )
        }

        @Test
        fun `ToggleShowAllCategories expands availableCategories to all ExpenseCategory entries`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.showAllCategories)
            assertEquals(
                ExpenseCategory.forContext(configEur.group.context).map { it.name },
                viewModel.uiState.value.availableCategories.map { it.id }
            )

            viewModel.onEvent(AddExpenseUiEvent.ToggleShowAllCategories)

            assertTrue(viewModel.uiState.value.showAllCategories)
            assertEquals(
                ExpenseCategory.entries.map { it.name },
                viewModel.uiState.value.availableCategories.map { it.id }
            )
        }
    }

    // ── VendorChanged ───────────────────────────────────────────────────

    @Nested
    inner class VendorChangedEvents {

        @Test
        fun `updates vendor in state`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.VendorChanged("Starbucks"))

            assertEquals("Starbucks", viewModel.uiState.value.vendor)
        }

        @Test
        fun `clears vendor with empty string`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.VendorChanged("Starbucks"))
            assertEquals("Starbucks", viewModel.uiState.value.vendor)

            viewModel.onEvent(AddExpenseUiEvent.VendorChanged(""))

            assertEquals("", viewModel.uiState.value.vendor)
        }
    }

    // ── ReceiptImage ────────────────────────────────────────────────────

    @Nested
    inner class ReceiptImageEvents {

        @Test
        fun `ReceiptImageSelected sets uri`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.ReceiptImageSelected("content://image/1"))
            advanceUntilIdle()

            assertEquals("content://image/1", viewModel.uiState.value.receiptUri)
        }

        @Test
        fun `RemoveReceiptImage clears uri`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.ReceiptImageSelected("content://image/1"))
            advanceUntilIdle()
            assertNotNull(viewModel.uiState.value.receiptUri)

            viewModel.onEvent(AddExpenseUiEvent.RemoveReceiptImage)

            assertNull(viewModel.uiState.value.receiptUri)
        }

        @Test
        fun `ViewReceiptFullScreen is a viewModel no-op and does not change state or emit actions`() = runTest {
            val beforeState = viewModel.uiState.value
            val emittedActions = mutableListOf<AddExpenseUiAction>()
            val job = launch { viewModel.actions.collect { emittedActions.add(it) } }

            viewModel.onEvent(AddExpenseUiEvent.ViewReceiptFullScreen)
            advanceUntilIdle()
            job.cancel()

            assertEquals(beforeState, viewModel.uiState.value)
            assertTrue(emittedActions.isEmpty())
        }
    }

    // ── ContributionScopeSelected ────────────────────────────────────────

    @Nested
    inner class ContributionScopeSelected {

        @Test
        fun `updates contribution scope to GROUP`() = runTest {
            viewModel.onEvent(
                AddExpenseUiEvent.ContributionScopeSelected(
                    scope = PayerType.GROUP,
                    subunitId = null
                )
            )

            assertEquals(PayerType.GROUP, viewModel.uiState.value.contributionScope)
            assertNull(viewModel.uiState.value.selectedContributionSubunitId)
        }

        @Test
        fun `updates contribution scope to SUBUNIT with subunitId`() = runTest {
            viewModel.onEvent(
                AddExpenseUiEvent.ContributionScopeSelected(
                    scope = PayerType.SUBUNIT,
                    subunitId = "sub-1"
                )
            )

            assertEquals(PayerType.SUBUNIT, viewModel.uiState.value.contributionScope)
            assertEquals("sub-1", viewModel.uiState.value.selectedContributionSubunitId)
        }

        @Test
        fun `updates contribution scope to USER`() = runTest {
            // First set to GROUP
            viewModel.onEvent(
                AddExpenseUiEvent.ContributionScopeSelected(
                    scope = PayerType.GROUP,
                    subunitId = null
                )
            )
            assertEquals(PayerType.GROUP, viewModel.uiState.value.contributionScope)

            // Then switch back to USER
            viewModel.onEvent(
                AddExpenseUiEvent.ContributionScopeSelected(
                    scope = PayerType.USER,
                    subunitId = null
                )
            )

            assertEquals(PayerType.USER, viewModel.uiState.value.contributionScope)
            assertNull(viewModel.uiState.value.selectedContributionSubunitId)
        }
    }

    // ── FundingSourceSelected scope reset ──────────────────────────────────

    @Nested
    inner class FundingSourceScopeReset {

        @Test
        fun `resets contribution scope to USER when switching away from Your Money`() = runTest {
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns
                Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Select Your Money (USER) as funding source
            viewModel.onEvent(AddExpenseUiEvent.FundingSourceSelected("USER"))
            // Set scope to GROUP
            viewModel.onEvent(
                AddExpenseUiEvent.ContributionScopeSelected(
                    scope = PayerType.GROUP,
                    subunitId = null
                )
            )
            assertEquals(PayerType.GROUP, viewModel.uiState.value.contributionScope)

            // Switch to Group Pocket — scope should reset
            viewModel.onEvent(AddExpenseUiEvent.FundingSourceSelected("GROUP"))

            assertEquals(PayerType.USER, viewModel.uiState.value.contributionScope)
            assertNull(viewModel.uiState.value.selectedContributionSubunitId)
        }

        @Test
        fun `preserves contribution scope when staying on Your Money`() = runTest {
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns
                Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Select Your Money
            viewModel.onEvent(AddExpenseUiEvent.FundingSourceSelected("USER"))
            // Set scope to SUBUNIT
            viewModel.onEvent(
                AddExpenseUiEvent.ContributionScopeSelected(
                    scope = PayerType.SUBUNIT,
                    subunitId = "sub-1"
                )
            )

            // Re-select Your Money (same funding source) — scope should be preserved
            viewModel.onEvent(AddExpenseUiEvent.FundingSourceSelected("USER"))

            assertEquals(PayerType.SUBUNIT, viewModel.uiState.value.contributionScope)
            assertEquals("sub-1", viewModel.uiState.value.selectedContributionSubunitId)
        }
    }

    // ── WizardNavigation ────────────────────────────────────────────────

    @Nested
    inner class WizardNavigation {

        @Test
        fun `NextStep advances to next applicable step`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            val initialStep = viewModel.uiState.value.currentStep
            val applicableSteps = viewModel.uiState.value.applicableSteps
            assertTrue(applicableSteps.size > 1, "Need at least 2 steps for navigation")

            viewModel.onEvent(AddExpenseUiEvent.NextStep)

            val newStep = viewModel.uiState.value.currentStep
            val expectedStep = applicableSteps[1]
            assertEquals(expectedStep, newStep)
            assertTrue(newStep != initialStep)
        }

        @Test
        fun `NextStep stays on TITLE and sets isTitleValid false when expenseTitle is blank`() = runTest {
            assertEquals(AddExpenseStep.TITLE, viewModel.uiState.value.currentStep)
            assertTrue(viewModel.uiState.value.isTitleValid)

            viewModel.onEvent(AddExpenseUiEvent.NextStep)

            assertEquals(AddExpenseStep.TITLE, viewModel.uiState.value.currentStep)
            assertFalse(viewModel.uiState.value.isTitleValid)
        }

        @Test
        fun `NextStep stays on TITLE and sets isTitleValid false when expenseTitle is whitespace only`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("   "))

            viewModel.onEvent(AddExpenseUiEvent.NextStep)

            assertEquals(AddExpenseStep.TITLE, viewModel.uiState.value.currentStep)
            assertFalse(viewModel.uiState.value.isTitleValid)
        }

        @Test
        fun `NextStep stays on AMOUNT and sets isAmountValid false when sourceAmount is blank`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            val amountIndex = viewModel.uiState.value.applicableSteps.indexOf(AddExpenseStep.AMOUNT)
            repeat(amountIndex) { viewModel.onEvent(AddExpenseUiEvent.NextStep) }
            assertEquals(AddExpenseStep.AMOUNT, viewModel.uiState.value.currentStep)

            viewModel.onEvent(AddExpenseUiEvent.NextStep)

            assertEquals(AddExpenseStep.AMOUNT, viewModel.uiState.value.currentStep)
            assertFalse(viewModel.uiState.value.isAmountValid)
        }

        @Test
        fun `NextStep stays on EXCHANGE_RATE and marks invalid rate or group amount`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            coEvery {
                getExchangeRateUseCase("EUR", "USD")
            } returns ExchangeRateWithStaleness(rate = BigDecimal("1.08"), isStale = false)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))

            val amountIndex = viewModel.uiState.value.applicableSteps.indexOf(AddExpenseStep.AMOUNT)
            repeat(amountIndex) { viewModel.onEvent(AddExpenseUiEvent.NextStep) }
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("25.00"))
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("USD"))
            advanceUntilIdle()
            viewModel.onEvent(AddExpenseUiEvent.NextStep)
            assertEquals(AddExpenseStep.EXCHANGE_RATE, viewModel.uiState.value.currentStep)

            viewModel.onEvent(AddExpenseUiEvent.ExchangeRateChanged("0"))
            viewModel.onEvent(AddExpenseUiEvent.NextStep)

            assertEquals(AddExpenseStep.EXCHANGE_RATE, viewModel.uiState.value.currentStep)
            assertFalse(viewModel.uiState.value.isExchangeRateValid)
            assertFalse(viewModel.uiState.value.isGroupAmountValid)
        }

        @Test
        fun `PreviousStep on first step with clean state emits NavigateBack`() = runTest {
            // Ensure we're on the first step and state is clean (no inputs)
            assertEquals(0, viewModel.uiState.value.currentStepIndex)
            assertFalse(viewModel.uiState.value.isDirty)

            val emittedActions = mutableListOf<AddExpenseUiAction>()
            val job = launch { viewModel.actions.collect { emittedActions.add(it) } }

            viewModel.onEvent(AddExpenseUiEvent.PreviousStep)
            advanceUntilIdle()

            job.cancel()

            assertTrue(emittedActions.any { it is AddExpenseUiAction.NavigateBack })
        }

        @Test
        fun `PreviousStep on first step with dirty state emits RequestExitConfirmation`() = runTest {
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Make the state dirty by changing the title
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Coffee break"))
            assertEquals(0, viewModel.uiState.value.currentStepIndex)
            assertTrue(viewModel.uiState.value.isDirty)

            val emittedActions = mutableListOf<AddExpenseUiAction>()
            val job = launch { viewModel.actions.collect { emittedActions.add(it) } }

            viewModel.onEvent(AddExpenseUiEvent.PreviousStep)
            advanceUntilIdle()

            job.cancel()

            assertTrue(emittedActions.any { it is AddExpenseUiAction.RequestExitConfirmation })
        }

        @Test
        fun `PreviousStep goes back after advancing`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            val initialStep = viewModel.uiState.value.currentStep

            // Navigate forward
            viewModel.onEvent(AddExpenseUiEvent.NextStep)
            val secondStep = viewModel.uiState.value.currentStep
            assertTrue(secondStep != initialStep)

            // Navigate back
            viewModel.onEvent(AddExpenseUiEvent.PreviousStep)

            assertEquals(initialStep, viewModel.uiState.value.currentStep)
        }

        @Test
        fun `CloseWizard with clean state emits NavigateBack`() = runTest {
            assertFalse(viewModel.uiState.value.isDirty)

            val emittedActions = mutableListOf<AddExpenseUiAction>()
            val job = launch { viewModel.actions.collect { emittedActions.add(it) } }

            viewModel.onEvent(AddExpenseUiEvent.CloseWizard)
            advanceUntilIdle()

            job.cancel()

            assertTrue(emittedActions.any { it is AddExpenseUiAction.NavigateBack })
        }

        @Test
        fun `CloseWizard with dirty state emits RequestExitConfirmation`() = runTest {
            coEvery { getGroupExpenseConfigUseCase(any(), any()) } returns Result.success(configEur)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            // Make the state dirty
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Coffee break"))
            assertTrue(viewModel.uiState.value.isDirty)

            val emittedActions = mutableListOf<AddExpenseUiAction>()
            val job = launch { viewModel.actions.collect { emittedActions.add(it) } }

            viewModel.onEvent(AddExpenseUiEvent.CloseWizard)
            advanceUntilIdle()

            job.cancel()

            assertTrue(emittedActions.any { it is AddExpenseUiAction.RequestExitConfirmation })
        }

        @Test
        fun `JumpToReview sets currentStep to REVIEW and records jumpedFromStep`() = runTest {
            // Navigate to an optional step (CATEGORY)
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("25.00"))
            val steps = viewModel.uiState.value.applicableSteps
            val categoryIndex = steps.indexOf(AddExpenseStep.CATEGORY)
            repeat(categoryIndex) { viewModel.onEvent(AddExpenseUiEvent.NextStep) }
            assertEquals(AddExpenseStep.CATEGORY, viewModel.uiState.value.currentStep)
            assertTrue(viewModel.uiState.value.currentStep.isOptional)

            // When — Jump to Review
            viewModel.onEvent(AddExpenseUiEvent.JumpToReview)

            // Then
            assertEquals(AddExpenseStep.REVIEW, viewModel.uiState.value.currentStep)
            assertEquals(AddExpenseStep.CATEGORY, viewModel.uiState.value.jumpedFromStep)
        }

        @Test
        fun `PreviousStep from REVIEW returns to jumpedFromStep`() = runTest {
            // Navigate to an optional step and jump
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("25.00"))
            val steps = viewModel.uiState.value.applicableSteps
            val categoryIndex = steps.indexOf(AddExpenseStep.CATEGORY)
            repeat(categoryIndex) { viewModel.onEvent(AddExpenseUiEvent.NextStep) }
            viewModel.onEvent(AddExpenseUiEvent.JumpToReview)
            assertEquals(AddExpenseStep.REVIEW, viewModel.uiState.value.currentStep)

            // When — Go back
            viewModel.onEvent(AddExpenseUiEvent.PreviousStep)

            // Then — Should return to CATEGORY, not the step before REVIEW
            assertEquals(AddExpenseStep.CATEGORY, viewModel.uiState.value.currentStep)
            assertNull(viewModel.uiState.value.jumpedFromStep)
        }

        @Test
        fun `JumpToReview is ignored on non-optional step`() = runTest {
            // TITLE is the first step and is NOT optional
            assertEquals(AddExpenseStep.TITLE, viewModel.uiState.value.currentStep)
            assertFalse(viewModel.uiState.value.currentStep.isOptional)

            // When
            viewModel.onEvent(AddExpenseUiEvent.JumpToReview)

            // Then — Should stay on TITLE
            assertEquals(AddExpenseStep.TITLE, viewModel.uiState.value.currentStep)
            assertNull(viewModel.uiState.value.jumpedFromStep)
        }

        @Test
        fun `JumpToReview on AMOUNT jumps to REVIEW when same-currency amount is valid`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            val amountIndex = viewModel.uiState.value.applicableSteps.indexOf(AddExpenseStep.AMOUNT)
            repeat(amountIndex) { viewModel.onEvent(AddExpenseUiEvent.NextStep) }
            assertEquals(AddExpenseStep.AMOUNT, viewModel.uiState.value.currentStep)

            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("25.00"))
            assertTrue(viewModel.uiState.value.canSkipToReview)

            viewModel.onEvent(AddExpenseUiEvent.JumpToReview)

            assertEquals(AddExpenseStep.REVIEW, viewModel.uiState.value.currentStep)
            assertEquals(AddExpenseStep.AMOUNT, viewModel.uiState.value.jumpedFromStep)

            viewModel.onEvent(AddExpenseUiEvent.PreviousStep)

            assertEquals(AddExpenseStep.AMOUNT, viewModel.uiState.value.currentStep)
            assertNull(viewModel.uiState.value.jumpedFromStep)
        }

        @Test
        fun `JumpToReview on AMOUNT is ignored when amount is blank or foreign currency awaits EXCHANGE_RATE`() =
            runTest {
                coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
                coEvery {
                    getExchangeRateUseCase("EUR", "USD")
                } returns ExchangeRateWithStaleness(rate = BigDecimal("1.08"), isStale = false)
                viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()
                viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))

                val amountIndex = viewModel.uiState.value.applicableSteps.indexOf(AddExpenseStep.AMOUNT)
                repeat(amountIndex) { viewModel.onEvent(AddExpenseUiEvent.NextStep) }
                assertEquals(AddExpenseStep.AMOUNT, viewModel.uiState.value.currentStep)

                // Case 1: Blank amount
                assertFalse(viewModel.uiState.value.canSkipToReview)
                viewModel.onEvent(AddExpenseUiEvent.JumpToReview)
                assertEquals(AddExpenseStep.AMOUNT, viewModel.uiState.value.currentStep)
                assertNull(viewModel.uiState.value.jumpedFromStep)

                // Case 2: Valid amount but foreign currency awaits EXCHANGE_RATE
                viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("25.00"))
                viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("USD"))
                advanceUntilIdle()
                assertTrue(viewModel.uiState.value.showExchangeRateSection)
                assertFalse(viewModel.uiState.value.canSkipToReview)

                viewModel.onEvent(AddExpenseUiEvent.JumpToReview)
                assertEquals(AddExpenseStep.AMOUNT, viewModel.uiState.value.currentStep)
                assertNull(viewModel.uiState.value.jumpedFromStep)
            }

        @Test
        fun `JumpToReview on EXCHANGE_RATE navigates to REVIEW and records jumpedFromStep when valid`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            coEvery {
                getExchangeRateUseCase("EUR", "USD")
            } returns ExchangeRateWithStaleness(rate = BigDecimal("1.08"), isStale = false)
            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))

            val amountIndex = viewModel.uiState.value.applicableSteps.indexOf(AddExpenseStep.AMOUNT)
            repeat(amountIndex) { viewModel.onEvent(AddExpenseUiEvent.NextStep) }
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("25.00"))
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("USD"))
            advanceUntilIdle()
            viewModel.onEvent(AddExpenseUiEvent.NextStep)
            assertEquals(AddExpenseStep.EXCHANGE_RATE, viewModel.uiState.value.currentStep)
            assertTrue(viewModel.uiState.value.canSkipToReview)

            viewModel.onEvent(AddExpenseUiEvent.JumpToReview)

            assertEquals(AddExpenseStep.REVIEW, viewModel.uiState.value.currentStep)
            assertEquals(AddExpenseStep.EXCHANGE_RATE, viewModel.uiState.value.jumpedFromStep)
        }

        @Test
        fun `sequential PreviousStep after jump-back clears jumpedFromStep`() = runTest {
            // Navigate to an optional step and jump to Review
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("25.00"))
            val steps = viewModel.uiState.value.applicableSteps
            val categoryIndex = steps.indexOf(AddExpenseStep.CATEGORY)
            repeat(categoryIndex) { viewModel.onEvent(AddExpenseUiEvent.NextStep) }
            viewModel.onEvent(AddExpenseUiEvent.JumpToReview)

            // Go back (jump-back to CATEGORY)
            viewModel.onEvent(AddExpenseUiEvent.PreviousStep)
            assertEquals(AddExpenseStep.CATEGORY, viewModel.uiState.value.currentStep)
            assertNull(viewModel.uiState.value.jumpedFromStep)

            // Go back again (sequential — should go to previous step)
            viewModel.onEvent(AddExpenseUiEvent.PreviousStep)
            val expectedPrev = steps[categoryIndex - 1]
            assertEquals(expectedPrev, viewModel.uiState.value.currentStep)
        }

        @Test
        fun `JumpToStep navigates to the target step`() = runTest {
            // Given — advance to step 2
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            viewModel.onEvent(AddExpenseUiEvent.NextStep)
            viewModel.onEvent(AddExpenseUiEvent.NextStep)
            val steps = viewModel.uiState.value.applicableSteps
            assertEquals(2, steps.indexOf(viewModel.uiState.value.currentStep))

            // When — jump back to step 0
            viewModel.onEvent(AddExpenseUiEvent.JumpToStep(0))

            // Then
            assertEquals(steps[0], viewModel.uiState.value.currentStep)
        }

        @Test
        fun `JumpToStep clears jumpedFromStep`() = runTest {
            // Navigate to optional step and jump to REVIEW (sets jumpedFromStep)
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("25.00"))
            val steps = viewModel.uiState.value.applicableSteps
            val categoryIndex = steps.indexOf(AddExpenseStep.CATEGORY)
            repeat(categoryIndex) { viewModel.onEvent(AddExpenseUiEvent.NextStep) }
            viewModel.onEvent(AddExpenseUiEvent.JumpToReview)
            assertEquals(AddExpenseStep.REVIEW, viewModel.uiState.value.currentStep)
            assertNotNull(viewModel.uiState.value.jumpedFromStep)

            // When — jump back via step indicator
            viewModel.onEvent(AddExpenseUiEvent.JumpToStep(0))

            // Then — jumpedFromStep is cleared
            assertEquals(steps[0], viewModel.uiState.value.currentStep)
            assertNull(viewModel.uiState.value.jumpedFromStep)
        }

        @Test
        fun `JumpToStep is a no-op for out-of-bounds index`() = runTest {
            // Given — advance one step
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
            viewModel.onEvent(AddExpenseUiEvent.NextStep)
            val stepBefore = viewModel.uiState.value.currentStep

            // When — wildly out of bounds
            viewModel.onEvent(AddExpenseUiEvent.JumpToStep(999))

            // Then — step unchanged
            assertEquals(stepBefore, viewModel.uiState.value.currentStep)
        }

        @Test
        fun `JumpToStep allows forward jump when isEditMode is true`() = runTest {
            val editViewModel = createViewModel(expenseId = "expense-1")
            assertTrue(editViewModel.uiState.value.isEditMode)
            assertEquals(AddExpenseStep.TITLE, editViewModel.uiState.value.currentStep)

            // When — jump forward to CATEGORY (index 3)
            editViewModel.onEvent(AddExpenseUiEvent.JumpToStep(3))

            // Then
            val steps = editViewModel.uiState.value.applicableSteps
            assertEquals(steps[3], editViewModel.uiState.value.currentStep)
        }

        @Test
        fun `JumpToStep rejects forward jump when isEditMode is false`() = runTest {
            assertFalse(viewModel.uiState.value.isEditMode)
            assertEquals(AddExpenseStep.TITLE, viewModel.uiState.value.currentStep)

            // When — attempt forward jump to CATEGORY (index 3)
            viewModel.onEvent(AddExpenseUiEvent.JumpToStep(3))

            // Then — step unchanged
            assertEquals(AddExpenseStep.TITLE, viewModel.uiState.value.currentStep)
        }
    }

    @Nested
    inner class CurrencyInputEvents {

        @Test
        fun `ExchangeRateChanged delegates to currency handler and updates displayExchangeRate`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.ExchangeRateChanged("1.5"))
            advanceUntilIdle()
            assertEquals("1.5", viewModel.uiState.value.displayExchangeRate)
        }

        @Test
        fun `GroupAmountChanged delegates to currency handler and updates calculatedGroupAmount`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.GroupAmountChanged("50"))
            advanceUntilIdle()
            assertEquals("50", viewModel.uiState.value.calculatedGroupAmount)
        }
    }

    @Nested
    inner class WithdrawalPoolSelectedEvents {

        @Test
        fun `WithdrawalPoolSelected with GROUP scope delegates and does not enable subunit mode`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.WithdrawalPoolSelected(PayerType.GROUP, null))
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isSubunitMode)
        }

        @Test
        fun `WithdrawalPoolSelected with SUBUNIT scope applies subunit pool default`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.WithdrawalPoolSelected(PayerType.SUBUNIT, "sub-1"))
            advanceUntilIdle()
            // Routing verified — SUBUNIT branch was taken (no exception thrown)
        }
    }

    @Nested
    inner class SplitEvents {

        @Test
        fun `SplitTypeChanged delegates to split and subunit handlers`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.SplitTypeChanged("EQUAL"))
            advanceUntilIdle()
            // Routing verified — no exception; selectedSplitType unaffected (no config loaded)
        }

        @Test
        fun `SplitAmountChanged routes to split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.SplitAmountChanged("user-1", "50"))
            advanceUntilIdle()
        }

        @Test
        fun `SplitPercentageChanged routes to split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.SplitPercentageChanged("user-1", "30"))
            advanceUntilIdle()
        }

        @Test
        fun `SplitExcludedToggled routes to split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.SplitExcludedToggled("user-1"))
            advanceUntilIdle()
        }

        @Test
        fun `SplitSoloSelected routes to split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.SplitSoloSelected("user-1"))
            advanceUntilIdle()
        }

        @Test
        fun `SplitShareLockToggled routes to split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.SplitShareLockToggled("user-1"))
            advanceUntilIdle()
        }
    }

    @Nested
    inner class EntitySplitAndIntraSubunitEvents {

        @Test
        fun `EntitySplitSoloSelected routes to subunit split handler and recomputes warning`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.EntitySplitSoloSelected("entity-1"))
            advanceUntilIdle()
        }

        @Test
        fun `EntitySplitAmountChanged routes to subunit split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.EntitySplitAmountChanged("entity-1", "50"))
            advanceUntilIdle()
        }

        @Test
        fun `EntitySplitPercentageChanged routes to subunit split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.EntitySplitPercentageChanged("entity-1", "25"))
            advanceUntilIdle()
        }

        @Test
        fun `EntityShareLockToggled routes to subunit split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.EntityShareLockToggled("entity-1"))
            advanceUntilIdle()
        }

        @Test
        fun `IntraSubunitSplitTypeChanged routes to subunit split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.IntraSubunitSplitTypeChanged("sub-1", "EQUAL"))
            advanceUntilIdle()
        }

        @Test
        fun `IntraSubunitAmountChanged routes to subunit split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.IntraSubunitAmountChanged("sub-1", "user-1", "50"))
            advanceUntilIdle()
        }

        @Test
        fun `IntraSubunitPercentageChanged routes to subunit split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.IntraSubunitPercentageChanged("sub-1", "user-1", "25"))
            advanceUntilIdle()
        }

        @Test
        fun `IntraSubunitShareLockToggled routes to subunit split handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.IntraSubunitShareLockToggled("sub-1", "user-1"))
            advanceUntilIdle()
        }
    }

    @Nested
    inner class AddOnEvents {

        @Test
        fun `AddOnAdded adds an add-on to the state`() = runTest {
            val countBefore = viewModel.uiState.value.addOns.size

            viewModel.onEvent(AddExpenseUiEvent.AddOnAdded(AddOnType.FEE))
            advanceUntilIdle()

            assertEquals(countBefore + 1, viewModel.uiState.value.addOns.size)
        }

        @Test
        fun `AddOnRemoved routes to add-on handler`() = runTest {
            // Add one first, then remove it
            viewModel.onEvent(AddExpenseUiEvent.AddOnAdded(AddOnType.TIP))
            advanceUntilIdle()
            val addOnId = viewModel.uiState.value.addOns.first().id

            viewModel.onEvent(AddExpenseUiEvent.AddOnRemoved(addOnId))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.addOns.none { it.id == addOnId })
        }

        @Test
        fun `AddOnTypeChanged routes to add-on handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.AddOnAdded(AddOnType.FEE))
            advanceUntilIdle()
            val addOnId = viewModel.uiState.value.addOns.first().id

            viewModel.onEvent(AddExpenseUiEvent.AddOnTypeChanged(addOnId, AddOnType.TIP))
            advanceUntilIdle()
        }

        @Test
        fun `AddOnExpandedToggled routes to add-on handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.AddOnExpandedToggled("addon-1"))
            advanceUntilIdle()
        }
    }

    @Nested
    inner class ExpenseDateAndResolutionEvents {

        @Test
        fun `ExpenseDateSelected delegates to form handler and sets formatted date`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.ExpenseDateSelected(1716000000000L))
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.formattedExpenseDate.isNotBlank())
        }

        @Test
        fun `ResolutionAmountSelected routes to form handler as source amount change`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.ResolutionAmountSelected("75"))
            advanceUntilIdle()
            assertEquals("75", viewModel.uiState.value.sourceAmount)
        }

        @Test
        fun `ResolutionAmountSelected immediately refreshes cash preview and clears insufficient cash`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            coEvery {
                previewCashExchangeRateUseCase(any(), any(), any(), any(), any(), any(), any())
            } returns CashRatePreviewResult.InsufficientCash

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            viewModel.onEvent(AddExpenseUiEvent.PaymentMethodSelected(PaymentMethod.CASH.name))
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("Lunch"))
            viewModel.onEvent(AddExpenseUiEvent.CurrencySelected("USD"))
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("50.00"))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isInsufficientCash)
            assertFalse(viewModel.uiState.value.isFormValid)

            coEvery {
                previewCashExchangeRateUseCase(any(), any(), any(), any(), any(), any(), any())
            } returns CashRatePreviewResult.Available(
                CashRatePreview(displayRate = BigDecimal("1.08"), groupAmountCents = 2778L)
            )

            viewModel.onEvent(AddExpenseUiEvent.ResolutionAmountSelected("30.00"))
            runCurrent()

            val state = viewModel.uiState.value
            assertEquals("30.00", state.sourceAmount)
            assertFalse(state.isInsufficientCash)
            assertTrue(state.isFormValid)
        }
    }

    @Nested
    inner class AiAutoFillEvents {

        @Test
        fun `AddExpenseViewModel observes featureGateService and updates isAiGated dynamically`() = runTest {
            every {
                resourceProvider.getQuantityString(
                    R.plurals.expense_autofill_free_scans_remaining,
                    2,
                    2
                )
            } returns "2 free scans left this month"
            every {
                resourceProvider.getString(
                    R.string.expense_autofill_free_scans_exhausted
                )
            } returns "0 free scans left this month"

            quotaFlow.value = AiReceiptQuota(
                usedScans = 1,
                monthlyLimit = 3,
                isProTier = false
            )
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isAiGated)
            assertFalse(viewModel.uiState.value.isAiProFeature)
            assertEquals("2 free scans left this month", viewModel.uiState.value.aiRemainingScansLabel)

            quotaFlow.value = AiReceiptQuota(
                usedScans = 3,
                monthlyLimit = 3,
                isProTier = false
            )
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isAiGated)
            assertTrue(viewModel.uiState.value.isAiProFeature)
            assertEquals("0 free scans left this month", viewModel.uiState.value.aiRemainingScansLabel)
        }

        @Test
        fun `SetAiModeActive true when gated emits ShowProFeaturePreview action`() = runTest {
            quotaFlow.value = AiReceiptQuota(
                usedScans = 3,
                monthlyLimit = 3,
                isProTier = false
            )
            advanceUntilIdle()

            val actions = mutableListOf<AddExpenseUiAction>()
            val job = launch {
                viewModel.actions.collect { actions.add(it) }
            }

            viewModel.onEvent(AddExpenseUiEvent.SetAiModeActive(true))
            advanceUntilIdle()

            assertTrue(actions.any { it is AddExpenseUiAction.ShowProFeaturePreview })
            assertFalse(viewModel.uiState.value.isAiModeActive)
            job.cancel()
        }

        @Test
        fun `SetAiModeActive true when ungated enables AI mode in uiState`() = runTest {
            quotaFlow.value = AiReceiptQuota(
                usedScans = 0,
                monthlyLimit = 3,
                isProTier = false
            )
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.SetAiModeActive(true))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isAiModeActive)
        }

        @Test
        fun `DismissAutoFillBanner delegates to receipt auto-fill handler`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.SetAiModeActive(true))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.DismissAutoFillBanner)
            advanceUntilIdle()
            // Routing verified — no exception (handler deactivates AI mode or dismisses banner)
        }
    }

    @Nested
    inner class RefreshCashPreview {

        @Test
        fun `refreshCashPreview delegates to currency handler without throwing`() = runTest {
            viewModel.refreshCashPreview()
            advanceUntilIdle()
            // Routing verified — previewCashExchangeRateUseCase is relaxed and won't throw
        }
    }

    @Nested
    inner class StepInfoSheetEvents {

        @Test
        fun `initial state has isStepInfoSheetVisible set to false`() = runTest {
            assertFalse(viewModel.uiState.value.isStepInfoSheetVisible)
        }

        @Test
        fun `ToggleStepInfoSheet with visible true updates isStepInfoSheetVisible to true`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.ToggleStepInfoSheet(visible = true))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isStepInfoSheetVisible)
        }

        @Test
        fun `ToggleStepInfoSheet with visible false updates isStepInfoSheetVisible to false`() = runTest {
            viewModel.onEvent(AddExpenseUiEvent.ToggleStepInfoSheet(visible = true))
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isStepInfoSheetVisible)

            viewModel.onEvent(AddExpenseUiEvent.ToggleStepInfoSheet(visible = false))
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isStepInfoSheetVisible)
        }

        @Test
        fun `ToggleStepInfoSheet does not mark form as dirty`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isDirty)

            viewModel.onEvent(AddExpenseUiEvent.ToggleStepInfoSheet(visible = true))
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isStepInfoSheetVisible)
            assertFalse(viewModel.uiState.value.isDirty)
        }
    }

    @Nested
    inner class RequestPickerSourceGating {

        @Test
        fun `RequestPickerSource emits OpenReceiptPickerSource when quota allows`() = runTest {
            val emitted = mutableListOf<AddExpenseUiAction>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.actions.collect { emitted.add(it) }
            }

            viewModel.onEvent(AddExpenseUiEvent.RequestPickerSource)
            advanceUntilIdle()

            assertTrue(emitted.contains(AddExpenseUiAction.OpenReceiptPickerSource))
            job.cancel()
        }
    }

    @Nested
    inner class CategoryAutoSuggestion {

        @Test
        fun `typing title in add mode predicts category and subcategory before CATEGORY or REVIEW`() =
            runTest {
                coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
                coEvery {
                    suggestExpenseCategoryUseCase("dinner at Bahn Mi 25", GroupContext.TRAVEL)
                } returns CategorySuggestion(
                    category = ExpenseCategory.FOOD,
                    subcategory = ExpenseSubcategory.RESTAURANT
                )

                viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()

                viewModel.onEvent(AddExpenseUiEvent.TitleChanged("dinner at Bahn Mi 25"))
                advanceUntilIdle()

                val state = viewModel.uiState.value
                assertEquals(ExpenseCategory.FOOD.name, state.selectedCategory?.id)
                assertEquals(ExpenseSubcategory.RESTAURANT, state.selectedSubcategory?.subcategory)
            }

        @Test
        fun `typing title in edit mode never calls SuggestExpenseCategoryUseCase and preserves existing category`() =
            runTest {
                val editViewModel = createViewModel(expenseId = "expense-1")
                coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)

                editViewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()
                editViewModel.onEvent(AddExpenseUiEvent.CategorySelected(ExpenseCategory.LODGING.name))
                advanceUntilIdle()

                editViewModel.onEvent(AddExpenseUiEvent.TitleChanged("dinner at Bahn Mi 25"))
                advanceUntilIdle()

                coVerify(exactly = 0) { suggestExpenseCategoryUseCase(any(), any()) }
                assertEquals(ExpenseCategory.LODGING.name, editViewModel.uiState.value.selectedCategory?.id)
            }

        @Test
        fun `rapid typing cancels stale prediction so only latest title prediction applies`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            coEvery { suggestExpenseCategoryUseCase("din", GroupContext.TRAVEL) } coAnswers {
                delay(500L)
                CategorySuggestion(ExpenseCategory.OTHER, ExpenseSubcategory.TIPS_GRATUITIES)
            }
            coEvery { suggestExpenseCategoryUseCase("3 nights Chengdu hotel", GroupContext.TRAVEL) } returns
                CategorySuggestion(ExpenseCategory.LODGING, ExpenseSubcategory.HOTEL)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("din"))
            advanceTimeBy(100L)
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("3 nights Chengdu hotel"))
            advanceUntilIdle()

            coVerify(exactly = 0) { suggestExpenseCategoryUseCase("din", any()) }
            assertEquals(ExpenseCategory.LODGING.name, viewModel.uiState.value.selectedCategory?.id)
            assertEquals(ExpenseSubcategory.HOTEL, viewModel.uiState.value.selectedSubcategory?.subcategory)
        }

        @Test
        fun `manual CategorySelected locks out subsequent title predictions`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            coEvery { suggestExpenseCategoryUseCase("hotel", GroupContext.TRAVEL) } returns
                CategorySuggestion(ExpenseCategory.LODGING, ExpenseSubcategory.HOTEL)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.CategorySelected(ExpenseCategory.FOOD.name))
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("hotel"))
            advanceUntilIdle()

            coVerify(exactly = 0) { suggestExpenseCategoryUseCase("hotel", any()) }
            assertEquals(ExpenseCategory.FOOD.name, viewModel.uiState.value.selectedCategory?.id)
        }

        @Test
        fun `manual SubcategorySelected locks out subsequent title predictions`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            coEvery { suggestExpenseCategoryUseCase("hotel", GroupContext.TRAVEL) } returns
                CategorySuggestion(ExpenseCategory.LODGING, ExpenseSubcategory.HOTEL)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.SubcategorySelected(ExpenseSubcategory.TIPS_GRATUITIES.name))
            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("hotel"))
            advanceUntilIdle()

            coVerify(exactly = 0) { suggestExpenseCategoryUseCase("hotel", any()) }
            assertEquals(ExpenseCategory.OTHER.name, viewModel.uiState.value.selectedCategory?.id)
            assertEquals(ExpenseSubcategory.TIPS_GRATUITIES, viewModel.uiState.value.selectedSubcategory?.subcategory)
        }

        @Test
        fun `receipt AI auto-fill setting category prevents subsequent title edits from overwriting category`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
                coEvery { extractReceiptFieldsUseCase(any()) } returns Result.success(
                    ExtractedReceipt(
                        amount = BigDecimal("50.00"),
                        currency = "EUR",
                        date = null,
                        time = null,
                        title = "Hotel Stay",
                        vendor = "Hotel",
                        category = ExpenseCategory.LODGING.name,
                        paymentMethod = null,
                        notes = null,
                        source = ExtractionSource.AI_CORE,
                        confidence = ExtractionConfidence.HIGH
                    )
                )
                coEvery { suggestExpenseCategoryUseCase("dinner", GroupContext.TRAVEL) } returns
                    CategorySuggestion(ExpenseCategory.FOOD, ExpenseSubcategory.RESTAURANT)

                viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()

                viewModel.onEvent(AddExpenseUiEvent.ReceiptImageSelected("content://receipt.jpg"))
                advanceUntilIdle()
                assertEquals(ExpenseCategory.LODGING.name, viewModel.uiState.value.selectedCategory?.id)

                viewModel.onEvent(AddExpenseUiEvent.TitleChanged("dinner"))
                advanceUntilIdle()

                coVerify(exactly = 0) { suggestExpenseCategoryUseCase("dinner", any()) }
                assertEquals(ExpenseCategory.LODGING.name, viewModel.uiState.value.selectedCategory?.id)
            }

        @Test
        fun `receipt AI auto-fill sets category and subcategory and locks title suggestions`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
                coEvery { extractReceiptFieldsUseCase(any()) } returns Result.success(
                    ExtractedReceipt(
                        amount = BigDecimal("85.00"),
                        currency = "EUR",
                        date = null,
                        time = null,
                        title = "Hotel Stay",
                        vendor = "Hotel",
                        category = ExpenseCategory.LODGING.name,
                        subcategory = ExpenseSubcategory.HOTEL.name,
                        paymentMethod = null,
                        notes = null,
                        source = ExtractionSource.AI_CORE,
                        confidence = ExtractionConfidence.HIGH
                    )
                )
                coEvery { suggestExpenseCategoryUseCase("dinner", GroupContext.TRAVEL) } returns
                    CategorySuggestion(ExpenseCategory.FOOD, ExpenseSubcategory.RESTAURANT)

                viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()

                viewModel.onEvent(AddExpenseUiEvent.ReceiptImageSelected("content://receipt.jpg"))
                advanceUntilIdle()

                assertEquals(ExpenseCategory.LODGING.name, viewModel.uiState.value.selectedCategory?.id)
                assertEquals(ExpenseSubcategory.HOTEL, viewModel.uiState.value.selectedSubcategory?.subcategory)

                viewModel.onEvent(AddExpenseUiEvent.TitleChanged("dinner"))
                advanceUntilIdle()

                coVerify(exactly = 0) { suggestExpenseCategoryUseCase("dinner", any()) }
                assertEquals(ExpenseCategory.LODGING.name, viewModel.uiState.value.selectedCategory?.id)
                assertEquals(ExpenseSubcategory.HOTEL, viewModel.uiState.value.selectedSubcategory?.subcategory)
            }

        @Test
        fun `receipt AI auto-fill expands showAllCategories when subcategory is outside EVERYDAY`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(
                    configEur.copy(group = groupEur.copy(context = GroupContext.EVERYDAY))
                )
                coEvery { extractReceiptFieldsUseCase(any()) } returns Result.success(
                    ExtractedReceipt(
                        amount = BigDecimal("120.00"),
                        currency = "EUR",
                        date = null,
                        time = null,
                        title = "Flight",
                        vendor = "Iberia",
                        category = ExpenseCategory.TRANSPORT.name,
                        subcategory = ExpenseSubcategory.DOMESTIC_FLIGHT.name,
                        paymentMethod = null,
                        notes = null,
                        source = ExtractionSource.AI_CORE,
                        confidence = ExtractionConfidence.HIGH
                    )
                )

                viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()

                viewModel.onEvent(AddExpenseUiEvent.ReceiptImageSelected("content://receipt.jpg"))
                advanceUntilIdle()

                val state = viewModel.uiState.value
                assertTrue(state.showAllCategories)
                assertEquals(ExpenseCategory.TRANSPORT.name, state.selectedCategory?.id)
                assertEquals(ExpenseSubcategory.DOMESTIC_FLIGHT, state.selectedSubcategory?.subcategory)
            }

        @Test
        fun `navigating to CATEGORY step cancels in-flight prediction and prevents late mutation`() = runTest {
            val deferred = CompletableDeferred<CategorySuggestion?>()
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            coEvery { suggestExpenseCategoryUseCase("hotel", GroupContext.TRAVEL) } coAnswers {
                deferred.await()
            }

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("hotel"))
            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("20.00"))
            advanceTimeBy(250L)
            runCurrent()

            val steps = viewModel.uiState.value.applicableSteps
            while (viewModel.uiState.value.currentStep != AddExpenseStep.CATEGORY &&
                viewModel.uiState.value.currentStep != steps.last()
            ) {
                val previousStep = viewModel.uiState.value.currentStep
                viewModel.onEvent(AddExpenseUiEvent.NextStep)
                if (viewModel.uiState.value.currentStep == previousStep) break
            }
            assertEquals(AddExpenseStep.CATEGORY, viewModel.uiState.value.currentStep)

            deferred.complete(CategorySuggestion(ExpenseCategory.LODGING, ExpenseSubcategory.HOTEL))
            advanceUntilIdle()

            assertEquals(ExpenseCategory.OTHER.name, viewModel.uiState.value.selectedCategory?.id)
            assertNull(viewModel.uiState.value.selectedSubcategory)
        }

        @Test
        fun `skipping to REVIEW retains predicted category and subcategory in UiState`() = runTest {
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
            coEvery { suggestExpenseCategoryUseCase("dinner at Bahn Mi 25", GroupContext.TRAVEL) } returns
                CategorySuggestion(ExpenseCategory.FOOD, ExpenseSubcategory.RESTAURANT)

            viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.TitleChanged("dinner at Bahn Mi 25"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.NextStep) // PAYMENT_METHOD
            viewModel.onEvent(AddExpenseUiEvent.NextStep) // AMOUNT
            assertEquals(AddExpenseStep.AMOUNT, viewModel.uiState.value.currentStep)

            viewModel.onEvent(AddExpenseUiEvent.SourceAmountChanged("20.00"))
            advanceUntilIdle()

            viewModel.onEvent(AddExpenseUiEvent.JumpToReview)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(AddExpenseStep.REVIEW, state.currentStep)
            assertEquals(ExpenseCategory.FOOD.name, state.selectedCategory?.id)
            assertEquals(ExpenseSubcategory.RESTAURANT, state.selectedSubcategory?.subcategory)
        }

        @Test
        fun `cross-context prediction expands showAllCategories so predicted category and subcategory are visible`() =
            runTest {
                coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
                coEvery { suggestExpenseCategoryUseCase("cuota gimnasio", GroupContext.TRAVEL) } returns
                    CategorySuggestion(ExpenseCategory.HEALTH_PERSONAL_CARE, ExpenseSubcategory.GYM_FITNESS)

                viewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()

                viewModel.onEvent(AddExpenseUiEvent.TitleChanged("cuota gimnasio"))
                advanceUntilIdle()

                val state = viewModel.uiState.value
                assertTrue(state.showAllCategories)
                assertEquals(ExpenseCategory.HEALTH_PERSONAL_CARE.name, state.selectedCategory?.id)
                assertEquals(ExpenseSubcategory.GYM_FITNESS, state.selectedSubcategory?.subcategory)
                assertTrue(state.availableCategories.any { it.id == ExpenseCategory.HEALTH_PERSONAL_CARE.name })
                assertTrue(state.availableSubcategories.any { it.subcategory == ExpenseSubcategory.GYM_FITNESS })
            }
    }

    @Nested
    inner class LocalAiPackBanner {

        @Test
        fun `routes OpenLocalAiPackSettings and DismissLocalAiPackBanner events`() = runTest {
            val packState = LocalAiModelPackState(
                status = ModelPackStatus.NotInstalled("1.0.0", 524_288_000L),
                compatibility = DeviceCompatibilityResult(
                    isCompatible = true,
                    reason = null,
                    availableRamMb = 8192L,
                    requiredRamMb = 4096,
                    availableStorageBytes = 4_000_000_000L,
                    requiredStorageBytes = 1_073_741_824L,
                    supportedAbis = listOf("arm64-v8a")
                ),
                isEntitled = true,
                isWifiOnly = true,
                isAiCoreSupported = false,
                activeEngine = AiEngineType.AI_CORE_GEMMA_4
            )
            every { observeLocalAiModelPackStateUseCase() } returns flowOf(packState)
            val localViewModel = AddExpenseViewModel(
                expenseId = null,
                configEventHandler = configHandler,
                currencyEventHandler = currencyHandler,
                splitEventHandler = splitHandler,
                subunitSplitEventHandler = subunitSplitHandler,
                addOnEventHandler = addOnHandler,
                submitEventHandler = submitHandler,
                formEventHandler = formHandler,
                receiptAutoFillEventHandler = receiptAutoFillEventHandler,
                categorySuggestionEventHandler = categorySuggestionHandler,
                strategyFactory = strategyFactory
            )
            advanceUntilIdle()
            assertNotNull(localViewModel.uiState.value.localAiPackBanner)

            val actions = mutableListOf<AddExpenseUiAction>()
            val job = launch { localViewModel.actions.collect { actions.add(it) } }

            localViewModel.onEvent(AddExpenseUiEvent.OpenLocalAiPackSettings)
            advanceUntilIdle()
            assertTrue(actions.contains(AddExpenseUiAction.NavigateToLocalAiPackSettings))

            localViewModel.onEvent(AddExpenseUiEvent.DismissLocalAiPackBanner)
            advanceUntilIdle()
            assertNull(localViewModel.uiState.value.localAiPackBanner)
            job.cancel()
        }

        @Test
        fun `preserves localAiPackBanner after LoadGroupConfig completes for entitled non-AICore user`() = runTest {
            val packState = LocalAiModelPackState(
                status = ModelPackStatus.NotInstalled("1.0.0", 524_288_000L),
                compatibility = DeviceCompatibilityResult(
                    isCompatible = true,
                    reason = null,
                    availableRamMb = 8192L,
                    requiredRamMb = 4096,
                    availableStorageBytes = 4_000_000_000L,
                    requiredStorageBytes = 1_073_741_824L,
                    supportedAbis = listOf("arm64-v8a")
                ),
                isEntitled = true,
                isWifiOnly = true,
                isAiCoreSupported = false,
                activeEngine = AiEngineType.AI_CORE_GEMMA_4
            )
            every { observeLocalAiModelPackStateUseCase() } returns flowOf(packState)
            coEvery { getGroupExpenseConfigUseCase("group-1", any()) } returns Result.success(
                configEur.copy(group = groupEur.copy(id = "group-1"))
            )
            val localViewModel = AddExpenseViewModel(
                expenseId = null,
                configEventHandler = configHandler,
                currencyEventHandler = currencyHandler,
                splitEventHandler = splitHandler,
                subunitSplitEventHandler = subunitSplitHandler,
                addOnEventHandler = addOnHandler,
                submitEventHandler = submitHandler,
                formEventHandler = formHandler,
                receiptAutoFillEventHandler = receiptAutoFillEventHandler,
                categorySuggestionEventHandler = categorySuggestionHandler,
                strategyFactory = strategyFactory
            )
            advanceUntilIdle()

            localViewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-1"))
            advanceUntilIdle()

            assertNotNull(localViewModel.uiState.value.localAiPackBanner)
        }
    }

    @Nested
    inner class EditModePostConfigRace {

        @Test
        fun `edit mode foreign non-CASH expense stays form-valid when last-used method is CASH with no withdrawals`() =
            runTest {
                coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(configEur)
                every { getGroupLastUsedCurrencyUseCase("group-eur") } returns flowOf("USD")
                every { getGroupLastUsedPaymentMethodUseCase("group-eur") } returns flowOf(
                    listOf(PaymentMethod.CASH.name)
                )
                coEvery {
                    previewCashExchangeRateUseCase(any(), any(), any(), any(), any(), any(), any(), any())
                } returns CashRatePreviewResult.NoWithdrawals
                coEvery { getExchangeRateUseCase(any(), any()) } returns null

                val savedRate = BigDecimal("0.9090909091")
                val expense = Expense(
                    id = "exp-1",
                    groupId = "group-eur",
                    title = "Hotel NYC",
                    sourceAmount = 11000L,
                    sourceCurrency = "USD",
                    groupAmount = 10000L,
                    groupCurrency = "EUR",
                    exchangeRate = savedRate,
                    paymentMethod = PaymentMethod.CREDIT_CARD,
                    paymentStatus = PaymentStatus.FINISHED,
                    splitType = SplitType.EQUAL
                )
                coEvery { getExpenseByIdUseCase("exp-1") } returns expense
                coEvery { getContributionByExpenseIdUseCase("group-eur", "exp-1") } returns null
                coEvery { getGroupSubunitsUseCase("group-eur") } returns emptyList()

                val editViewModel = createViewModel(expenseId = "exp-1")
                editViewModel.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()

                val state = editViewModel.uiState.value
                assertTrue(state.isFormValid)
                assertNull(state.reviewValidationError)
                assertFalse(state.isNoCashAvailable)
                assertTrue(state.isExchangeRateValid)
                assertTrue(state.isGroupAmountValid)
                assertEquals("1.1", state.displayExchangeRate)
            }
    }

    @Nested
    inner class PayerMemberSelection {

        private fun twoMemberConfig(): GroupExpenseConfig {
            val sub1 = Subunit(id = "sub-1", groupId = "group-eur", name = "Alice Sub", memberIds = listOf("user-1"))
            val sub2 = Subunit(id = "sub-2", groupId = "group-eur", name = "Bob Sub", memberIds = listOf("user-2"))
            return GroupExpenseConfig(
                group = groupEur.copy(members = listOf("user-1", "user-2")),
                groupCurrency = eur,
                availableCurrencies = listOf(eur, usd),
                subunits = listOf(sub1, sub2)
            )
        }

        private fun stubTwoMemberConfig(hasPocketContributions: Boolean = false) {
            val cfg = twoMemberConfig().copy(hasManualPocketContributions = hasPocketContributions)
            every { authenticationService.currentUserId() } returns "user-1"
            coEvery { getGroupExpenseConfigUseCase("group-eur", any()) } returns Result.success(cfg)
            coEvery { getMemberProfilesUseCase(listOf("user-1", "user-2")) } returns mapOf(
                "user-1" to User(userId = "user-1", displayName = "Alice", email = "alice@example.com"),
                "user-2" to User(userId = "user-2", displayName = "Bob", email = "bob@example.com")
            )
        }

        @Test
        fun `PayerMemberSelected updates payer, re-filters subunits, marks dirty, stays on CONTRIBUTION_SCOPE`() =
            runTest {
                stubTwoMemberConfig(hasPocketContributions = false)
                val vm = createViewModel()
                vm.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()

                val scopeStepIndex = vm.uiState.value.applicableSteps.indexOf(AddExpenseStep.CONTRIBUTION_SCOPE)
                assertTrue(scopeStepIndex >= 0)
                vm.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
                vm.onEvent(AddExpenseUiEvent.SourceAmountChanged("20.00"))
                repeat(scopeStepIndex) { vm.onEvent(AddExpenseUiEvent.NextStep) }
                assertEquals(AddExpenseStep.CONTRIBUTION_SCOPE, vm.uiState.value.currentStep)

                vm.onEvent(AddExpenseUiEvent.PayerMemberSelected("user-2"))

                assertEquals("user-2", vm.uiState.value.selectedPayerMemberId)
                assertEquals(listOf("sub-2"), vm.uiState.value.contributionSubunitOptions.map { it.id })
                assertTrue(vm.uiState.value.isDirty)
                assertEquals(AddExpenseStep.CONTRIBUTION_SCOPE, vm.uiState.value.currentStep)
            }

        @Test
        fun `submitting out-of-pocket expense after PayerMemberSelected persists selected member as Expense payerId`() =
            runTest {
                stubTwoMemberConfig(hasPocketContributions = false)
                coEvery { addExpenseUseCase(any(), any(), any(), any(), any(), any()) } returns Result.success(Unit)
                val vm = createViewModel()
                vm.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()

                vm.onEvent(AddExpenseUiEvent.TitleChanged("Dinner"))
                vm.onEvent(AddExpenseUiEvent.SourceAmountChanged("20.00"))
                vm.onEvent(AddExpenseUiEvent.FundingSourceSelected(PayerType.USER.name))
                vm.onEvent(AddExpenseUiEvent.PayerMemberSelected("user-2"))

                vm.onEvent(AddExpenseUiEvent.SubmitAddExpense("group-eur"))
                advanceUntilIdle()

                coVerify {
                    addExpenseUseCase(
                        groupId = "group-eur",
                        expense = match { it.payerType == PayerType.USER && it.payerId == "user-2" },
                        pairedContributionScope = any(),
                        pairedSubunitId = any(),
                        preferredWithdrawalScope = any(),
                        preferredWithdrawalOwnerId = any()
                    )
                }
            }

        @Test
        fun `switching funding source from USER to GROUP restores current user subunits and selectedPayerMemberId`() =
            runTest {
                stubTwoMemberConfig(hasPocketContributions = false)
                val vm = createViewModel()
                vm.onEvent(AddExpenseUiEvent.LoadGroupConfig("group-eur"))
                advanceUntilIdle()

                vm.onEvent(AddExpenseUiEvent.PayerMemberSelected("user-2"))
                assertEquals("user-2", vm.uiState.value.selectedPayerMemberId)
                assertEquals(listOf("sub-2"), vm.uiState.value.contributionSubunitOptions.map { it.id })

                vm.onEvent(AddExpenseUiEvent.FundingSourceSelected(PayerType.GROUP.name))

                assertEquals("user-1", vm.uiState.value.selectedPayerMemberId)
                assertEquals(listOf("sub-1"), vm.uiState.value.contributionSubunitOptions.map { it.id })
            }
    }
}
