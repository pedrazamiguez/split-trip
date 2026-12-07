package es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.ChefHat
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewPrompt
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.ProFeaturePreviewType
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.core.logging.MonetizationTelemetry
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.enums.AiEngineType
import es.pedrazamiguez.splittrip.domain.enums.ExpenseSubcategory
import es.pedrazamiguez.splittrip.domain.exception.AiCoreBusyException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreInsufficientStorageException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreModelUnavailableException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreServiceDisconnectedException
import es.pedrazamiguez.splittrip.domain.exception.AiCoreUpdateRequiredException
import es.pedrazamiguez.splittrip.domain.model.DeviceCompatibilityResult
import es.pedrazamiguez.splittrip.domain.model.ExtractedReceipt
import es.pedrazamiguez.splittrip.domain.model.ExtractionCapability
import es.pedrazamiguez.splittrip.domain.model.ExtractionConfidence
import es.pedrazamiguez.splittrip.domain.model.ExtractionSource
import es.pedrazamiguez.splittrip.domain.model.LocalAiModelPackState
import es.pedrazamiguez.splittrip.domain.model.ModelPackStatus
import es.pedrazamiguez.splittrip.domain.model.ReceiptAttachment
import es.pedrazamiguez.splittrip.domain.service.ReceiptExtractionService
import es.pedrazamiguez.splittrip.domain.service.featuregate.AiReceiptQuota
import es.pedrazamiguez.splittrip.domain.service.featuregate.FeatureGateService
import es.pedrazamiguez.splittrip.domain.usecase.expense.ExtractReceiptFieldsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.setting.ObserveLocalAiModelPackStateUseCase
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AddExpenseUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.AiReceiptQuotaUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.LocalAiPackBannerUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.mapper.ReceiptAutoFillErrorUiMapper
import es.pedrazamiguez.splittrip.features.expense.presentation.model.CategoryUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentMethodUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.SubcategoryUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.action.AddExpenseUiAction
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseStep
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReceiptAutoFillEventHandlerTest {

    private class TestException(message: String) : Exception(message)

    private lateinit var handler: ReceiptAutoFillEventHandler
    private lateinit var extractReceiptFieldsUseCase: ExtractReceiptFieldsUseCase
    private lateinit var receiptExtractionService: ReceiptExtractionService
    private lateinit var formattingHelper: FormattingHelper
    private lateinit var addExpenseUiMapper: AddExpenseUiMapper
    private lateinit var resourceProvider: ResourceProvider
    private lateinit var aiReceiptQuotaUiMapper: AiReceiptQuotaUiMapper
    private lateinit var featureGateService: FeatureGateService
    private lateinit var telemetryTracker: TelemetryTracker
    private lateinit var observeLocalAiModelPackStateUseCase: ObserveLocalAiModelPackStateUseCase
    private lateinit var localAiPackBannerUiMapper: LocalAiPackBannerUiMapper
    private lateinit var receiptAutoFillErrorUiMapper: ReceiptAutoFillErrorUiMapper
    private lateinit var uiState: MutableStateFlow<AddExpenseUiState>
    private lateinit var actions: MutableSharedFlow<AddExpenseUiAction>

    private val capturedCurrencySelections = mutableListOf<String>()
    private val capturedAmountChanges = mutableListOf<String>()
    private val capturedCategorySelections = mutableListOf<String>()
    private val capturedSubcategorySelections = mutableListOf<String>()
    private val capturedPaymentMethodSelections = mutableListOf<String>()

    private val eur = CurrencyUiModel(code = "EUR", displayText = "EUR (€)", decimalDigits = 2)
    private val usd = CurrencyUiModel(code = "USD", displayText = "USD ($)", decimalDigits = 2)
    private val foodCategory = CategoryUiModel(id = "FOOD", displayText = "Food")
    private val cashPaymentMethod = PaymentMethodUiModel(
        id = "CASH",
        displayText = "Cash"
    )
    private val debitCardPaymentMethod = PaymentMethodUiModel(
        id = "DEBIT_CARD",
        displayText = "Debit Card"
    )
    private val creditCardPaymentMethod = PaymentMethodUiModel(
        id = "CREDIT_CARD",
        displayText = "Credit Card"
    )

    @BeforeEach
    fun setUp() {
        extractReceiptFieldsUseCase = mockk()
        receiptExtractionService = mockk()
        formattingHelper = mockk(relaxed = true)
        capturedCurrencySelections.clear()
        capturedAmountChanges.clear()
        capturedCategorySelections.clear()
        capturedSubcategorySelections.clear()
        capturedPaymentMethodSelections.clear()

        addExpenseUiMapper = mockk(relaxed = true)
        resourceProvider = mockk(relaxed = true)
        aiReceiptQuotaUiMapper = AiReceiptQuotaUiMapper(resourceProvider)
        featureGateService = mockk {
            every { observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 100, isProTier = true)
            )
        }
        telemetryTracker = mockk(relaxed = true)
        observeLocalAiModelPackStateUseCase = mockk(relaxed = true)
        localAiPackBannerUiMapper = LocalAiPackBannerUiMapper(
            object : LocaleProvider {
                override fun getCurrentLocale(): Locale = Locale.US
            }
        )
        receiptAutoFillErrorUiMapper = ReceiptAutoFillErrorUiMapper()
        handler = ReceiptAutoFillEventHandler(
            extractReceiptFieldsUseCase = extractReceiptFieldsUseCase,
            receiptExtractionService = receiptExtractionService,
            formattingHelper = formattingHelper,
            addExpenseUiMapper = addExpenseUiMapper,
            featureGateService = featureGateService,
            aiReceiptQuotaUiMapper = aiReceiptQuotaUiMapper,
            telemetryTracker = telemetryTracker,
            observeLocalAiModelPackStateUseCase = observeLocalAiModelPackStateUseCase,
            localAiPackBannerUiMapper = localAiPackBannerUiMapper,
            receiptAutoFillErrorUiMapper = receiptAutoFillErrorUiMapper,
            zoneIdProvider = { ZoneOffset.UTC }
        )
        handler.setOnCurrencySelected { capturedCurrencySelections.add(it) }
        handler.setOnAmountChanged { capturedAmountChanges.add(it) }
        handler.setOnCategorySelected { capturedCategorySelections.add(it) }
        handler.setOnSubcategorySelected { capturedSubcategorySelections.add(it) }
        handler.setOnPaymentMethodSelected { capturedPaymentMethodSelections.add(it) }

        uiState = MutableStateFlow(
            AddExpenseUiState(
                availableCurrencies = persistentListOf(eur, usd),
                selectedCurrency = eur,
                availableCategories = persistentListOf(foodCategory),
                paymentMethods = persistentListOf(cashPaymentMethod),
                isAiModeActive = true
            )
        )
        actions = MutableSharedFlow(replay = 10)
        handler.bind(uiState, actions, TestScope(UnconfinedTestDispatcher()))
    }

    @Nested
    inner class SetAiModeActive {

        @Test
        fun `toggles mode active and updates state`() = runTest {
            uiState.value = uiState.value.copy(isAiModeActive = false)

            handler.handleSetAiModeActive(true)

            assertTrue(uiState.value.isAiModeActive)
        }

        @Test
        fun `navigates from RECEIPT to TITLE when disabling AI mode`() = runTest {
            uiState.value = uiState.value.copy(
                isAiModeActive = true,
                currentStep = AddExpenseStep.RECEIPT
            )

            handler.handleSetAiModeActive(false)

            assertFalse(uiState.value.isAiModeActive)
            assertEquals(AddExpenseStep.TITLE, uiState.value.currentStep)
        }

        @Test
        fun `handleSetAiModeActive true when AI scanning enabled activates AI mode`() = runTest {
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 100, isProTier = true)
            )
            uiState.value = uiState.value.copy(
                isAiCapable = true,
                isAiModeActive = false,
                currentStep = AddExpenseStep.TITLE
            )

            handler.handleSetAiModeActive(true)

            assertTrue(uiState.value.isAiModeActive)
            assertEquals(AddExpenseStep.RECEIPT, uiState.value.currentStep)
        }

        @Test
        fun `handleSetAiModeActive true when AI scanning disabled emits ShowProFeaturePreview`() = runTest {
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 0, isProTier = false)
            )
            uiState.value = uiState.value.copy(
                isAiCapable = true,
                isAiModeActive = false,
                currentStep = AddExpenseStep.TITLE
            )

            handler.handleSetAiModeActive(true)

            assertFalse(uiState.value.isAiModeActive)
            assertEquals(AddExpenseStep.TITLE, uiState.value.currentStep)
            assertEquals(
                listOf(
                    AddExpenseUiAction.ShowProFeaturePreview(
                        ProFeaturePreviewPrompt(
                            previewType = ProFeaturePreviewType.AI_RECEIPT_SCANNING,
                            entrySource = MonetizationTelemetry.EntrySource.AI_RECEIPT_SCANNING
                        )
                    )
                ),
                actions.replayCache
            )
            verify(exactly = 1) {
                telemetryTracker.trackEvent(
                    MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                    mapOf(
                        MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.FEATURE,
                        MonetizationTelemetry.Param.GATE_NAME to "ai_receipt_scanning",
                        MonetizationTelemetry.Param.ENTRY_POINT to MonetizationTelemetry.GateEntryPoint.AI_MODE_TOGGLE,
                        MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                    )
                )
            }
        }

        @Test
        fun `startObservingAiQuota updates isAiGated isAiProFeature and aiRemainingScansLabel dynamically`() =
            runTest {
                val quotaFlow = MutableStateFlow(
                    AiReceiptQuota(usedScans = 1, monthlyLimit = 3, isProTier = false)
                )
                every { featureGateService.observeAiReceiptQuota() } returns quotaFlow
                every {
                    resourceProvider.getQuantityString(R.plurals.expense_autofill_free_scans_remaining, 2, 2)
                } returns "2 free scans left this month"
                every {
                    resourceProvider.getString(R.string.expense_autofill_free_scans_exhausted)
                } returns "0 free scans left this month"

                handler.startObservingAiQuota()

                assertFalse(uiState.value.isAiGated)
                assertFalse(uiState.value.isAiProFeature)
                assertEquals("2 free scans left this month", uiState.value.aiRemainingScansLabel)

                quotaFlow.value = AiReceiptQuota(usedScans = 3, monthlyLimit = 3, isProTier = false)

                assertTrue(uiState.value.isAiGated)
                assertTrue(uiState.value.isAiProFeature)
                assertEquals("0 free scans left this month", uiState.value.aiRemainingScansLabel)
            }

        @Test
        fun `handleSetAiModeActive true when Free trial exhausted emits ShowProFeaturePreview`() =
            runTest {
                every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                    AiReceiptQuota(usedScans = 3, monthlyLimit = 3, isProTier = false)
                )
                uiState.value = uiState.value.copy(
                    isAiCapable = true,
                    isAiModeActive = false,
                    currentStep = AddExpenseStep.TITLE
                )

                handler.handleSetAiModeActive(true)

                assertFalse(uiState.value.isAiModeActive)
                assertEquals(
                    listOf(
                        AddExpenseUiAction.ShowProFeaturePreview(
                            ProFeaturePreviewPrompt(
                                previewType = ProFeaturePreviewType.AI_RECEIPT_SCANNING,
                                entrySource = MonetizationTelemetry.EntrySource.AI_RECEIPT_SCANNING
                            )
                        )
                    ),
                    actions.replayCache
                )
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.FEATURE,
                            MonetizationTelemetry.Param.GATE_NAME to "ai_receipt_scanning",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.AI_MODE_TOGGLE,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                        )
                    )
                }
            }

        @Test
        fun `handleSetAiModeActive true when Pro cap reached emits pro limit pill without navigating`() =
            runTest {
                every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                    AiReceiptQuota(usedScans = 100, monthlyLimit = 100, isProTier = true)
                )
                uiState.value = uiState.value.copy(
                    isAiCapable = true,
                    isAiModeActive = false,
                    currentStep = AddExpenseStep.TITLE
                )

                handler.handleSetAiModeActive(true)

                assertFalse(uiState.value.isAiModeActive)
                assertEquals(
                    listOf(
                        AddExpenseUiAction.ShowPill(
                            UiText.StringResource(R.string.expense_autofill_pro_monthly_limit_reached, 100)
                        )
                    ),
                    actions.replayCache
                )
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.FEATURE,
                            MonetizationTelemetry.Param.GATE_NAME to "ai_receipt_scanning",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.AI_MODE_TOGGLE,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to false
                        )
                    )
                }
            }
    }

    @Nested
    inner class DismissAutoFillBanner {

        @Test
        fun `clears banner in state`() = runTest {
            uiState.value = uiState.value.copy(
                autoFillBanner = mockk()
            )

            handler.handleDismissAutoFillBanner()

            assertNull(uiState.value.autoFillBanner)
        }
    }

    @Nested
    inner class ReceiptAttachmentSuccess {

        private val attachment = ReceiptAttachment(
            localUri = "uri",
            mimeType = "image/webp",
            capturedAtMillis = 1000L
        )

        @Test
        fun `handleReceiptAttached when AI scanning is disabled emits ShowProFeaturePreview`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 0, isProTier = false)
            )

            handler.handleReceiptAttached(attachment)

            assertEquals(
                listOf(
                    AddExpenseUiAction.ShowProFeaturePreview(
                        ProFeaturePreviewPrompt(
                            previewType = ProFeaturePreviewType.AI_RECEIPT_SCANNING,
                            entrySource = MonetizationTelemetry.EntrySource.AI_RECEIPT_SCANNING
                        )
                    )
                ),
                actions.replayCache
            )
            coVerify(exactly = 0) { extractReceiptFieldsUseCase(any()) }
            assertFalse(uiState.value.isAnalyzingReceipt)
            verify(exactly = 1) {
                telemetryTracker.trackEvent(
                    MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                    mapOf(
                        MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.FEATURE,
                        MonetizationTelemetry.Param.GATE_NAME to "ai_receipt_scanning",
                        MonetizationTelemetry.Param.ENTRY_POINT to
                            MonetizationTelemetry.GateEntryPoint.AI_RECEIPT_ATTACH,
                        MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                    )
                )
            }
        }

        @Test
        fun `handleReceiptAttached when Free trial exhausted blocks extraction and emits ShowProFeaturePreview`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                    AiReceiptQuota(usedScans = 3, monthlyLimit = 3, isProTier = false)
                )

                handler.handleReceiptAttached(attachment)

                assertEquals(
                    listOf(
                        AddExpenseUiAction.ShowProFeaturePreview(
                            ProFeaturePreviewPrompt(
                                previewType = ProFeaturePreviewType.AI_RECEIPT_SCANNING,
                                entrySource = MonetizationTelemetry.EntrySource.AI_RECEIPT_SCANNING
                            )
                        )
                    ),
                    actions.replayCache
                )
                coVerify(exactly = 0) { extractReceiptFieldsUseCase(any()) }
                assertFalse(uiState.value.isAnalyzingReceipt)
                verify(exactly = 1) {
                    telemetryTracker.trackEvent(
                        MonetizationTelemetry.Event.FEATURE_GATE_BLOCKED,
                        mapOf(
                            MonetizationTelemetry.Param.GATE_TYPE to MonetizationTelemetry.GateType.FEATURE,
                            MonetizationTelemetry.Param.GATE_NAME to "ai_receipt_scanning",
                            MonetizationTelemetry.Param.ENTRY_POINT to
                                MonetizationTelemetry.GateEntryPoint.AI_RECEIPT_ATTACH,
                            MonetizationTelemetry.Param.UPGRADE_PROMPTED to true
                        )
                    )
                }
            }

        @Test
        fun `handleReceiptAttached when AI scanning is enabled proceeds to extract receipt fields`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                AiReceiptQuota(usedScans = 0, monthlyLimit = 100, isProTier = true)
            )
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Starbucks",
                    amount = BigDecimal("12.50"),
                    currency = "USD",
                    date = null,
                    time = null,
                    vendor = null,
                    category = null,
                    paymentMethod = null,
                    notes = null,
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )

            handler.handleReceiptAttached(attachment)

            coVerify(exactly = 1) { extractReceiptFieldsUseCase(attachment) }
            assertEquals("Starbucks", uiState.value.expenseTitle)
        }

        @Test
        fun `shows unavailable pill if device is not AI capable`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED

            handler.handleReceiptAttached(attachment)

            val actionList = actions.replayCache
            assertTrue(actionList.any { it is AddExpenseUiAction.ShowPill })
        }

        @Test
        fun `extracts fields and merges them successfully`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Starbucks",
                    amount = BigDecimal("12.50"),
                    currency = "USD",
                    date = LocalDate.of(2025, 1, 1),
                    time = LocalTime.of(10, 30),
                    vendor = "Starbucks Store",
                    category = "FOOD",
                    paymentMethod = "CASH",
                    notes = "my locator",
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )
            every { formattingHelper.formatCentsValue(1250L, 2) } returns "12.50"
            every { addExpenseUiMapper.formatExpenseDateForDisplay(1735727400000L) } returns "Jan 1, 2025, 10:30 AM"

            handler.handleReceiptAttached(attachment)

            assertEquals("Starbucks", uiState.value.expenseTitle)
            assertEquals("Starbucks Store", uiState.value.vendor)
            assertEquals("my locator", uiState.value.notes)
            // 2025-01-01T10:30 UTC epoch millis = 1735727400000L
            assertEquals(1735727400000L, uiState.value.expenseDateMillis)
            assertEquals("Jan 1, 2025, 10:30 AM", uiState.value.formattedExpenseDate)
            assertEquals("USD", capturedCurrencySelections.single())
            assertEquals("12.50", capturedAmountChanges.single())
            assertEquals("FOOD", capturedCategorySelections.single())
            assertEquals("CASH", capturedPaymentMethodSelections.single())
            assertNotNull(uiState.value.autoFillBanner)
            assertEquals(ExtractionSource.AI_CORE, uiState.value.autoFillBanner?.source)
            assertTrue(
                uiState.value.autoFillBanner?.fields?.contains(
                    UiText.StringResource(R.string.expense_field_notes)
                ) == true
            )
        }

        @Test
        fun `handleReceiptAttached parses date and time using local timezone`() = runTest {
            val shanghaiHandler = ReceiptAutoFillEventHandler(
                extractReceiptFieldsUseCase = extractReceiptFieldsUseCase,
                receiptExtractionService = receiptExtractionService,
                formattingHelper = formattingHelper,
                addExpenseUiMapper = addExpenseUiMapper,
                featureGateService = featureGateService,
                aiReceiptQuotaUiMapper = aiReceiptQuotaUiMapper,
                telemetryTracker = telemetryTracker,
                observeLocalAiModelPackStateUseCase = observeLocalAiModelPackStateUseCase,
                localAiPackBannerUiMapper = localAiPackBannerUiMapper,
                receiptAutoFillErrorUiMapper = receiptAutoFillErrorUiMapper,
                zoneIdProvider = { ZoneId.of("Asia/Shanghai") }
            )
            shanghaiHandler.bind(uiState, actions, TestScope(UnconfinedTestDispatcher()))

            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Breakfast in Shanghai",
                    amount = BigDecimal("25.00"),
                    currency = "CNY",
                    date = LocalDate.of(2026, 10, 28),
                    time = LocalTime.of(6, 58),
                    vendor = null,
                    category = null,
                    paymentMethod = null,
                    notes = null,
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )
            every { formattingHelper.formatCentsValue(2500L, 2) } returns "25.00"
            every { addExpenseUiMapper.formatExpenseDateForDisplay(1793141880000L) } returns "Oct 28, 2026, 6:58 AM"

            shanghaiHandler.handleReceiptAttached(attachment)

            // 2026-10-28 06:58 Asia/Shanghai (UTC+8) -> 2026-10-27T22:58:00Z -> 1793141880000L
            assertEquals(1793141880000L, uiState.value.expenseDateMillis)
            assertEquals("Oct 28, 2026, 6:58 AM", uiState.value.formattedExpenseDate)
        }

        @Test
        fun `extracts category even when a different category is already selected`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Theater Ticket",
                    amount = BigDecimal("45.00"),
                    currency = "EUR",
                    date = LocalDate.of(2025, 1, 1),
                    time = LocalTime.of(19, 0),
                    vendor = "Teatro Lope de Vega",
                    category = "ENTERTAINMENT",
                    paymentMethod = "CREDIT_CARD",
                    notes = "Localizador: XYZ123",
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )
            every { formattingHelper.formatCentsValue(4500L, 2) } returns "45.00"

            val otherCategory = CategoryUiModel(id = "OTHER", displayText = "Other")
            val entertainmentCategory = CategoryUiModel(id = "ENTERTAINMENT", displayText = "Entertainment")
            uiState.value = uiState.value.copy(
                availableCategories = persistentListOf(foodCategory, otherCategory, entertainmentCategory),
                selectedCategory = foodCategory
            )

            handler.handleReceiptAttached(attachment)

            assertEquals("ENTERTAINMENT", capturedCategorySelections.single())
            assertTrue(
                uiState.value.autoFillBanner?.fields?.contains(
                    UiText.StringResource(R.string.add_expense_category_title)
                ) == true
            )
        }

        @Test
        fun `tryMergeCategory selects valid category outside current availableCategories`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Electric Bill",
                    amount = BigDecimal("85.00"),
                    currency = "EUR",
                    date = LocalDate.of(2025, 1, 1),
                    time = null,
                    vendor = "Iberdrola",
                    category = "HOME",
                    paymentMethod = null,
                    notes = null,
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )
            every { formattingHelper.formatCentsValue(8500L, 2) } returns "85.00"

            handler.handleReceiptAttached(attachment)

            assertEquals("HOME", capturedCategorySelections.single())
            assertTrue(
                uiState.value.autoFillBanner?.fields?.contains(
                    UiText.StringResource(R.string.add_expense_category_title)
                ) == true
            )
        }

        @Test
        fun `does not extract fields when AI mode is disabled`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            uiState.value = uiState.value.copy(isAiModeActive = false)

            handler.handleReceiptAttached(attachment)

            io.mockk.coVerify(exactly = 0) { extractReceiptFieldsUseCase(any()) }
        }

        @Test
        fun `does not overwrite pre-populated values`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Starbucks",
                    amount = BigDecimal("12.50"),
                    currency = "USD",
                    date = LocalDate.of(2025, 1, 1),
                    time = LocalTime.of(10, 30),
                    vendor = "Starbucks Store",
                    category = "FOOD",
                    paymentMethod = "CASH",
                    notes = "my locator",
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )

            uiState.value = uiState.value.copy(
                expenseTitle = "Pre-populated Title",
                vendor = "Pre-populated Vendor",
                notes = "Pre-populated Notes",
                sourceAmount = "10.00",
                expenseDateMillis = 9999L,
                isExpenseDateModifiedByUser = true,
                selectedCurrency = usd,
                selectedPaymentMethod = cashPaymentMethod
            )

            handler.handleReceiptAttached(attachment)

            assertEquals("Pre-populated Title", uiState.value.expenseTitle)
            assertEquals("Pre-populated Vendor", uiState.value.vendor)
            assertEquals("Pre-populated Notes", uiState.value.notes)
            assertEquals(9999L, uiState.value.expenseDateMillis)
            assertTrue(capturedCurrencySelections.isEmpty())
            assertTrue(capturedAmountChanges.isEmpty())
            assertTrue(capturedPaymentMethodSelections.isEmpty())
        }

        @Test
        fun `does not overwrite payment method if user changed it from default before scan`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Starbucks",
                    amount = BigDecimal("12.50"),
                    currency = "USD",
                    date = LocalDate.of(2025, 1, 1),
                    time = LocalTime.of(10, 30),
                    vendor = "Starbucks Store",
                    category = "FOOD",
                    paymentMethod = "CREDIT_CARD",
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )

            val creditCardPaymentMethod = PaymentMethodUiModel(
                id = "CREDIT_CARD",
                displayText = "Credit Card"
            )

            uiState.value = uiState.value.copy(
                paymentMethods = persistentListOf(cashPaymentMethod, creditCardPaymentMethod),
                selectedPaymentMethod = creditCardPaymentMethod
            )

            handler.handleReceiptAttached(attachment)

            assertTrue(capturedPaymentMethodSelections.isEmpty())
        }

        @Test
        fun `does not overwrite fields changed while extraction is in-flight`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } answers {
                uiState.value = uiState.value.copy(
                    expenseTitle = "In-flight Title",
                    vendor = "In-flight Vendor",
                    notes = "In-flight Notes",
                    expenseDateMillis = 8888L,
                    isExpenseDateModifiedByUser = true,
                    selectedCurrency = usd,
                    selectedPaymentMethod = cashPaymentMethod
                )
                Result.success(
                    ExtractedReceipt(
                        title = "Extracted Title",
                        amount = BigDecimal("12.50"),
                        currency = "EUR",
                        date = LocalDate.of(2025, 1, 1),
                        time = LocalTime.of(10, 30),
                        vendor = "Extracted Vendor",
                        category = "FOOD",
                        paymentMethod = "CREDIT_CARD",
                        notes = "Extracted Notes",
                        confidence = ExtractionConfidence.HIGH,
                        source = ExtractionSource.AI_CORE
                    )
                )
            }

            uiState.value = uiState.value.copy(
                expenseTitle = "",
                vendor = "",
                notes = "",
                expenseDateMillis = null,
                selectedCurrency = eur,
                selectedPaymentMethod = cashPaymentMethod
            )

            handler.handleReceiptAttached(attachment)

            assertEquals("In-flight Title", uiState.value.expenseTitle)
            assertEquals("In-flight Vendor", uiState.value.vendor)
            assertEquals("In-flight Notes", uiState.value.notes)
            assertEquals(8888L, uiState.value.expenseDateMillis)
            assertTrue(capturedCurrencySelections.isEmpty())
            assertTrue(capturedPaymentMethodSelections.isEmpty())
        }

        @Test
        fun `rounds extracted amount and handles overflow safely`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Starbucks",
                    amount = BigDecimal("12.34567"),
                    currency = "EUR",
                    date = LocalDate.of(2025, 1, 1),
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )
            every { formattingHelper.formatCentsValue(1235L, 2) } returns "12.35"

            handler.handleReceiptAttached(attachment)

            assertEquals("12.35", capturedAmountChanges.single())
        }

        @Test
        fun `handles extracted amount overflow safely`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Starbucks",
                    amount = BigDecimal("92233720368547758079223372036854775807"),
                    currency = "EUR",
                    date = LocalDate.of(2025, 1, 1),
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )

            handler.handleReceiptAttached(attachment)

            assertTrue(capturedAmountChanges.isEmpty())
        }

        @Test
        fun `navigates to next step on successful extraction`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    title = "Starbucks",
                    amount = BigDecimal("12.50"),
                    currency = "EUR",
                    date = LocalDate.of(2025, 1, 1),
                    confidence = ExtractionConfidence.HIGH,
                    source = ExtractionSource.AI_CORE
                )
            )
            every { formattingHelper.formatCentsValue(1250L, 2) } returns "12.50"

            uiState.value = uiState.value.copy(
                isAiCapable = true,
                isAiModeActive = true,
                currentStep = AddExpenseStep.RECEIPT
            )

            handler.handleReceiptAttached(attachment)

            assertEquals(AddExpenseStep.TITLE, uiState.value.currentStep)
        }

        @Test
        fun `overwrites unedited DEBIT_CARD default with extracted method when CASH is first`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                    ExtractedReceipt(
                        title = null,
                        amount = null,
                        currency = null,
                        date = null,
                        paymentMethod = "CASH",
                        confidence = ExtractionConfidence.HIGH,
                        source = ExtractionSource.AI_CORE
                    )
                )
                uiState.value = uiState.value.copy(
                    paymentMethods = persistentListOf(
                        cashPaymentMethod,
                        debitCardPaymentMethod,
                        creditCardPaymentMethod
                    ),
                    selectedPaymentMethod = debitCardPaymentMethod,
                    initialFormSnapshot = null
                )

                handler.handleReceiptAttached(attachment)

                assertEquals(listOf("CASH"), capturedPaymentMethodSelections)
                assertTrue(
                    uiState.value.autoFillBanner?.fields?.contains(
                        UiText.StringResource(R.string.expense_field_payment_method)
                    ) == true
                )
            }

        @Test
        fun `overwrites unedited MRU payment method captured in initialFormSnapshot with extracted payment method`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                    ExtractedReceipt(
                        title = null,
                        amount = null,
                        currency = null,
                        date = null,
                        paymentMethod = "CASH",
                        confidence = ExtractionConfidence.HIGH,
                        source = ExtractionSource.AI_CORE
                    )
                )
                val initialState = uiState.value.copy(
                    paymentMethods = persistentListOf(
                        creditCardPaymentMethod,
                        cashPaymentMethod,
                        debitCardPaymentMethod
                    ),
                    selectedPaymentMethod = creditCardPaymentMethod
                )
                uiState.value = initialState.copy(
                    initialFormSnapshot = initialState.toFormSnapshot()
                )

                handler.handleReceiptAttached(attachment)

                assertEquals(listOf("CASH"), capturedPaymentMethodSelections)
            }

        @Test
        fun `does not overwrite payment method if user changed from DEBIT_CARD initial default to CASH before scan`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                    ExtractedReceipt(
                        title = null,
                        amount = null,
                        currency = null,
                        date = null,
                        paymentMethod = "DEBIT_CARD",
                        confidence = ExtractionConfidence.HIGH,
                        source = ExtractionSource.AI_CORE
                    )
                )
                val initialState = uiState.value.copy(
                    paymentMethods = persistentListOf(
                        cashPaymentMethod,
                        debitCardPaymentMethod,
                        creditCardPaymentMethod
                    ),
                    selectedPaymentMethod = debitCardPaymentMethod
                )
                uiState.value = initialState.copy(
                    initialFormSnapshot = initialState.toFormSnapshot(),
                    selectedPaymentMethod = cashPaymentMethod
                )

                handler.handleReceiptAttached(attachment)

                assertTrue(capturedPaymentMethodSelections.isEmpty())
            }
    }

    @Nested
    inner class AnalyzingReceiptState {

        private val attachment = ReceiptAttachment(
            localUri = "uri",
            mimeType = "image/webp",
            capturedAtMillis = 1000L
        )

        private val extracted = ExtractedReceipt(
            title = "Starbucks",
            amount = BigDecimal("12.50"),
            currency = "EUR",
            date = LocalDate.of(2025, 1, 1),
            confidence = ExtractionConfidence.HIGH,
            source = ExtractionSource.AI_CORE
        )

        @Test
        fun `toggles analyzing flag true during extraction then false on success`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            val observedDuringExtraction = mutableListOf<Boolean>()
            coEvery { extractReceiptFieldsUseCase(attachment) } answers {
                observedDuringExtraction.add(uiState.value.isAnalyzingReceipt)
                Result.success(extracted)
            }
            every { formattingHelper.formatCentsValue(1250L, 2) } returns "12.50"

            assertFalse(uiState.value.isAnalyzingReceipt)

            handler.handleReceiptAttached(attachment)

            assertEquals(listOf(true), observedDuringExtraction)
            assertFalse(uiState.value.isAnalyzingReceipt)
        }

        @Test
        fun `toggles analyzing flag true during extraction then false on failure`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            val observedDuringExtraction = mutableListOf<Boolean>()
            coEvery { extractReceiptFieldsUseCase(attachment) } answers {
                observedDuringExtraction.add(uiState.value.isAnalyzingReceipt)
                Result.failure(RuntimeException("boom"))
            }

            handler.handleReceiptAttached(attachment)

            assertEquals(listOf(true), observedDuringExtraction)
            assertFalse(uiState.value.isAnalyzingReceipt)
        }

        @Test
        fun `toggles analyzing flag true during extraction then false on unexpected exception`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            val observedDuringExtraction = mutableListOf<Boolean>()
            coEvery { extractReceiptFieldsUseCase(attachment) } answers {
                observedDuringExtraction.add(uiState.value.isAnalyzingReceipt)
                throw TestException("unexpected throw")
            }

            handler.handleReceiptAttached(attachment)

            assertEquals(listOf(true), observedDuringExtraction)
            assertFalse(uiState.value.isAnalyzingReceipt)
        }

        @Test
        fun `rethrows CancellationException when extraction throws it`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } throws
                CancellationException("cancelled")

            handler.handleReceiptAttached(attachment)

            val actionList = actions.replayCache
            assertFalse(actionList.any { it is AddExpenseUiAction.ShowPill })
            assertTrue(uiState.value.isAnalyzingReceipt)
        }

        @Test
        fun `does not set analyzing flag when device is not AI capable`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED

            handler.handleReceiptAttached(attachment)

            assertFalse(uiState.value.isAnalyzingReceipt)
        }
    }

    @Nested
    inner class CategoryAndSubcategoryMerge {

        private val attachment = ReceiptAttachment(
            localUri = "uri",
            mimeType = "image/webp",
            capturedAtMillis = 1000L
        )
        private val otherCategory = CategoryUiModel(id = "OTHER", displayText = "Other")
        private val transportCategory = CategoryUiModel(id = "TRANSPORT", displayText = "Transport")

        @Test
        fun `merges extracted category and compatible subcategory and adds both to autoFillBanner`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            uiState.value = uiState.value.copy(
                availableCategories = persistentListOf(otherCategory, foodCategory),
                selectedCategory = otherCategory,
                selectedSubcategory = null
            )
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    amount = null,
                    currency = null,
                    date = null,
                    title = null,
                    category = "FOOD",
                    subcategory = "RESTAURANT",
                    source = ExtractionSource.AI_CORE,
                    confidence = ExtractionConfidence.MEDIUM
                )
            )

            handler.handleReceiptAttached(attachment)

            assertEquals(listOf("FOOD"), capturedCategorySelections)
            assertEquals(listOf("RESTAURANT"), capturedSubcategorySelections)
            val fields = uiState.value.autoFillBanner?.fields.orEmpty()
            assertTrue(fields.contains(UiText.StringResource(R.string.add_expense_category_title)))
            assertTrue(fields.contains(UiText.StringResource(R.string.add_expense_subcategory_title)))
        }

        @Test
        fun `merges extracted subcategory when extracted category already matches selectedCategory`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            uiState.value = uiState.value.copy(
                availableCategories = persistentListOf(foodCategory),
                selectedCategory = foodCategory,
                selectedSubcategory = null
            )
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    amount = null,
                    currency = null,
                    date = null,
                    title = null,
                    category = "FOOD",
                    subcategory = "CAFE_BREAKFAST",
                    source = ExtractionSource.AI_CORE,
                    confidence = ExtractionConfidence.MEDIUM
                )
            )

            handler.handleReceiptAttached(attachment)

            assertTrue(capturedCategorySelections.isEmpty())
            assertEquals(listOf("CAFE_BREAKFAST"), capturedSubcategorySelections)
            val fields = uiState.value.autoFillBanner?.fields.orEmpty()
            assertTrue(fields.contains(UiText.StringResource(R.string.add_expense_subcategory_title)))
        }

        @Test
        fun `ignores extracted subcategory that does not belong to effective category`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            uiState.value = uiState.value.copy(
                availableCategories = persistentListOf(otherCategory, foodCategory),
                selectedCategory = otherCategory,
                selectedSubcategory = null
            )
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    amount = null,
                    currency = null,
                    date = null,
                    title = null,
                    category = "FOOD",
                    subcategory = "HOTEL",
                    source = ExtractionSource.AI_CORE,
                    confidence = ExtractionConfidence.MEDIUM
                )
            )

            handler.handleReceiptAttached(attachment)

            assertEquals(listOf("FOOD"), capturedCategorySelections)
            assertTrue(capturedSubcategorySelections.isEmpty())
        }

        @Test
        fun `does not overwrite manually selected subcategory before scan`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            uiState.value = uiState.value.copy(
                availableCategories = persistentListOf(foodCategory, transportCategory),
                selectedCategory = foodCategory,
                selectedSubcategory = SubcategoryUiModel(
                    subcategory = ExpenseSubcategory.CAFE_BREAKFAST,
                    name = UiText.DynamicString("Cafe"),
                    icon = TablerIcons.Outline.ChefHat
                )
            )
            coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                ExtractedReceipt(
                    amount = null,
                    currency = null,
                    date = null,
                    title = null,
                    category = "TRANSPORT",
                    subcategory = "TRAIN",
                    source = ExtractionSource.AI_CORE,
                    confidence = ExtractionConfidence.MEDIUM
                )
            )

            handler.handleReceiptAttached(attachment)

            assertTrue(capturedCategorySelections.isEmpty())
            assertTrue(capturedSubcategorySelections.isEmpty())
        }

        @Test
        fun `does not overwrite category or subcategory when user changed category before scan`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                val initialState = uiState.value.copy(
                    availableCategories = persistentListOf(otherCategory, foodCategory, transportCategory),
                    selectedCategory = otherCategory,
                    selectedSubcategory = null
                )
                uiState.value = initialState.copy(
                    initialFormSnapshot = initialState.toFormSnapshot(),
                    selectedCategory = foodCategory
                )
                coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                    ExtractedReceipt(
                        amount = null,
                        currency = null,
                        date = null,
                        title = null,
                        category = "TRANSPORT",
                        subcategory = "TRAIN",
                        source = ExtractionSource.AI_CORE,
                        confidence = ExtractionConfidence.MEDIUM
                    )
                )

                handler.handleReceiptAttached(attachment)

                assertTrue(capturedCategorySelections.isEmpty())
                assertTrue(capturedSubcategorySelections.isEmpty())
            }

        @Test
        fun `does not overwrite category or subcategory changed while extraction is in-flight`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            uiState.value = uiState.value.copy(
                availableCategories = persistentListOf(otherCategory, foodCategory, transportCategory),
                selectedCategory = otherCategory,
                selectedSubcategory = null
            )
            coEvery { extractReceiptFieldsUseCase(attachment) } answers {
                uiState.value = uiState.value.copy(
                    selectedCategory = foodCategory,
                    selectedSubcategory = SubcategoryUiModel(
                        subcategory = ExpenseSubcategory.RESTAURANT,
                        name = UiText.DynamicString("Restaurant"),
                        icon = TablerIcons.Outline.ChefHat
                    )
                )
                Result.success(
                    ExtractedReceipt(
                        amount = null,
                        currency = null,
                        date = null,
                        title = null,
                        category = "TRANSPORT",
                        subcategory = "TRAIN",
                        source = ExtractionSource.AI_CORE,
                        confidence = ExtractionConfidence.MEDIUM
                    )
                )
            }

            handler.handleReceiptAttached(attachment)

            assertTrue(capturedCategorySelections.isEmpty())
            assertTrue(capturedSubcategorySelections.isEmpty())
        }
    }

    @Nested
    inner class LocalAiPackBannerTests {

        private val eligibleState = LocalAiModelPackState(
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

        @Test
        fun `startObservingLocalAiPackState sets banner when eligible and hides on DismissLocalAiPackBanner`() =
            runTest {
                val packStateFlow = MutableStateFlow(eligibleState)
                every { observeLocalAiModelPackStateUseCase() } returns packStateFlow
                every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED

                handler.startObservingLocalAiPackState()

                assertNotNull(uiState.value.localAiPackBanner)
                assertEquals("500 MB", uiState.value.localAiPackBanner?.sizeBadge)

                handler.handleDismissLocalAiPackBanner()
                assertNull(uiState.value.localAiPackBanner)

                // Re-emission keeps banner dismissed
                packStateFlow.value = eligibleState.copy(isWifiOnly = false)
                assertNull(uiState.value.localAiPackBanner)
            }

        @Test
        fun `handleOpenLocalAiPackSettings emits NavigateToLocalAiPackSettings`() = runTest {
            handler.handleOpenLocalAiPackSettings()

            assertEquals(
                listOf(AddExpenseUiAction.NavigateToLocalAiPackSettings),
                actions.replayCache
            )
        }

        @Test
        fun `startObservingLocalAiPackState sets localAiPackBanner to null when AICore is supported`() = runTest {
            val packStateFlow = MutableStateFlow(eligibleState.copy(isAiCoreSupported = true))
            every { observeLocalAiModelPackStateUseCase() } returns packStateFlow
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI

            handler.startObservingLocalAiPackState()

            assertNull(uiState.value.localAiPackBanner)
        }

        @Test
        fun `startObservingLocalAiPackState auto-activates RECEIPT step on pack install with clean form`() =
            runTest {
                val packStateFlow = MutableStateFlow(eligibleState)
                every { observeLocalAiModelPackStateUseCase() } returns packStateFlow
                every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED

                val initialState = uiState.value.copy(
                    isConfigLoaded = true,
                    isEditMode = false,
                    isAiCapable = false,
                    isAiModeActive = false,
                    isAiGated = false,
                    currentStep = AddExpenseStep.TITLE
                )
                uiState.value = initialState.copy(initialFormSnapshot = initialState.toFormSnapshot())

                handler.startObservingLocalAiPackState()
                packStateFlow.value = eligibleState.copy(
                    status = ModelPackStatus.Installed("1.0.0", 524_288_000L),
                    activeEngine = AiEngineType.LITE_RT_LM
                )

                val state = uiState.value
                assertTrue(state.isAiCapable)
                assertNull(state.localAiPackBanner)
                assertTrue(state.isAiModeActive)
                assertEquals(AddExpenseStep.RECEIPT, state.currentStep)
                assertFalse(state.isDirty)
            }

        @Test
        fun `startObservingLocalAiPackState sets isAiCapable without step jump when trial exhausted`() =
            runTest {
                val packStateFlow = MutableStateFlow(eligibleState)
                every { observeLocalAiModelPackStateUseCase() } returns packStateFlow
                every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED

                val initialState = uiState.value.copy(
                    isConfigLoaded = true,
                    isEditMode = false,
                    isAiCapable = false,
                    isAiModeActive = false,
                    isAiGated = true,
                    currentStep = AddExpenseStep.TITLE
                )
                uiState.value = initialState.copy(initialFormSnapshot = initialState.toFormSnapshot())

                handler.startObservingLocalAiPackState()
                packStateFlow.value = eligibleState.copy(
                    status = ModelPackStatus.Installed("1.0.0", 524_288_000L),
                    activeEngine = AiEngineType.LITE_RT_LM
                )

                val state = uiState.value
                assertTrue(state.isAiCapable)
                assertFalse(state.isAiModeActive)
                assertEquals(AddExpenseStep.TITLE, state.currentStep)
                assertNull(state.localAiPackBanner)
            }

        @Test
        fun `startObservingLocalAiPackState does not jump steps when user has already started typing on TITLE`() =
            runTest {
                val packStateFlow = MutableStateFlow(eligibleState)
                every { observeLocalAiModelPackStateUseCase() } returns packStateFlow
                every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED

                val initialState = uiState.value.copy(
                    isConfigLoaded = true,
                    isEditMode = false,
                    isAiCapable = false,
                    isAiModeActive = false,
                    isAiGated = false,
                    currentStep = AddExpenseStep.TITLE
                )
                uiState.value = initialState.copy(
                    expenseTitle = "Lunch",
                    initialFormSnapshot = initialState.toFormSnapshot()
                )
                assertTrue(uiState.value.isDirty)

                handler.startObservingLocalAiPackState()
                packStateFlow.value = eligibleState.copy(
                    status = ModelPackStatus.Installed("1.0.0", 524_288_000L),
                    activeEngine = AiEngineType.LITE_RT_LM
                )

                val state = uiState.value
                assertTrue(state.isAiCapable)
                assertFalse(state.isAiModeActive)
                assertEquals(AddExpenseStep.TITLE, state.currentStep)
            }

        @Test
        fun `handleReceiptAttached proceeds when isAiCapable is true despite stale capability cache`() =
            runTest {
                val attachment = ReceiptAttachment(
                    localUri = "uri",
                    mimeType = "image/webp",
                    capturedAtMillis = 1000L
                )
                uiState.value = uiState.value.copy(
                    isAiCapable = true,
                    isAiModeActive = true
                )
                every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED
                every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                    AiReceiptQuota(usedScans = 1, monthlyLimit = 3, isProTier = false)
                )
                coEvery { extractReceiptFieldsUseCase(attachment) } returns Result.success(
                    ExtractedReceipt(
                        title = "Cafe Central",
                        amount = BigDecimal("8.50"),
                        currency = "EUR",
                        date = null,
                        time = null,
                        vendor = "Cafe Central",
                        category = null,
                        paymentMethod = null,
                        notes = null,
                        confidence = ExtractionConfidence.HIGH,
                        source = ExtractionSource.LITE_RT_LM
                    )
                )

                handler.handleReceiptAttached(attachment)

                coVerify(exactly = 1) { extractReceiptFieldsUseCase(attachment) }
                assertEquals("Cafe Central", uiState.value.vendor)
            }

        @Test
        fun `handleReceiptAttached blocks with paywall when Free trial with local pack is exhausted`() =
            runTest {
                val attachment = ReceiptAttachment(
                    localUri = "uri",
                    mimeType = "image/webp",
                    capturedAtMillis = 1000L
                )
                uiState.value = uiState.value.copy(
                    isAiCapable = true,
                    isAiModeActive = true
                )
                every { receiptExtractionService.capability() } returns ExtractionCapability.UNSUPPORTED
                every { featureGateService.observeAiReceiptQuota() } returns flowOf(
                    AiReceiptQuota(usedScans = 3, monthlyLimit = 3, isProTier = false)
                )

                handler.handleReceiptAttached(attachment)

                assertEquals(
                    listOf(
                        AddExpenseUiAction.ShowProFeaturePreview(
                            ProFeaturePreviewPrompt(
                                previewType = ProFeaturePreviewType.AI_RECEIPT_SCANNING,
                                entrySource = MonetizationTelemetry.EntrySource.AI_RECEIPT_SCANNING
                            )
                        )
                    ),
                    actions.replayCache
                )
                coVerify(exactly = 0) { extractReceiptFieldsUseCase(any()) }
            }
    }

    @Nested
    inner class ExtractionErrorFeedback {

        private val attachment = ReceiptAttachment(
            localUri = "uri",
            mimeType = "image/webp",
            capturedAtMillis = 1000L
        )

        @Test
        fun `emits model unavailable pill when extraction fails with AiCoreModelUnavailableException`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns
                Result.failure(AiCoreModelUnavailableException())

            handler.handleReceiptAttached(attachment)

            assertFalse(uiState.value.isAnalyzingReceipt)
            assertEquals(
                listOf(
                    AddExpenseUiAction.ShowPill(
                        UiText.StringResource(R.string.expense_autofill_aicore_model_unavailable)
                    )
                ),
                actions.replayCache
            )
        }

        @Test
        fun `emits insufficient storage pill when extraction fails with AiCoreInsufficientStorageException`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                coEvery { extractReceiptFieldsUseCase(attachment) } returns
                    Result.failure(AiCoreInsufficientStorageException())

                handler.handleReceiptAttached(attachment)

                assertFalse(uiState.value.isAnalyzingReceipt)
                assertEquals(
                    listOf(
                        AddExpenseUiAction.ShowPill(
                            UiText.StringResource(R.string.expense_autofill_aicore_insufficient_storage)
                        )
                    ),
                    actions.replayCache
                )
            }

        @Test
        fun `emits update required pill when extraction fails with AiCoreUpdateRequiredException`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns
                Result.failure(AiCoreUpdateRequiredException())

            handler.handleReceiptAttached(attachment)

            assertFalse(uiState.value.isAnalyzingReceipt)
            assertEquals(
                listOf(
                    AddExpenseUiAction.ShowPill(
                        UiText.StringResource(R.string.expense_autofill_aicore_update_required)
                    )
                ),
                actions.replayCache
            )
        }

        @Test
        fun `emits busy pill when extraction fails with AiCoreBusyException`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns
                Result.failure(AiCoreBusyException())

            handler.handleReceiptAttached(attachment)

            assertFalse(uiState.value.isAnalyzingReceipt)
            assertEquals(
                listOf(
                    AddExpenseUiAction.ShowPill(
                        UiText.StringResource(R.string.expense_autofill_aicore_busy)
                    )
                ),
                actions.replayCache
            )
        }

        @Test
        fun `emits service disconnected pill when extraction fails with AiCoreServiceDisconnectedException`() =
            runTest {
                every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
                coEvery { extractReceiptFieldsUseCase(attachment) } returns
                    Result.failure(AiCoreServiceDisconnectedException())

                handler.handleReceiptAttached(attachment)

                assertFalse(uiState.value.isAnalyzingReceipt)
                assertEquals(
                    listOf(
                        AddExpenseUiAction.ShowPill(
                            UiText.StringResource(R.string.expense_autofill_aicore_service_disconnected)
                        )
                    ),
                    actions.replayCache
                )
            }

        @Test
        fun `emits generic failed pill when extraction fails with generic RuntimeException`() = runTest {
            every { receiptExtractionService.capability() } returns ExtractionCapability.ON_DEVICE_AI
            coEvery { extractReceiptFieldsUseCase(attachment) } returns
                Result.failure(RuntimeException("boom"))

            handler.handleReceiptAttached(attachment)

            assertFalse(uiState.value.isAnalyzingReceipt)
            assertEquals(
                listOf(
                    AddExpenseUiAction.ShowPill(
                        UiText.StringResource(R.string.expense_autofill_failed)
                    )
                ),
                actions.replayCache
            )
        }
    }
}
