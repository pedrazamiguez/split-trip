package es.pedrazamiguez.splittrip.features.expense.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.presentation.UiText
import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Car
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper.UserUiMapper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.SubunitOptionUiModel
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.domain.constant.DomainConstants
import es.pedrazamiguez.splittrip.domain.enums.AddOnMode
import es.pedrazamiguez.splittrip.domain.enums.AddOnType
import es.pedrazamiguez.splittrip.domain.enums.AddOnValueType
import es.pedrazamiguez.splittrip.domain.enums.ExpenseCategory
import es.pedrazamiguez.splittrip.domain.enums.ExpenseSubcategory
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.enums.SplitType
import es.pedrazamiguez.splittrip.domain.exception.ValidationException
import es.pedrazamiguez.splittrip.domain.model.AddOn
import es.pedrazamiguez.splittrip.domain.model.CashTranche
import es.pedrazamiguez.splittrip.domain.model.Contribution
import es.pedrazamiguez.splittrip.domain.model.Expense
import es.pedrazamiguez.splittrip.domain.model.ExpenseSplit
import es.pedrazamiguez.splittrip.domain.model.Subunit
import es.pedrazamiguez.splittrip.domain.service.impl.AddOnCalculationServiceImpl
import es.pedrazamiguez.splittrip.domain.service.impl.ExpenseCalculatorServiceImpl
import es.pedrazamiguez.splittrip.domain.service.impl.ExpenseValidationServiceImpl
import es.pedrazamiguez.splittrip.domain.service.impl.RemainderDistributionServiceImpl
import es.pedrazamiguez.splittrip.domain.service.split.ExpenseSplitCalculatorFactory
import es.pedrazamiguez.splittrip.domain.service.split.impl.SplitPreviewServiceImpl
import es.pedrazamiguez.splittrip.features.expense.presentation.model.AddOnUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.CashTranchePreviewUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.CategoryUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.FundingSourceUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentMethodUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentStatusUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.SplitTypeUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.SubcategoryUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.WithdrawalPoolOptionUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.EntitySplitFlattenDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SubmitEventHandler
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.handler.SubmitResultDelegate
import es.pedrazamiguez.splittrip.features.expense.presentation.viewmodel.state.AddExpenseUiState
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.collections.immutable.persistentListOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class AddExpenseUiMapperTest {

    private lateinit var mapper: AddExpenseUiMapper
    private lateinit var addOnMapper: AddExpenseAddOnUiMapper
    private lateinit var splitMapper: AddExpenseSplitUiMapper
    private lateinit var localeProvider: LocaleProvider
    private lateinit var resourceProvider: ResourceProvider

    // UI Models for test state construction
    private val eurUi = CurrencyUiModel(code = "EUR", displayText = "EUR (€)", decimalDigits = 2)
    private val usdUi = CurrencyUiModel(code = "USD", displayText = "USD ($)", decimalDigits = 2)
    private val jpyUi = CurrencyUiModel(code = "JPY", displayText = "JPY (¥)", decimalDigits = 0)
    private val tndUi = CurrencyUiModel(code = "TND", displayText = "TND (د.ت)", decimalDigits = 3)

    private val cashPaymentMethod = PaymentMethodUiModel(id = "CASH", displayText = "Cash")
    private val creditCardPaymentMethod = PaymentMethodUiModel(id = "CREDIT_CARD", displayText = "Credit Card")
    private val debitCardPaymentMethod = PaymentMethodUiModel(id = "DEBIT_CARD", displayText = "Debit Card")
    private val bankTransferPaymentMethod = PaymentMethodUiModel(id = "BANK_TRANSFER", displayText = "Transfer")

    @BeforeEach
    fun setup() {
        localeProvider = mockk()
        resourceProvider = mockk(relaxed = true)
        every { localeProvider.getCurrentLocale() } returns Locale.US

        val formattingHelper = FormattingHelper(localeProvider)
        val splitPreviewService = SplitPreviewServiceImpl()
        val remainderDistributionService = RemainderDistributionServiceImpl()
        val userUiMapper = mockk<UserUiMapper>(relaxed = true)
        splitMapper = AddExpenseSplitUiMapper(
            localeProvider,
            formattingHelper,
            splitPreviewService,
            EntitySplitFlattenDelegate(splitPreviewService, remainderDistributionService),
            userUiMapper
        )
        addOnMapper = AddExpenseAddOnUiMapper()
        val addExpenseOptionsUiMapper = AddExpenseOptionsUiMapper(resourceProvider, formattingHelper)
        mapper = AddExpenseUiMapper(
            localeProvider,
            resourceProvider,
            splitMapper,
            addOnMapper,
            splitPreviewService,
            addExpenseOptionsUiMapper,
            remainderDistributionService,
            formattingHelper
        )
    }

    @Nested
    inner class MapToDomain {

        @Test
        fun `maps basic expense with same currency`() {
            val state = AddExpenseUiState(
                expenseTitle = "Lunch",
                sourceAmount = "10.50",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals("group-123", expense.groupId)
            assertEquals("Lunch", expense.title)
            assertEquals(1050L, expense.sourceAmount)
            assertEquals("EUR", expense.sourceCurrency)
            assertEquals(1050L, expense.groupAmount)
            assertEquals("EUR", expense.groupCurrency)
            assertEquals(0, BigDecimal.ONE.compareTo(expense.exchangeRate))
            assertEquals(PaymentMethod.CASH, expense.paymentMethod)
        }

        @Test
        fun `maps expense with different currencies and explicit group amount`() {
            val state = AddExpenseUiState(
                expenseTitle = "Dinner",
                sourceAmount = "100.00",
                selectedCurrency = usdUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.086956522",
                calculatedGroupAmount = "92.00",
                selectedPaymentMethod = creditCardPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-456")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(10000L, expense.sourceAmount)
            assertEquals("USD", expense.sourceCurrency)
            assertEquals(9200L, expense.groupAmount)
            assertEquals("EUR", expense.groupCurrency)
            assertEquals(
                0,
                BigDecimal("0.92").compareTo(expense.exchangeRate.setScale(2, java.math.RoundingMode.HALF_UP))
            )
        }

        @Test
        fun `calculates group amount when not explicitly set`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                selectedCurrency = usdUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.086956522",
                calculatedGroupAmount = "",
                selectedPaymentMethod = debitCardPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-789")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(500L, expense.sourceAmount)
            assertEquals(460L, expense.groupAmount)
        }

        @Test
        fun `mapToDomain returns failure when displayExchangeRate is negative`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                selectedCurrency = usdUi,
                groupCurrency = eurUi,
                showExchangeRateSection = true,
                displayExchangeRate = "-1.086",
                calculatedGroupAmount = "4.60",
                selectedPaymentMethod = debitCardPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-789")

            assertTrue(result.isFailure)
        }

        @Test
        fun `mapToDomain returns failure when groupAmount is negative`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                selectedCurrency = usdUi,
                groupCurrency = eurUi,
                showExchangeRateSection = true,
                displayExchangeRate = "1.086",
                calculatedGroupAmount = "-4.60",
                selectedPaymentMethod = debitCardPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-789")

            assertTrue(result.isFailure)
        }

        @Test
        fun `large amount with arithmetic submits without being divided by 1000`() {
            val state = AddExpenseUiState(
                expenseTitle = "Hotel",
                sourceAmount = "10450",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                selectedPaymentMethod = creditCardPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(1045000L, expense.sourceAmount)
            assertEquals(1045000L, expense.groupAmount)
        }

        @Test
        fun `handles European format with comma decimal`() {
            val state = AddExpenseUiState(
                expenseTitle = "Museum",
                sourceAmount = "15,50",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(1550L, expense.sourceAmount)
        }

        @Test
        fun `handles US format with thousand separator`() {
            val state = AddExpenseUiState(
                expenseTitle = "Hotel",
                sourceAmount = "1,250.00",
                selectedCurrency = usdUi,
                groupCurrency = usdUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = creditCardPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(125000L, expense.sourceAmount)
        }

        @Test
        fun `handles European format with thousand separator`() {
            val state = AddExpenseUiState(
                expenseTitle = "Rent",
                sourceAmount = "1.250,00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = bankTransferPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(125000L, expense.sourceAmount)
        }

        @Test
        fun `maps CANCELLED state to domain with refundedAt`() {
            val refundMillis = 1700000000000L
            val state = AddExpenseUiState(
                expenseTitle = "Flight Refund",
                sourceAmount = "150.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                selectedPaymentMethod = creditCardPaymentMethod,
                selectedPaymentStatus = PaymentStatusUiModel(id = "CANCELLED", displayText = "Cancelled / Refunded"),
                refundDateMillis = refundMillis
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PaymentStatus.CANCELLED, expense.paymentStatus)
            val expectedRefundedAt = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(refundMillis),
                ZoneOffset.UTC
            )
            assertEquals(expectedRefundedAt, expense.refundedAt)
        }

        @Test
        fun `maps non-CANCELLED state to domain with null refundedAt`() {
            val state = AddExpenseUiState(
                expenseTitle = "Groceries",
                sourceAmount = "25.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                selectedPaymentMethod = creditCardPaymentMethod,
                selectedPaymentStatus = PaymentStatusUiModel(id = "FINISHED", displayText = "Paid"),
                refundDateMillis = 1700000000000L
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PaymentStatus.FINISHED, expense.paymentStatus)
            assertNull(expense.refundedAt)
        }
    }

    @Nested
    inner class CurrencyDecimalPlaces {

        @Test
        fun `handles JPY with 0 decimal places`() {
            val state = AddExpenseUiState(
                expenseTitle = "Sushi",
                sourceAmount = "1500",
                selectedCurrency = jpyUi,
                groupCurrency = jpyUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(1500L, expense.sourceAmount)
            assertEquals("JPY", expense.sourceCurrency)
        }

        @Test
        fun `handles TND with 3 decimal places`() {
            val state = AddExpenseUiState(
                expenseTitle = "Taxi",
                sourceAmount = "10.500",
                selectedCurrency = tndUi,
                groupCurrency = tndUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(10500L, expense.sourceAmount)
            assertEquals("TND", expense.sourceCurrency)
        }

        @Test
        fun `converts between currencies with different decimal places`() {
            val state = AddExpenseUiState(
                expenseTitle = "Exchange",
                sourceAmount = "1000",
                selectedCurrency = jpyUi,
                groupCurrency = eurUi,
                displayExchangeRate = "149.2537313",
                calculatedGroupAmount = "6.70",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(1000L, expense.sourceAmount)
            assertEquals("JPY", expense.sourceCurrency)
            assertEquals(670L, expense.groupAmount)
            assertEquals("EUR", expense.groupCurrency)
            assertEquals(
                0,
                BigDecimal("0.0067").compareTo(expense.exchangeRate.setScale(4, java.math.RoundingMode.HALF_UP))
            )
        }
    }

    @Nested
    inner class EdgeCases {

        @Test
        fun `handles empty amount as zero`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(0L, expense.sourceAmount)
        }

        @Test
        fun `handles whitespace amount as zero`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "   ",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(0L, expense.sourceAmount)
        }

        @Test
        fun `uses default EUR when currency is null`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "10.00",
                selectedCurrency = null,
                groupCurrency = null,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals("EUR", expense.sourceCurrency)
            assertEquals("EUR", expense.groupCurrency)
            assertEquals(1000L, expense.sourceAmount)
        }

        @Test
        fun `uses default rate of 1 when exchange rate is invalid`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "10.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "invalid",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(0, BigDecimal.ONE.compareTo(expense.exchangeRate))
        }

        @Test
        fun `handles amount with leading and trailing whitespace`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "  25.99  ",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(2599L, expense.sourceAmount)
        }

        @Test
        fun `uses DEBIT_CARD when payment method is null`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "10.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = null
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PaymentMethod.DEBIT_CARD, expense.paymentMethod)
        }

        @Test
        fun `mapToDomain returns failure when showExchangeRateSection is true and display rate is zero`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "10.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                showExchangeRateSection = true,
                displayExchangeRate = "0",
                calculatedGroupAmount = ""
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is ValidationException)
        }
    }

    @Nested
    inner class FormatDueDateForDisplay {

        @Test
        fun `formats UTC millis using US locale`() {
            // 2026-03-16 00:00:00 UTC in millis
            val millis = 1773619200000L

            val result = mapper.formatDueDateForDisplay(millis)

            // US locale MEDIUM format: "Mar 16, 2026"
            assertEquals("Mar 16, 2026", result)
        }

        @Test
        fun `formats UTC millis using Spanish locale`() {
            every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
            // 2026-03-16 00:00:00 UTC in millis
            val millis = 1773619200000L

            val result = mapper.formatDueDateForDisplay(millis)

            // Spanish locale MEDIUM format: "16 mar 2026"
            assertTrue(result.contains("16"))
            assertTrue(result.contains("2026"))
        }
    }

    @Nested
    inner class MapToDomainExtended {

        @Test
        fun `maps category and subcategory from selected UI models`() {
            val subcategoryUiModel = SubcategoryUiModel(
                subcategory = ExpenseSubcategory.TAXI_RIDESHARE,
                name = UiText.DynamicString("Taxi"),
                icon = TablerIcons.Outline.Car
            )
            val state = AddExpenseUiState(
                expenseTitle = "Taxi ride",
                sourceAmount = "15.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedCategory = CategoryUiModel(id = "TRANSPORT", displayText = "Transport"),
                selectedSubcategory = subcategoryUiModel
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertEquals(ExpenseCategory.TRANSPORT, result.getOrThrow().category)
            assertEquals(ExpenseSubcategory.TAXI_RIDESHARE, result.getOrThrow().subcategory)
        }

        @Test
        fun `defaults category to OTHER and subcategory to UNSPECIFIED when null`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "10.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedCategory = null,
                selectedSubcategory = null
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertEquals(ExpenseCategory.OTHER, result.getOrThrow().category)
            assertEquals(ExpenseSubcategory.UNSPECIFIED, result.getOrThrow().subcategory)
        }

        @Test
        fun `maps vendor from state`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                vendor = "Starbucks",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertEquals("Starbucks", result.getOrThrow().vendor)
        }

        @Test
        fun `maps blank vendor to null`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                vendor = "   ",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertNull(result.getOrThrow().vendor)
        }

        @Test
        fun `maps notes from state`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                notes = "Shared with team",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertEquals("Shared with team", result.getOrThrow().notes)
        }

        @Test
        fun `maps blank notes to null`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                notes = "   ",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertNull(result.getOrThrow().notes)
        }

        @Test
        fun `maps empty notes to null`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                notes = "",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertNull(result.getOrThrow().notes)
        }

        @Test
        fun `mapToDomain_trimsExpenseTitleBeforePersistence`() {
            val state = AddExpenseUiState(
                expenseTitle = "Dinner  ",
                sourceAmount = "5.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )
            val result = mapper.mapToDomain(state, "group-123")
            assertTrue(result.isSuccess)
            assertEquals("Dinner", result.getOrThrow().title)
        }

        @Test
        fun `mapToDomain_trimsVendorAndNotes`() {
            val state = AddExpenseUiState(
                expenseTitle = "Dinner",
                sourceAmount = "5.00",
                vendor = "  Prada  ",
                notes = "  Great place  ",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )
            val result = mapper.mapToDomain(state, "group-123")
            assertTrue(result.isSuccess)
            assertEquals("Prada", result.getOrThrow().vendor)
            assertEquals("Great place", result.getOrThrow().notes)
        }

        @Test
        fun `mapToDomain_treatsWhitespaceOnlyVendorAsNull`() {
            val state = AddExpenseUiState(
                expenseTitle = "Dinner",
                sourceAmount = "5.00",
                vendor = "   ",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )
            val result = mapper.mapToDomain(state, "group-123")
            assertTrue(result.isSuccess)
            assertNull(result.getOrThrow().vendor)
        }

        @Test
        fun `mapToDomain_treatsWhitespaceOnlyNotesAsNull`() {
            val state = AddExpenseUiState(
                expenseTitle = "Dinner",
                sourceAmount = "5.00",
                notes = "   ",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod
            )
            val result = mapper.mapToDomain(state, "group-123")
            assertTrue(result.isSuccess)
            assertNull(result.getOrThrow().notes)
        }

        @Test
        fun `maps payment status from selected status UI model`() {
            val state = AddExpenseUiState(
                expenseTitle = "Bill",
                sourceAmount = "100.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedPaymentStatus = PaymentStatusUiModel(id = "SCHEDULED", displayText = "Scheduled")
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertEquals(PaymentStatus.SCHEDULED, result.getOrThrow().paymentStatus)
        }

        @Test
        fun `defaults payment status to FINISHED when null`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "10.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedPaymentStatus = null
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertEquals(PaymentStatus.FINISHED, result.getOrThrow().paymentStatus)
        }

        @Test
        fun `maps due date when status is SCHEDULED and millis present`() {
            // 2026-03-16 00:00:00 UTC
            val millis = 1773619200000L
            val state = AddExpenseUiState(
                expenseTitle = "Rent",
                sourceAmount = "500.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedPaymentStatus = PaymentStatusUiModel(id = "SCHEDULED", displayText = "Scheduled"),
                dueDateMillis = millis
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertNotNull(expense.dueDate)
            assertEquals(2026, expense.dueDate?.year)
            assertEquals(3, expense.dueDate?.monthValue)
            assertEquals(16, expense.dueDate?.dayOfMonth)
        }

        @Test
        fun `due date is null when status is not SCHEDULED`() {
            val state = AddExpenseUiState(
                expenseTitle = "Lunch",
                sourceAmount = "15.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedPaymentStatus = PaymentStatusUiModel(id = "FINISHED", displayText = "Paid"),
                dueDateMillis = 1773619200000L
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertNull(result.getOrThrow().dueDate)
        }

        @Test
        fun `maps receipt attachment from state`() {
            val attachment = es.pedrazamiguez.splittrip.domain.model.ReceiptAttachment(
                localUri = "/data/user/0/receipts/abc.webp",
                mimeType = "image/webp",
                capturedAtMillis = 1716000000000L
            )
            val state = AddExpenseUiState(
                expenseTitle = "Dinner",
                sourceAmount = "80.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                receiptUri = "/data/user/0/receipts/abc.webp",
                receiptAttachment = attachment
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertEquals(attachment, result.getOrThrow().receiptAttachment)
        }

        @Test
        fun `receipt attachment is null when not provided`() {
            val state = AddExpenseUiState(
                expenseTitle = "Dinner",
                sourceAmount = "80.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                receiptUri = null,
                receiptAttachment = null
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            assertNull(result.getOrThrow().receiptAttachment)
        }
    }

    @Nested
    inner class MapAddOnsToDomain {

        @Test
        fun `filters out add-ons with zero resolved amount`() {
            val addOns = listOf(
                AddOnUiModel(
                    id = "a1",
                    type = AddOnType.FEE,
                    resolvedAmountCents = 500,
                    currency = eurUi,
                    paymentMethod = cashPaymentMethod
                ),
                AddOnUiModel(
                    id = "a2",
                    type = AddOnType.TIP,
                    resolvedAmountCents = 0,
                    currency = eurUi,
                    paymentMethod = cashPaymentMethod
                )
            )

            val result = addOnMapper.mapAddOnsToDomain(addOns, "EUR")

            assertEquals(1, result.size)
            assertEquals("a1", result[0].id)
        }

        @Test
        fun `maps all fields correctly for same-currency add-on`() {
            val addOns = listOf(
                AddOnUiModel(
                    id = "fee-1",
                    type = AddOnType.FEE,
                    mode = AddOnMode.ON_TOP,
                    valueType = AddOnValueType.EXACT,
                    resolvedAmountCents = 250,
                    groupAmountCents = 250,
                    currency = eurUi,
                    paymentMethod = PaymentMethodUiModel(
                        id = "DEBIT_CARD",
                        displayText = "Debit Card"
                    ),
                    description = "Bank fee"
                )
            )

            val result = addOnMapper.mapAddOnsToDomain(addOns, "EUR")

            assertEquals(1, result.size)
            val addOn = result[0]
            assertEquals("fee-1", addOn.id)
            assertEquals(AddOnType.FEE, addOn.type)
            assertEquals(AddOnMode.ON_TOP, addOn.mode)
            assertEquals(AddOnValueType.EXACT, addOn.valueType)
            assertEquals(250L, addOn.amountCents)
            assertEquals("EUR", addOn.currency)
            assertEquals(250L, addOn.groupAmountCents)
            assertEquals(PaymentMethod.DEBIT_CARD, addOn.paymentMethod)
            assertEquals("Bank fee", addOn.description)
        }

        @Test
        fun `maps blank description to null`() {
            val addOns = listOf(
                AddOnUiModel(
                    id = "a1",
                    resolvedAmountCents = 100,
                    currency = eurUi,
                    description = ""
                )
            )

            val result = addOnMapper.mapAddOnsToDomain(addOns, "EUR")

            assertNull(result[0].description)
        }

        @Test
        fun `defaults payment method to OTHER when null`() {
            val addOns = listOf(
                AddOnUiModel(
                    id = "a1",
                    resolvedAmountCents = 100,
                    currency = eurUi,
                    paymentMethod = null
                )
            )

            val result = addOnMapper.mapAddOnsToDomain(addOns, "EUR")

            assertEquals(PaymentMethod.OTHER, result[0].paymentMethod)
        }

        @Test
        fun `computes exchange rate from per-add-on display rate`() {
            val addOns = listOf(
                AddOnUiModel(
                    id = "a1",
                    type = AddOnType.FEE,
                    resolvedAmountCents = 1100,
                    groupAmountCents = 1000,
                    currency = usdUi,
                    paymentMethod = cashPaymentMethod,
                    displayExchangeRate = "1.1" // Per-add-on rate: 1 EUR = 1.1 USD
                )
            )

            val result = addOnMapper.mapAddOnsToDomain(addOns, "EUR")

            val rate = result[0].exchangeRate
            // Internal rate = 1/1.1 ≈ 0.909091
            assertEquals(
                0,
                BigDecimal("0.909091").compareTo(
                    rate.setScale(DomainConstants.RATE_PRECISION, java.math.RoundingMode.HALF_UP)
                )
            )
        }

        @Test
        fun `returns empty list for empty input`() {
            val result = addOnMapper.mapAddOnsToDomain(emptyList<AddOnUiModel>(), "EUR")
            assertTrue(result.isEmpty())
        }
    }

    @Nested
    inner class MapToDomainWithAddOns {

        @Test
        fun `includes add-ons in mapped expense`() {
            val addOn = AddOnUiModel(
                id = "addon-1",
                type = AddOnType.TIP,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.PERCENTAGE,
                amountInput = "10",
                resolvedAmountCents = 1000,
                groupAmountCents = 1000,
                currency = eurUi,
                paymentMethod = cashPaymentMethod,
                description = "Restaurant tip"
            )

            val state = AddExpenseUiState(
                expenseTitle = "Dinner",
                sourceAmount = "100.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                addOns = kotlinx.collections.immutable.persistentListOf(addOn)
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(1, expense.addOns.size)
            assertEquals("addon-1", expense.addOns[0].id)
            assertEquals(AddOnType.TIP, expense.addOns[0].type)
            assertEquals(AddOnMode.ON_TOP, expense.addOns[0].mode)
            assertEquals(AddOnValueType.PERCENTAGE, expense.addOns[0].valueType)
            assertEquals(1000L, expense.addOns[0].amountCents)
            assertEquals("Restaurant tip", expense.addOns[0].description)
        }

        @Test
        fun `excludes add-ons with zero resolved amount from expense`() {
            val unresolved = AddOnUiModel(
                id = "addon-u",
                resolvedAmountCents = 0,
                currency = eurUi
            )
            val resolved = AddOnUiModel(
                id = "addon-r",
                resolvedAmountCents = 500,
                groupAmountCents = 500,
                currency = eurUi
            )

            val state = AddExpenseUiState(
                expenseTitle = "Lunch",
                sourceAmount = "50.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                addOns = kotlinx.collections.immutable.persistentListOf(
                    unresolved,
                    resolved
                )
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(1, expense.addOns.size)
            assertEquals("addon-r", expense.addOns[0].id)
        }
    }

    @Nested
    inner class MapPayerTypeAndPayerId {

        @Test
        fun `defaults to GROUP payerType when no funding source selected`() {
            val state = AddExpenseUiState(
                expenseTitle = "Lunch",
                sourceAmount = "10.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedFundingSource = null
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PayerType.GROUP, expense.payerType)
            assertNull(expense.payerId)
        }

        @Test
        fun `maps GROUP funding source to GROUP payerType with null payerId`() {
            val state = AddExpenseUiState(
                expenseTitle = "Dinner",
                sourceAmount = "25.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedFundingSource = FundingSourceUiModel(id = "GROUP", displayText = "Group Pocket"),
                currentUserId = "user-42"
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PayerType.GROUP, expense.payerType)
            assertNull(expense.payerId)
        }

        @Test
        fun `maps USER funding source to USER payerType with currentUserId as payerId`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedFundingSource = FundingSourceUiModel(id = "USER", displayText = "Your Money"),
                currentUserId = "user-42"
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PayerType.USER, expense.payerType)
            assertEquals("user-42", expense.payerId)
        }

        @Test
        fun `maps USER funding source with null currentUserId to null payerId`() {
            val state = AddExpenseUiState(
                expenseTitle = "Taxi",
                sourceAmount = "15.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedFundingSource = FundingSourceUiModel(id = "USER", displayText = "Your Money"),
                currentUserId = null
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PayerType.USER, expense.payerType)
            assertNull(expense.payerId)
        }

        @Test
        fun `falls back to GROUP for unknown funding source id`() {
            val state = AddExpenseUiState(
                expenseTitle = "Test",
                sourceAmount = "10.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedFundingSource = FundingSourceUiModel(id = "UNKNOWN", displayText = "???"),
                currentUserId = "user-42"
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PayerType.GROUP, expense.payerType)
            assertNull(expense.payerId)
        }

        @Test
        fun `maps USER funding source with selectedPayerMemberId to that member as payerId`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedFundingSource = FundingSourceUiModel(id = "USER", displayText = "Personal Money"),
                currentUserId = "user-1",
                selectedPayerMemberId = "user-2"
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PayerType.USER, expense.payerType)
            assertEquals("user-2", expense.payerId)
        }

        @Test
        fun `maps USER funding source falling back to currentUserId when selectedPayerMemberId is null`() {
            val state = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedFundingSource = FundingSourceUiModel(id = "USER", displayText = "Personal Money"),
                currentUserId = "user-1",
                selectedPayerMemberId = null
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PayerType.USER, expense.payerType)
            assertEquals("user-1", expense.payerId)
        }

        @Test
        fun `maps GROUP funding source to null payerId even when selectedPayerMemberId is set`() {
            val state = AddExpenseUiState(
                expenseTitle = "Dinner",
                sourceAmount = "25.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                calculatedGroupAmount = "",
                selectedPaymentMethod = cashPaymentMethod,
                selectedFundingSource = FundingSourceUiModel(id = "GROUP", displayText = "Group Pocket"),
                currentUserId = "user-1",
                selectedPayerMemberId = "user-2"
            )

            val result = mapper.mapToDomain(state, "group-123")

            assertTrue(result.isSuccess)
            val expense = result.getOrThrow()
            assertEquals(PayerType.GROUP, expense.payerType)
            assertNull(expense.payerId)
        }
    }

    // ── Lookup state for mapExpenseToState tests ───────────────────────────

    private val cashStatus = PaymentStatusUiModel(id = "FINISHED", displayText = "Paid")
    private val scheduledStatus = PaymentStatusUiModel(id = "SCHEDULED", displayText = "Scheduled")
    private val splitTypeEqual = SplitTypeUiModel(id = "EQUAL", displayText = "Equal")
    private val groupFundingSource = FundingSourceUiModel(id = "GROUP", displayText = "Group Pocket")
    private val travelCategory = CategoryUiModel(id = "TRANSPORT", displayText = "Transport")
    private val foodCategory = CategoryUiModel(id = "FOOD", displayText = "Food")

    /** Builds a state that contains all the look-up lists [mapExpenseToState] needs to resolve. */
    private fun baseEditState() = AddExpenseUiState(
        groupCurrency = eurUi,
        availableCurrencies = persistentListOf(eurUi, usdUi),
        paymentMethods = persistentListOf(cashPaymentMethod, creditCardPaymentMethod),
        availablePaymentStatuses = persistentListOf(cashStatus, scheduledStatus),
        availableSplitTypes = persistentListOf(splitTypeEqual),
        availableCategories = persistentListOf(travelCategory, foodCategory),
        fundingSources = persistentListOf(groupFundingSource)
    )

    private fun createSubmitHandler(): SubmitEventHandler = SubmitEventHandler(
        expenseValidationService = ExpenseValidationServiceImpl(
            ExpenseSplitCalculatorFactory(ExpenseCalculatorServiceImpl())
        ),
        addOnCalculationService = AddOnCalculationServiceImpl(),
        expenseCalculatorService = ExpenseCalculatorServiceImpl(),
        remainderDistributionService = RemainderDistributionServiceImpl(),
        addExpenseUiMapper = mapper,
        submitResultDelegate = mockk<SubmitResultDelegate>(relaxed = true),
        telemetryTracker = mockk<TelemetryTracker>(relaxed = true)
    )

    @Nested
    inner class MapExpenseToState {

        @Test
        fun `maps basic same-currency expense to UI state`() {
            val expense = Expense(
                id = "exp-1",
                groupId = "group-1",
                title = "Taxi",
                sourceAmount = 1500L,
                sourceCurrency = "EUR",
                groupAmount = 1500L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                category = ExpenseCategory.TRANSPORT,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals("Taxi", result.expenseTitle)
            assertEquals("15", result.sourceAmount)
            assertEquals("EUR", result.selectedCurrency?.code)
            assertEquals(PaymentMethod.CASH.name, result.selectedPaymentMethod?.id)
            assertEquals(PaymentStatus.FINISHED.name, result.selectedPaymentStatus?.id)
            assertEquals(ExpenseCategory.TRANSPORT.name, result.selectedCategory?.id)
            assertFalse(result.showExchangeRateSection)
            assertNull(result.receiptAttachment)
            assertFalse(result.isAiModeActive)
        }

        @Test
        fun `maps CANCELLED expense to state with refundDateMillis and formattedRefundDate`() {
            val refundedTime = LocalDateTime.of(2026, 5, 20, 11, 0, 0)
            val expectedMillis = refundedTime.toInstant(ZoneOffset.UTC).toEpochMilli()
            val expense = Expense(
                id = "exp-cancelled",
                groupId = "group-1",
                title = "Concert Ticket",
                sourceAmount = 5000L,
                sourceCurrency = "EUR",
                groupAmount = 5000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.CANCELLED,
                refundedAt = refundedTime,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertTrue(result.showRefundDateSection)
            assertEquals(expectedMillis, result.refundDateMillis)
            assertTrue(result.formattedRefundDate.isNotBlank())
        }

        @Test
        fun `maps cash expense and filters out SCHEDULED from availablePaymentStatuses`() {
            val expense = Expense(
                id = "exp-cash",
                groupId = "group-1",
                title = "Coffee",
                sourceAmount = 350L,
                sourceCurrency = "EUR",
                groupAmount = 350L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                category = ExpenseCategory.FOOD,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            val statusIds = result.availablePaymentStatuses.map { it.id }
            assertTrue("FINISHED" in statusIds)
            assertTrue("REFUNDABLE" in statusIds)
            assertTrue("SCHEDULED" !in statusIds)
        }

        @Test
        fun `maps cross-currency expense and sets exchange rate display`() {
            val expense = Expense(
                id = "exp-2",
                groupId = "group-1",
                title = "Hotel",
                sourceAmount = 30000L,
                sourceCurrency = "USD",
                groupAmount = 27500L,
                groupCurrency = "EUR",
                // internalRate USD→EUR = 1/1.09 ≈ 0.9174; displayRate stored as inverse = 1.09
                exchangeRate = BigDecimal("0.917431"),
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals("Hotel", result.expenseTitle)
            assertEquals("USD", result.selectedCurrency?.code)
            assertTrue(result.showExchangeRateSection)
            assertTrue(result.displayExchangeRate.isNotBlank())
        }

        @Test
        fun `maps expense with SCHEDULED status and due date`() {
            val dueDateTime = LocalDateTime.of(2026, 12, 31, 0, 0)
            val expense = Expense(
                id = "exp-3",
                groupId = "group-1",
                title = "Subscription",
                sourceAmount = 999L,
                sourceCurrency = "EUR",
                groupAmount = 999L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.SCHEDULED,
                dueDate = dueDateTime,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals(PaymentStatus.SCHEDULED.name, result.selectedPaymentStatus?.id)
            assertNotNull(result.dueDateMillis)
            assertTrue(result.formattedDueDate.isNotBlank())
            assertTrue(result.showDueDateSection)
        }

        @Test
        fun `null due date for FINISHED expense leaves dueDate fields empty`() {
            val expense = Expense(
                id = "exp-4",
                groupId = "group-1",
                title = "Coffee",
                sourceAmount = 350L,
                sourceCurrency = "EUR",
                groupAmount = 350L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertNull(result.dueDateMillis)
            assertTrue(result.formattedDueDate.isEmpty())
            assertFalse(result.showDueDateSection)
        }

        @Test
        fun `contribution scope and subunitId are applied from contribution`() {
            val expense = Expense(
                id = "exp-5",
                groupId = "group-1",
                title = "Tour",
                sourceAmount = 5000L,
                sourceCurrency = "EUR",
                groupAmount = 5000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )
            val contribution = Contribution(
                contributionScope = PayerType.SUBUNIT,
                subunitId = "subunit-42"
            )

            val result = mapper.mapExpenseToState(
                expense,
                contribution,
                baseEditState(),
                emptyMap(),
                emptyList()
            )

            assertEquals(PayerType.SUBUNIT, result.contributionScope)
            assertEquals("subunit-42", result.selectedContributionSubunitId)
        }

        @Test
        fun `null contribution defaults scope to USER`() {
            val expense = Expense(
                id = "exp-6",
                groupId = "group-1",
                title = "Lunch",
                sourceAmount = 1200L,
                sourceCurrency = "EUR",
                groupAmount = 1200L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals(PayerType.USER, result.contributionScope)
            assertNull(result.selectedContributionSubunitId)
        }

        @Test
        fun `maps add-ons from expense to state`() {
            val addOn = AddOn(
                id = "addon-1",
                type = AddOnType.TIP,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.EXACT,
                amountCents = 500L,
                currency = "EUR",
                groupAmountCents = 500L,
                paymentMethod = PaymentMethod.CASH
            )
            val expense = Expense(
                id = "exp-7",
                groupId = "group-1",
                title = "Restaurant",
                sourceAmount = 5000L,
                sourceCurrency = "EUR",
                groupAmount = 5500L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(addOn),
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals(1, result.addOns.size)
            assertEquals("addon-1", result.addOns[0].id)
            assertEquals(AddOnType.TIP, result.addOns[0].type)
        }

        @Test
        fun `expense with zero exchange rate uses 1 dot 0 as display rate`() {
            val expense = Expense(
                id = "exp-8",
                groupId = "group-1",
                title = "Airport",
                sourceAmount = 2000L,
                sourceCurrency = "USD",
                groupAmount = 2000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ZERO,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals("1.0", result.displayExchangeRate)
        }

        @Test
        fun `maps vendor and notes when present`() {
            val expense = Expense(
                id = "exp-9",
                groupId = "group-1",
                title = "Supermarket",
                sourceAmount = 3000L,
                sourceCurrency = "EUR",
                groupAmount = 3000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                vendor = "Lidl",
                notes = "Weekly groceries",
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals("Lidl", result.vendor)
            assertEquals("Weekly groceries", result.notes)
        }

        @Test
        fun `null vendor and notes map to empty strings`() {
            val expense = Expense(
                id = "exp-10",
                groupId = "group-1",
                title = "Bus",
                sourceAmount = 200L,
                sourceCurrency = "EUR",
                groupAmount = 200L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                vendor = null,
                notes = null,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals("", result.vendor)
            assertEquals("", result.notes)
        }

        @Test
        fun `maps splits with currency symbol on initial edit state for member splits`() {
            val splits = listOf(
                ExpenseSplit(userId = "user-1", amountCents = 1000L),
                ExpenseSplit(userId = "user-2", amountCents = 1000L)
            )
            val expense = Expense(
                id = "exp-splits",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 2000L,
                sourceCurrency = "EUR",
                groupAmount = 2000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL,
                splits = splits
            )
            val state = baseEditState().copy(memberIds = persistentListOf("user-1", "user-2"))

            val result = mapper.mapExpenseToState(expense, null, state, emptyMap(), emptyList())

            assertEquals("€10.00", result.splits[0].formattedAmount)
            assertEquals("10.00", result.splits[0].amountInput)
        }

        @Test
        fun `maps subunit entity splits with currency symbol on initial edit state`() {
            val subunit = Subunit(
                id = "sub-1",
                groupId = "group-1",
                name = "Couple",
                memberIds = listOf("user-1", "user-2")
            )
            val splits = listOf(
                ExpenseSplit(userId = "user-1", amountCents = 1500L, subunitId = "sub-1"),
                ExpenseSplit(userId = "user-2", amountCents = 1500L, subunitId = "sub-1")
            )
            val expense = Expense(
                id = "exp-subunit-splits",
                groupId = "group-1",
                title = "Hotel",
                sourceAmount = 3000L,
                sourceCurrency = "USD",
                groupAmount = 3000L,
                groupCurrency = "USD",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL,
                splits = splits
            )
            val state = baseEditState().copy(
                memberIds = persistentListOf("user-1", "user-2"),
                availableCurrencies = persistentListOf(eurUi, usdUi)
            )

            val result = mapper.mapExpenseToState(expense, null, state, emptyMap(), listOf(subunit))

            assertEquals(1, result.entitySplits.size)
            assertEquals("$30.00", result.entitySplits[0].formattedAmount)
            assertEquals(2, result.entitySplits[0].entityMembers.size)
            assertEquals("$15.00", result.entitySplits[0].entityMembers[0].formattedAmount)
            assertEquals("15.00", result.entitySplits[0].entityMembers[0].amountInput)
        }

        @Test
        fun `mapExpenseToState restores pre-discount sourceAmount and groupAmount for ON_TOP exact discount`() {
            val discount = AddOn(
                id = "discount-1",
                type = AddOnType.DISCOUNT,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.EXACT,
                amountCents = 2000L,
                currency = "EUR",
                groupAmountCents = 0L,
                exchangeRate = BigDecimal.ONE
            )
            val expense = Expense(
                id = "exp-1",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 8000L,
                sourceCurrency = "EUR",
                groupAmount = 8000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(discount),
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals("100", result.sourceAmount)
            assertEquals("100", result.calculatedGroupAmount)
            assertEquals(1, result.addOns.size)
            assertEquals(2000L, result.addOns[0].groupAmountCents)
            assertEquals("20", result.addOns[0].amountInput)
            assertEquals("20.00", result.addOns[0].calculatedGroupAmount)
        }

        @Test
        fun `mapExpenseToState restores pre-discount amount and input for ON_TOP percentage discount`() {
            val discount = AddOn(
                id = "discount-pct",
                type = AddOnType.DISCOUNT,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.PERCENTAGE,
                amountCents = 1000L,
                currency = "EUR",
                groupAmountCents = 0L,
                exchangeRate = BigDecimal.ONE
            )
            val expense = Expense(
                id = "exp-2",
                groupId = "group-1",
                title = "Shopping",
                sourceAmount = 9000L,
                sourceCurrency = "EUR",
                groupAmount = 9000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(discount),
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals("100", result.sourceAmount)
            assertEquals("100", result.calculatedGroupAmount)
            assertEquals(1, result.addOns.size)
            assertEquals("10", result.addOns[0].amountInput)
            assertEquals(1000L, result.addOns[0].groupAmountCents)
            assertEquals("10.00", result.addOns[0].calculatedGroupAmount)
        }

        @Test
        fun `mapExpenseToState restores pre-discount state for cross-currency ON_TOP discount`() {
            val thbUi = CurrencyUiModel(code = "THB", displayText = "THB (฿)", decimalDigits = 2)
            val discount = AddOn(
                id = "discount-foreign",
                type = AddOnType.DISCOUNT,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.EXACT,
                amountCents = 20000L,
                currency = "THB",
                exchangeRate = BigDecimal("0.025"),
                groupAmountCents = 0L
            )
            val expense = Expense(
                id = "exp-thb",
                groupId = "group-1",
                title = "Bangkok Tour",
                sourceAmount = 80000L,
                sourceCurrency = "THB",
                groupAmount = 2000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal("0.025"),
                addOns = listOf(discount),
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )
            val state = baseEditState().copy(
                availableCurrencies = persistentListOf(eurUi, usdUi, thbUi)
            )

            val result = mapper.mapExpenseToState(expense, null, state, emptyMap(), emptyList())

            assertEquals("1000", result.sourceAmount)
            assertEquals("25", result.calculatedGroupAmount)
            assertEquals(500L, result.addOns[0].groupAmountCents)
        }

        @Test
        fun `mapExpenseToState rescales splits back to pre-discount sourceAmount`() {
            val discount = AddOn(
                id = "discount-1",
                type = AddOnType.DISCOUNT,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.EXACT,
                amountCents = 2000L,
                currency = "EUR",
                groupAmountCents = 0L,
                exchangeRate = BigDecimal.ONE
            )
            val splits = listOf(
                ExpenseSplit(userId = "user-1", amountCents = 4000L),
                ExpenseSplit(userId = "user-2", amountCents = 4000L)
            )
            val expense = Expense(
                id = "exp-1",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 8000L,
                sourceCurrency = "EUR",
                groupAmount = 8000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(discount),
                splits = splits,
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )
            val state = baseEditState().copy(
                memberIds = persistentListOf("user-1", "user-2")
            )

            val result = mapper.mapExpenseToState(expense, null, state, emptyMap(), emptyList())

            assertEquals(2, result.splits.size)
            assertEquals(5000L, result.splits[0].amountCents)
            assertEquals(5000L, result.splits[1].amountCents)
        }

        private fun createInitialExpenseWithOnTopDiscount(): Expense {
            val discount = AddOn(
                id = "discount-1",
                type = AddOnType.DISCOUNT,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.EXACT,
                amountCents = 2000L,
                currency = "EUR",
                groupAmountCents = 2000L,
                exchangeRate = BigDecimal.ONE
            )
            return Expense(
                id = "exp-1",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 10000L,
                sourceCurrency = "EUR",
                groupAmount = 10000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(discount),
                splits = listOf(
                    ExpenseSplit(userId = "user-1", amountCents = 5000L),
                    ExpenseSplit(userId = "user-2", amountCents = 5000L)
                ),
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )
        }

        @Test
        fun `mapExpenseToState is idempotent when re-submitting with SubmitEventHandler`() {
            val submitHandler = createSubmitHandler()
            val initialExpense = createInitialExpenseWithOnTopDiscount()

            // Step 2: First submit (bakes discount into sourceAmount/groupAmount and zeroes addOn.groupAmountCents)
            val savedExpense = submitHandler.adjustForOnTopDiscounts(initialExpense)
            assertEquals(8000L, savedExpense.sourceAmount)
            assertEquals(8000L, savedExpense.groupAmount)
            assertEquals(0L, savedExpense.addOns.first().groupAmountCents)
            assertEquals(4000L, savedExpense.splits[0].amountCents)
            assertEquals(4000L, savedExpense.splits[1].amountCents)

            // Step 3: Open in edit mode (mapExpenseToState reverses baking)
            val editState = mapper.mapExpenseToState(
                expense = savedExpense,
                contribution = null,
                currentState = baseEditState().copy(memberIds = persistentListOf("user-1", "user-2")),
                memberProfiles = emptyMap(),
                subunits = emptyList()
            )
            assertEquals("100", editState.sourceAmount)
            assertEquals("100", editState.calculatedGroupAmount)
            assertEquals(2000L, editState.addOns.first().groupAmountCents)
            assertEquals(5000L, editState.splits[0].amountCents)
            assertEquals(5000L, editState.splits[1].amountCents)

            // Step 4: Map back to domain from edit state
            val remappedExpenseResult = mapper.mapToDomain(editState, "group-1")
            assertTrue(remappedExpenseResult.isSuccess)
            val remappedExpense = remappedExpenseResult.getOrThrow()
            assertEquals(10000L, remappedExpense.sourceAmount)
            assertEquals(10000L, remappedExpense.groupAmount)
            assertEquals(2000L, remappedExpense.addOns.first().groupAmountCents)

            // Step 5: Second submit (re-applies adjustForOnTopDiscounts)
            val reSavedExpense = submitHandler.adjustForOnTopDiscounts(remappedExpense)

            // Verify idempotency: saved amounts match original saved amounts without double subtraction
            assertEquals(savedExpense.sourceAmount, reSavedExpense.sourceAmount)
            assertEquals(savedExpense.groupAmount, reSavedExpense.groupAmount)
            assertEquals(savedExpense.addOns.first().groupAmountCents, reSavedExpense.addOns.first().groupAmountCents)
            assertEquals(savedExpense.splits[0].amountCents, reSavedExpense.splits[0].amountCents)
            assertEquals(savedExpense.splits[1].amountCents, reSavedExpense.splits[1].amountCents)
        }
    }

    @Nested
    inner class MapExpenseToStatePayerAttribution {

        @Test
        fun `mapExpenseToState restores selectedPayerMemberId and filters subunits for payer`() {
            val sub1 = Subunit(id = "sub-1", groupId = "group-1", name = "Alice Sub", memberIds = listOf("user-1"))
            val sub2 = Subunit(id = "sub-2", groupId = "group-1", name = "Bob Sub", memberIds = listOf("user-2"))
            val expense = Expense(
                id = "exp-payer",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 2000L,
                sourceCurrency = "EUR",
                groupAmount = 2000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL,
                payerType = PayerType.USER,
                payerId = "user-2"
            )
            val state = baseEditState().copy(currentUserId = "user-1")

            val result = mapper.mapExpenseToState(expense, null, state, emptyMap(), listOf(sub1, sub2))

            assertEquals("user-2", result.selectedPayerMemberId)
            assertEquals(
                listOf(SubunitOptionUiModel(id = "sub-2", name = "Bob Sub")),
                result.contributionSubunitOptions
            )
        }

        @Test
        fun `mapExpenseToState falls back to paired contribution userId when expense payerId is null`() {
            val expense = Expense(
                id = "exp-contrib-payer",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 2000L,
                sourceCurrency = "EUR",
                groupAmount = 2000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL,
                payerType = PayerType.USER,
                payerId = null
            )
            val contribution = Contribution(userId = "user-2", contributionScope = PayerType.USER)
            val state = baseEditState().copy(currentUserId = "user-1")

            val result = mapper.mapExpenseToState(expense, contribution, state, emptyMap(), emptyList())

            assertEquals("user-2", result.selectedPayerMemberId)
        }

        @Test
        fun `mapExpenseToState defaults selectedPayerMemberId to currentUserId for GROUP expenses`() {
            val expense = Expense(
                id = "exp-group-payer",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 2000L,
                sourceCurrency = "EUR",
                groupAmount = 2000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL,
                payerType = PayerType.GROUP,
                payerId = null
            )
            val state = baseEditState().copy(currentUserId = "user-1")

            val result = mapper.mapExpenseToState(expense, null, state, emptyMap(), emptyList())

            assertEquals("user-1", result.selectedPayerMemberId)
        }
    }

    @Nested
    inner class MapExpenseToStateResetAndValidity {

        private fun poisonedEditState(): AddExpenseUiState {
            val poolUi = WithdrawalPoolOptionUiModel(
                scope = PayerType.GROUP,
                ownerId = null,
                displayLabel = "Group cash"
            )
            val tranchePreviewUi = CashTranchePreviewUiModel(
                withdrawalLabel = "ATM — Jan 10",
                formattedAmountConsumed = "50 USD",
                formattedRemainingAfter = "50 USD",
                formattedRate = "1.1"
            )
            return baseEditState().copy(
                isTitleValid = false,
                isAmountValid = false,
                isExchangeRateValid = false,
                isGroupAmountValid = false,
                isDueDateValid = false,
                isNoCashAvailable = true,
                isInsufficientCash = true,
                isLoadingRate = true,
                availableWithdrawalPools = persistentListOf(poolUi),
                selectedWithdrawalPool = poolUi,
                cashTranchePreviews = persistentListOf(tranchePreviewUi),
                error = UiText.DynamicString("old error"),
                splitError = UiText.DynamicString("old split error"),
                addOnError = UiText.DynamicString("old addon error"),
                preCashExchangeRate = "35.0"
            )
        }

        @Test
        fun `resets poisoned validity, loading, error, and cash-pool flags for foreign non-CASH expense`() {
            every { resourceProvider.getString(any(), any(), any()) } returns "1 EUR = ? USD"
            val expense = Expense(
                id = "exp-foreign",
                groupId = "group-1",
                title = "Hotel",
                sourceAmount = 11000L,
                sourceCurrency = "USD",
                groupAmount = 10000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal("0.909091"),
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, poisonedEditState(), emptyMap(), emptyList())

            assertTrue(result.isTitleValid)
            assertTrue(result.isAmountValid)
            assertTrue(result.isExchangeRateValid)
            assertTrue(result.isGroupAmountValid)
            assertTrue(result.isDueDateValid)
            assertFalse(result.isNoCashAvailable)
            assertFalse(result.isInsufficientCash)
            assertFalse(result.isLoadingRate)
            assertTrue(result.availableWithdrawalPools.isEmpty())
            assertNull(result.selectedWithdrawalPool)
            assertTrue(result.cashTranchePreviews.isEmpty())
            assertNull(result.preCashExchangeRate)
            assertNull(result.error)
            assertNull(result.splitError)
            assertNull(result.addOnError)
            assertTrue(result.isFormValid)
            assertTrue(result.exchangeRateLabel.isNotBlank())
        }

        @Test
        fun `derives isDueDateValid = false when mapping a SCHEDULED expense without dueDate`() {
            val expense = Expense(
                id = "exp-scheduled",
                groupId = "group-1",
                title = "Flight",
                sourceAmount = 20000L,
                sourceCurrency = "EUR",
                groupAmount = 20000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.SCHEDULED,
                dueDate = null,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertFalse(result.isDueDateValid)
            assertFalse(result.isFormValid)
        }

        @Test
        fun `copies expense cashTranches into originalCashTranches`() {
            val tranches = listOf(CashTranche(withdrawalId = "w-1", amountConsumed = 5000L))
            val expense = Expense(
                id = "exp-cash-tranches",
                groupId = "group-1",
                title = "Street Food",
                sourceAmount = 5000L,
                sourceCurrency = "EUR",
                groupAmount = 5000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED,
                cashTranches = tranches,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals(persistentListOf(CashTranche("w-1", 5000L)), result.originalCashTranches)
        }
    }

    @Nested
    inner class MapExpenseToStateIdempotency {

        @Test
        fun `mapExpenseToState restores pre-extraction sourceAmount and groupAmount for INCLUDED exact fee`() {
            val includedFee = AddOn(
                id = "fee-1",
                type = AddOnType.FEE,
                mode = AddOnMode.INCLUDED,
                valueType = AddOnValueType.EXACT,
                amountCents = 1000L,
                currency = "EUR",
                groupAmountCents = 1000L,
                exchangeRate = BigDecimal.ONE
            )
            val expense = Expense(
                id = "exp-inc-1",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 9000L,
                sourceCurrency = "EUR",
                groupAmount = 9000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(includedFee),
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals("100", result.sourceAmount)
            assertEquals("100", result.calculatedGroupAmount)
        }

        @Test
        fun `mapExpenseToState restores pre-extraction amounts and percentage input for INCLUDED percentage fee`() {
            val cnyUi = CurrencyUiModel(code = "CNY", displayText = "CNY (¥)", decimalDigits = 2)
            val alipayFee = AddOn(
                id = "fee-alipay",
                type = AddOnType.FEE,
                mode = AddOnMode.INCLUDED,
                valueType = AddOnValueType.PERCENTAGE,
                amountCents = 2853L,
                currency = "CNY",
                groupAmountCents = 382L,
                exchangeRate = BigDecimal("0.1338941465")
            )
            val expense = Expense(
                id = "exp-cny",
                groupId = "group-1",
                title = "Hotel",
                sourceAmount = 95100L,
                sourceCurrency = "CNY",
                groupAmount = 12718L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal("0.1337329127"),
                addOns = listOf(alipayFee),
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )
            val state = baseEditState().copy(
                availableCurrencies = persistentListOf(eurUi, usdUi, cnyUi)
            )

            val result = mapper.mapExpenseToState(expense, null, state, emptyMap(), emptyList())

            assertEquals("979.53", result.sourceAmount)
            assertEquals(1, result.addOns.size)
            assertEquals("3", result.addOns[0].amountInput)
        }

        @Test
        fun `mapExpenseToState rescales splits to reconstructed entered amount for INCLUDED add-on`() {
            val cnyUi = CurrencyUiModel(code = "CNY", displayText = "CNY (¥)", decimalDigits = 2)
            val alipayFee = AddOn(
                id = "fee-alipay",
                type = AddOnType.FEE,
                mode = AddOnMode.INCLUDED,
                valueType = AddOnValueType.PERCENTAGE,
                amountCents = 2853L,
                currency = "CNY",
                groupAmountCents = 382L,
                exchangeRate = BigDecimal("0.1338941465")
            )
            val splits = listOf(
                ExpenseSplit(userId = "user-1", amountCents = 47550L),
                ExpenseSplit(userId = "user-2", amountCents = 47550L)
            )
            val expense = Expense(
                id = "exp-cny-splits",
                groupId = "group-1",
                title = "Hotel",
                sourceAmount = 95100L,
                sourceCurrency = "CNY",
                groupAmount = 12718L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal("0.1337329127"),
                addOns = listOf(alipayFee),
                splits = splits,
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )
            val state = baseEditState().copy(
                memberIds = persistentListOf("user-1", "user-2"),
                availableCurrencies = persistentListOf(eurUi, usdUi, cnyUi)
            )

            val result = mapper.mapExpenseToState(expense, null, state, emptyMap(), emptyList())

            assertEquals(2, result.splits.size)
            assertEquals(48977L, result.splits[0].amountCents)
            assertEquals(48976L, result.splits[1].amountCents)
        }

        @Test
        fun `mapExpenseToState restores state correctly for mixed INCLUDED fee and ON_TOP discount`() {
            val includedFee = AddOn(
                id = "fee-inc",
                type = AddOnType.FEE,
                mode = AddOnMode.INCLUDED,
                valueType = AddOnValueType.EXACT,
                amountCents = 1000L,
                currency = "EUR",
                groupAmountCents = 1000L,
                exchangeRate = BigDecimal.ONE
            )
            val onTopDiscount = AddOn(
                id = "disc-ontop",
                type = AddOnType.DISCOUNT,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.EXACT,
                amountCents = 2000L,
                currency = "EUR",
                groupAmountCents = 0L,
                exchangeRate = BigDecimal.ONE
            )
            val expense = Expense(
                id = "exp-mixed",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 7000L,
                sourceCurrency = "EUR",
                groupAmount = 7000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(includedFee, onTopDiscount),
                splits = listOf(
                    ExpenseSplit(userId = "user-1", amountCents = 3500L),
                    ExpenseSplit(userId = "user-2", amountCents = 3500L)
                ),
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED,
                splitType = SplitType.EQUAL
            )
            val state = baseEditState().copy(
                memberIds = persistentListOf("user-1", "user-2")
            )

            val result = mapper.mapExpenseToState(expense, null, state, emptyMap(), emptyList())

            assertEquals("100", result.sourceAmount)
            assertEquals("100", result.calculatedGroupAmount)
            assertEquals(2, result.splits.size)
            assertEquals(5000L, result.splits[0].amountCents)
            assertEquals(5000L, result.splits[1].amountCents)
        }

        private fun createInitialExpenseWithIncludedAddOn(alipayFee: AddOn): Expense = Expense(
            id = "exp-cny",
            groupId = "group-1",
            title = "3 noches Chengdu",
            sourceAmount = 97956L,
            sourceCurrency = "CNY",
            groupAmount = 13100L,
            groupCurrency = "EUR",
            exchangeRate = BigDecimal("0.1337376"),
            addOns = listOf(alipayFee),
            splits = listOf(
                ExpenseSplit(userId = "user-1", amountCents = 48978L),
                ExpenseSplit(userId = "user-2", amountCents = 48978L)
            ),
            paymentMethod = PaymentMethod.CREDIT_CARD,
            paymentStatus = PaymentStatus.FINISHED,
            splitType = SplitType.EQUAL
        )

        @Test
        fun `mapExpenseToState is idempotent when re-submitting INCLUDED add-ons through SubmitEventHandler`() {
            val submitHandler = createSubmitHandler()
            val cnyUi = CurrencyUiModel(code = "CNY", displayText = "CNY (¥)", decimalDigits = 2)
            val alipayFee = AddOn(
                id = "fee-alipay",
                type = AddOnType.FEE,
                mode = AddOnMode.INCLUDED,
                valueType = AddOnValueType.PERCENTAGE,
                amountCents = 2856L,
                currency = "CNY",
                groupAmountCents = 382L,
                exchangeRate = BigDecimal("0.133753")
            )
            val initialUiAddOn = AddOnUiModel(
                id = "fee-alipay",
                type = AddOnType.FEE,
                mode = AddOnMode.INCLUDED,
                valueType = AddOnValueType.PERCENTAGE,
                amountInput = "3",
                resolvedAmountCents = 2856L,
                groupAmountCents = 382L,
                currency = cnyUi
            )
            val initialExpense = createInitialExpenseWithIncludedAddOn(alipayFee)

            // Step 1: Submit initial expense (extracts base cost and residual)
            val savedExpense = submitHandler.adjustForIncludedAddOns(initialExpense, persistentListOf(initialUiAddOn))
            assertEquals(95100L, savedExpense.sourceAmount)
            assertEquals(12718L, savedExpense.groupAmount)
            assertEquals(47550L, savedExpense.splits[0].amountCents)
            assertEquals(47550L, savedExpense.splits[1].amountCents)

            // Step 2: Open in edit mode (reconstructs entered amount)
            val editState = mapper.mapExpenseToState(
                expense = savedExpense,
                contribution = null,
                currentState = baseEditState().copy(
                    memberIds = persistentListOf("user-1", "user-2"),
                    availableCurrencies = persistentListOf(eurUi, usdUi, cnyUi)
                ),
                memberProfiles = emptyMap(),
                subunits = emptyList()
            )
            assertEquals("979.56", editState.sourceAmount)
            assertEquals("131", editState.calculatedGroupAmount)
            assertEquals("3", editState.addOns[0].amountInput)
            assertEquals(48978L, editState.splits[0].amountCents)
            assertEquals(48978L, editState.splits[1].amountCents)

            // Step 3: Map back to domain from edit state
            val remappedExpenseResult = mapper.mapToDomain(editState, "group-1")
            assertTrue(remappedExpenseResult.isSuccess)
            val remappedExpense = remappedExpenseResult.getOrThrow()
            assertEquals(97956L, remappedExpense.sourceAmount)
            assertEquals(13100L, remappedExpense.groupAmount)

            // Step 4: Re-submit with adjustForIncludedAddOns
            val reSavedExpense = submitHandler.adjustForIncludedAddOns(remappedExpense, editState.addOns)

            // Assert idempotency: zero exponential shrinkage on edits
            assertEquals(savedExpense.sourceAmount, reSavedExpense.sourceAmount)
            assertEquals(savedExpense.groupAmount, reSavedExpense.groupAmount)
            assertEquals(savedExpense.addOns, reSavedExpense.addOns)
            assertEquals(savedExpense.splits, reSavedExpense.splits)
        }
    }

    @Nested
    inner class MapExpenseToStateAddOns {

        @Test
        fun `mapExpenseToState initializes existing add-ons with isExpanded=false`() {
            val expense = Expense(
                id = "exp-1",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 5000L,
                sourceCurrency = "EUR",
                groupAmount = 5000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(
                    AddOn(
                        id = "addon-1",
                        type = AddOnType.TIP,
                        mode = AddOnMode.ON_TOP,
                        valueType = AddOnValueType.EXACT,
                        amountCents = 500L,
                        currency = "EUR"
                    )
                )
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals(1, result.addOns.size)
            assertFalse(result.addOns[0].isExpanded)
        }

        @Test
        fun `mapExpenseToState populates exchangeRateLabel and groupAmountLabel for foreign currency add-ons`() {
            every { resourceProvider.getString(any(), any(), any()) } returns "1 EUR = ? USD"
            every { resourceProvider.getString(any(), any()) } returns "Amount in EUR"

            val expense = Expense(
                id = "exp-1",
                groupId = "group-1",
                title = "Tour",
                sourceAmount = 10000L,
                sourceCurrency = "EUR",
                groupAmount = 10000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(
                    AddOn(
                        id = "addon-1",
                        type = AddOnType.FEE,
                        mode = AddOnMode.ON_TOP,
                        valueType = AddOnValueType.EXACT,
                        amountCents = 1000L,
                        groupAmountCents = 900L,
                        currency = "USD",
                        exchangeRate = BigDecimal("0.90")
                    )
                )
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals(1, result.addOns.size)
            assertTrue(result.addOns[0].exchangeRateLabel.isNotBlank())
            assertTrue(result.addOns[0].groupAmountLabel.isNotBlank())
        }

        @Test
        fun `mapExpenseToState populates formattedAmount for each add-on`() {
            val expense = Expense(
                id = "exp-1",
                groupId = "group-1",
                title = "Dinner",
                sourceAmount = 5000L,
                sourceCurrency = "EUR",
                groupAmount = 5000L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                addOns = listOf(
                    AddOn(
                        id = "addon-1",
                        type = AddOnType.TIP,
                        mode = AddOnMode.ON_TOP,
                        valueType = AddOnValueType.EXACT,
                        amountCents = 500L,
                        groupAmountCents = 500L,
                        currency = "EUR"
                    )
                )
            )

            val result = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals(1, result.addOns.size)
            assertTrue(result.addOns[0].formattedAmount.isNotBlank())
        }
    }

    @Nested
    inner class RecurrenceMapping {

        @Test
        fun `mapToDomain preserves recurring frequency for non-cash finished expense`() {
            val materializedAt = LocalDateTime.of(2025, 2, 1, 9, 0)
            val state = AddExpenseUiState(
                expenseTitle = "Rent",
                sourceAmount = "1200.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                selectedPaymentMethod = creditCardPaymentMethod,
                selectedPaymentStatus = PaymentStatusUiModel(PaymentStatus.FINISHED.name, "Finished"),
                selectedRecurrenceFrequency = RecurrenceFrequency.MONTHLY,
                recurringSourceExpenseId = "template-1",
                lastMaterializedAt = materializedAt
            )

            val expense = mapper.mapToDomain(state, "group-123").getOrThrow()

            assertEquals(RecurrenceFrequency.MONTHLY, expense.recurrenceFrequency)
            assertEquals("template-1", expense.recurringSourceExpenseId)
            assertEquals(materializedAt, expense.lastMaterializedAt)
        }

        @Test
        fun `mapToDomain forces NONE recurrence for CASH or CANCELLED expense`() {
            val cashState = AddExpenseUiState(
                expenseTitle = "Coffee",
                sourceAmount = "5.00",
                selectedCurrency = eurUi,
                groupCurrency = eurUi,
                displayExchangeRate = "1.0",
                selectedPaymentMethod = cashPaymentMethod,
                selectedPaymentStatus = PaymentStatusUiModel(PaymentStatus.FINISHED.name, "Finished"),
                selectedRecurrenceFrequency = RecurrenceFrequency.WEEKLY
            )
            val cancelledState = cashState.copy(
                selectedPaymentMethod = creditCardPaymentMethod,
                selectedPaymentStatus = PaymentStatusUiModel(PaymentStatus.CANCELLED.name, "Cancelled")
            )

            assertEquals(
                RecurrenceFrequency.NONE,
                mapper.mapToDomain(cashState, "group-123").getOrThrow().recurrenceFrequency
            )
            assertEquals(
                RecurrenceFrequency.NONE,
                mapper.mapToDomain(cancelledState, "group-123").getOrThrow().recurrenceFrequency
            )
        }

        @Test
        fun `mapExpenseToState restores recurrence options and metadata`() {
            val materializedAt = LocalDateTime.of(2025, 2, 1, 9, 0)
            val expense = Expense(
                id = "exp-rec",
                groupId = "group-1",
                title = "Internet",
                sourceAmount = 4500L,
                sourceCurrency = "EUR",
                groupAmount = 4500L,
                groupCurrency = "EUR",
                exchangeRate = BigDecimal.ONE,
                paymentMethod = PaymentMethod.BANK_TRANSFER,
                paymentStatus = PaymentStatus.FINISHED,
                recurrenceFrequency = RecurrenceFrequency.MONTHLY,
                recurringSourceExpenseId = "template-parent",
                lastMaterializedAt = materializedAt
            )

            val state = mapper.mapExpenseToState(expense, null, baseEditState(), emptyMap(), emptyList())

            assertEquals(RecurrenceFrequency.MONTHLY, state.selectedRecurrenceFrequency)
            assertEquals(
                listOf(RecurrenceFrequency.NONE, RecurrenceFrequency.WEEKLY, RecurrenceFrequency.MONTHLY),
                state.availableRecurrenceFrequencies
            )
            assertEquals("template-parent", state.recurringSourceExpenseId)
            assertEquals(materializedAt, state.lastMaterializedAt)
        }
    }
}
