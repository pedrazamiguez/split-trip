package es.pedrazamiguez.splittrip.features.expense.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.domain.enums.AddOnMode
import es.pedrazamiguez.splittrip.domain.enums.AddOnType
import es.pedrazamiguez.splittrip.domain.enums.AddOnValueType
import es.pedrazamiguez.splittrip.domain.model.AddOn
import es.pedrazamiguez.splittrip.features.expense.presentation.model.AddOnUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentMethodUiModel
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AddExpenseAddOnUiMapperTest {

    private lateinit var mapper: AddExpenseAddOnUiMapper
    private val eurUi = CurrencyUiModel(code = "EUR", displayText = "EUR (€)", decimalDigits = 2)
    private val cashPaymentMethod = PaymentMethodUiModel(id = "CASH", displayText = "Cash")

    @BeforeEach
    fun setup() {
        mapper = AddExpenseAddOnUiMapper()
    }

    @Test
    fun `mapAddOnsToDomain_trimsDescriptionBeforePersistence`() {
        val addOns = listOf(
            AddOnUiModel(
                id = "addon-1",
                type = AddOnType.TIP,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.EXACT,
                resolvedAmountCents = 200,
                groupAmountCents = 200,
                currency = eurUi,
                paymentMethod = cashPaymentMethod,
                description = "  Tip  "
            )
        )

        val result = mapper.mapAddOnsToDomain(addOns, "EUR")

        assertEquals(1, result.size)
        assertEquals("Tip", result[0].description)
    }

    @Test
    fun `mapAddOnsToDomain_treatsWhitespaceOnlyDescriptionAsNull`() {
        val addOns = listOf(
            AddOnUiModel(
                id = "addon-2",
                type = AddOnType.FEE,
                mode = AddOnMode.ON_TOP,
                valueType = AddOnValueType.EXACT,
                resolvedAmountCents = 150,
                groupAmountCents = 150,
                currency = eurUi,
                paymentMethod = cashPaymentMethod,
                description = "   "
            )
        )

        val result = mapper.mapAddOnsToDomain(addOns, "EUR")

        assertEquals(1, result.size)
        assertNull(result[0].description)
    }

    @Test
    fun `mapAddOnsToState_exactAddOn_formatsAmountInputForSpanishAndUsLocalesWithoutGrouping`() {
        val localeProvider = mockk<LocaleProvider>()
        val resourceProvider = mockk<ResourceProvider>(relaxed = true)
        val formattingHelper = FormattingHelper(localeProvider)
        val optionsMapper = AddExpenseOptionsUiMapper(resourceProvider, formattingHelper)
        val addOn = AddOn(
            id = "addon-1",
            type = AddOnType.FEE,
            mode = AddOnMode.ON_TOP,
            valueType = AddOnValueType.EXACT,
            amountCents = 123450L,
            currency = "EUR"
        )

        every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
        val esResult = mapper.mapAddOnsToState(
            addOns = listOf(addOn),
            context = createStateContext(formattingHelper, optionsMapper)
        )
        assertEquals("1234,5", esResult[0].amountInput)

        every { localeProvider.getCurrentLocale() } returns Locale.US
        val usResult = mapper.mapAddOnsToState(
            addOns = listOf(addOn),
            context = createStateContext(formattingHelper, optionsMapper)
        )
        assertEquals("1234.5", usResult[0].amountInput)
    }

    @Test
    fun `mapAddOnsToState_percentageAddOn_formatsPercentageInputForSpanishAndUsLocales`() {
        val localeProvider = mockk<LocaleProvider>()
        val resourceProvider = mockk<ResourceProvider>(relaxed = true)
        val formattingHelper = FormattingHelper(localeProvider)
        val optionsMapper = AddExpenseOptionsUiMapper(resourceProvider, formattingHelper)
        val addOn = AddOn(
            id = "addon-2",
            type = AddOnType.TIP,
            mode = AddOnMode.ON_TOP,
            valueType = AddOnValueType.PERCENTAGE,
            amountCents = 1250L,
            currency = "EUR"
        )

        every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")
        val esResult = mapper.mapAddOnsToState(
            addOns = listOf(addOn),
            context = createStateContext(formattingHelper, optionsMapper, enteredSourceAmount = 10000L)
        )
        assertEquals("12,5", esResult[0].amountInput)

        every { localeProvider.getCurrentLocale() } returns Locale.US
        val usResult = mapper.mapAddOnsToState(
            addOns = listOf(addOn),
            context = createStateContext(formattingHelper, optionsMapper, enteredSourceAmount = 10000L)
        )
        assertEquals("12.5", usResult[0].amountInput)
    }

    @Test
    fun `mapAddOnsToState_keepsCalculatedGroupAmountAndDisplayRateCanonical`() {
        val localeProvider = mockk<LocaleProvider>()
        val resourceProvider = mockk<ResourceProvider>(relaxed = true)
        val formattingHelper = FormattingHelper(localeProvider)
        val optionsMapper = AddExpenseOptionsUiMapper(resourceProvider, formattingHelper)
        every { localeProvider.getCurrentLocale() } returns Locale.forLanguageTag("es-ES")

        val usdUi = CurrencyUiModel(code = "USD", displayText = "USD ($)", decimalDigits = 2)
        val addOn = AddOn(
            id = "addon-3",
            type = AddOnType.FEE,
            mode = AddOnMode.ON_TOP,
            valueType = AddOnValueType.EXACT,
            amountCents = 100000L,
            currency = "USD",
            exchangeRate = BigDecimal("0.8"),
            groupAmountCents = 125000L
        )

        val result = mapper.mapAddOnsToState(
            addOns = listOf(addOn),
            context = AddExpenseAddOnUiMapper.AddOnStateMappingContext(
                availableCurrencies = listOf(eurUi, usdUi),
                paymentMethods = listOf(cashPaymentMethod),
                groupCurrency = "EUR",
                groupDecimalDigits = 2,
                baseSourceAmount = 10000L,
                enteredSourceAmount = 10000L,
                addExpenseOptionsUiMapper = optionsMapper,
                formattingHelper = formattingHelper
            )
        )

        assertEquals("1250.00", result[0].calculatedGroupAmount)
        assertEquals("1.25", result[0].displayExchangeRate)
    }

    private fun createStateContext(
        formattingHelper: FormattingHelper,
        optionsMapper: AddExpenseOptionsUiMapper,
        enteredSourceAmount: Long = 10000L
    ) = AddExpenseAddOnUiMapper.AddOnStateMappingContext(
        availableCurrencies = listOf(eurUi),
        paymentMethods = listOf(cashPaymentMethod),
        groupCurrency = "EUR",
        groupDecimalDigits = 2,
        baseSourceAmount = enteredSourceAmount,
        enteredSourceAmount = enteredSourceAmount,
        addExpenseOptionsUiMapper = optionsMapper,
        formattingHelper = formattingHelper
    )
}
