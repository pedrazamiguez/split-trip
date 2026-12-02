package es.pedrazamiguez.splittrip.features.expense.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignR
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.User
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.UsersGroup
import es.pedrazamiguez.splittrip.core.designsystem.presentation.extensions.toIconVector
import es.pedrazamiguez.splittrip.core.designsystem.presentation.extensions.toStringRes
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.domain.enums.ExpenseCategory
import es.pedrazamiguez.splittrip.domain.enums.ExpenseSubcategory
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.enums.RecurrenceFrequency
import es.pedrazamiguez.splittrip.domain.model.CashTranchePreview
import es.pedrazamiguez.splittrip.domain.model.Currency
import es.pedrazamiguez.splittrip.domain.model.WithdrawalPoolOption
import es.pedrazamiguez.splittrip.features.expense.R
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toFundingSourceDescriptionRes
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toFundingSourceStringRes
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toIconVector
import es.pedrazamiguez.splittrip.features.expense.presentation.extensions.toStringRes
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.math.BigDecimal
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class AddExpenseOptionsUiMapperTest {

    private lateinit var mapper: AddExpenseOptionsUiMapper
    private lateinit var resourceProvider: ResourceProvider
    private lateinit var formattingHelper: FormattingHelper

    private val eurDomain = Currency(
        code = "EUR",
        symbol = "€",
        defaultName = "Euro",
        decimalDigits = 2
    )

    private val usdDomain = Currency(
        code = "USD",
        symbol = "$",
        defaultName = "US Dollar",
        decimalDigits = 2
    )

    private val jpyDomain = Currency(
        code = "JPY",
        symbol = "¥",
        defaultName = "Japanese Yen",
        decimalDigits = 0
    )

    private val tndDomain = Currency(
        code = "TND",
        symbol = "د.ت",
        defaultName = "Tunisian Dinar",
        decimalDigits = 3
    )

    // UI Models for test state construction
    private val eurUi = CurrencyUiModel(code = "EUR", displayText = "EUR (€)", decimalDigits = 2)
    private val usdUi = CurrencyUiModel(code = "USD", displayText = "USD ($)", decimalDigits = 2)

    @BeforeEach
    fun setup() {
        resourceProvider = mockk(relaxed = true)
        formattingHelper = mockk(relaxed = true)

        // Stub all expense category string resources
        ExpenseCategory.entries.forEach { category ->
            every { resourceProvider.getString(category.toStringRes()) } returns category.name
        }

        // Stub all payment status string resources
        PaymentStatus.entries.forEach { status ->
            every { resourceProvider.getString(status.toStringRes()) } returns status.name
        }

        mapper = AddExpenseOptionsUiMapper(resourceProvider, formattingHelper)
    }

    @Nested
    inner class MapCurrency {

        @Test
        fun `maps EUR domain currency to UI model`() {
            every { formattingHelper.resolveCurrencySymbol(eurDomain) } returns "€"

            val result = mapper.mapCurrency(eurDomain)
            assertEquals("EUR", result.code)
            assertEquals("€", result.symbol)
            assertEquals(2, result.decimalDigits)
            assertTrue(result.displayText.contains("EUR"))
        }

        @Test
        fun `maps JPY domain currency to UI model`() {
            val result = mapper.mapCurrency(jpyDomain)
            assertEquals("JPY", result.code)
            assertEquals(0, result.decimalDigits)
            assertTrue(result.displayText.contains("JPY"))
        }

        @Test
        fun `maps TND domain currency to UI model with 3 decimal places`() {
            val result = mapper.mapCurrency(tndDomain)
            assertEquals("TND", result.code)
            assertEquals(3, result.decimalDigits)
            assertTrue(result.displayText.contains("TND"))
        }

        @Test
        fun `maps known EUR currency with localized name from resourceProvider`() {
            every { resourceProvider.getString(DesignR.string.currency_name_eur) } returns "Euro (localized)"

            val result = mapper.mapCurrency(eurDomain)

            assertEquals("Euro", result.defaultName)
            assertEquals("Euro (localized)", result.localizedName)
            verify { resourceProvider.getString(DesignR.string.currency_name_eur) }
        }

        @Test
        fun `maps known USD currency with Spanish localized name`() {
            every { resourceProvider.getString(DesignR.string.currency_name_usd) } returns "Dólar estadounidense"

            val result = mapper.mapCurrency(usdDomain)

            assertEquals("US Dollar", result.defaultName)
            assertEquals("Dólar estadounidense", result.localizedName)
            verify { resourceProvider.getString(DesignR.string.currency_name_usd) }
        }

        @Test
        fun `maps unknown TND currency falling back to defaultName`() {
            val result = mapper.mapCurrency(tndDomain)

            assertEquals("Tunisian Dinar", result.defaultName)
            assertEquals("Tunisian Dinar", result.localizedName)
        }

        @Test
        fun `maps currency list preserving localized names`() {
            every { resourceProvider.getString(DesignR.string.currency_name_eur) } returns "Euro (localized)"

            val result = mapper.mapCurrencies(listOf(eurDomain, tndDomain))

            assertEquals("Euro (localized)", result[0].localizedName)
            assertEquals("Tunisian Dinar", result[1].localizedName)
        }
    }

    @Nested
    inner class MapCurrencies {

        @Test
        fun `maps list of domain currencies to UI models`() {
            val result = mapper.mapCurrencies(listOf(eurDomain, usdDomain, jpyDomain))
            assertEquals(3, result.size)
            assertEquals("EUR", result[0].code)
            assertEquals("USD", result[1].code)
            assertEquals("JPY", result[2].code)
        }

        @Test
        fun `maps empty list`() {
            val result = mapper.mapCurrencies(emptyList())
            assertTrue(result.isEmpty())
        }
    }

    @Nested
    inner class MapPaymentMethods {

        @Test
        fun `maps payment methods to UI models`() {
            every { resourceProvider.getString(any()) } answers {
                when (firstArg<Int>()) {
                    else -> "Mocked"
                }
            }
            val result = mapper.mapPaymentMethods(PaymentMethod.entries)
            assertEquals(PaymentMethod.entries.size, result.size)
            assertEquals("CASH", result[0].id)
            assertEquals("PIX", result[2].id)
            assertEquals("CREDIT_CARD", result[3].id)
        }
    }

    @Nested
    inner class BuildLabels {

        @Test
        fun `builds exchange rate label`() {
            every { resourceProvider.getString(any(), any(), any()) } returns "1 EUR (€) = ? USD ($)"
            val result = mapper.buildExchangeRateLabel(eurUi, usdUi)
            assertEquals("1 EUR (€) = ? USD ($)", result)
        }

        @Test
        fun `builds group amount label`() {
            every { resourceProvider.getString(any(), any()) } returns "in EUR (€)"
            val result = mapper.buildGroupAmountLabel(eurUi)
            assertEquals("in EUR (€)", result)
        }
    }

    @Nested
    inner class MapCategories {

        @Test
        fun `filters out CONTRIBUTION and REFUND`() {
            val result = mapper.mapCategories(ExpenseCategory.entries)

            val ids = result.map { it.id }
            assertTrue("CONTRIBUTION" !in ids)
            assertTrue("REFUND" !in ids)
        }

        @Test
        fun `includes user-selectable categories`() {
            val result = mapper.mapCategories(ExpenseCategory.entries)

            val ids = result.map { it.id }
            assertTrue("TRANSPORT" in ids)
            assertTrue("FOOD" in ids)
            assertTrue("LODGING" in ids)
            assertTrue("ACTIVITIES" in ids)
            assertTrue("INSURANCE" in ids)
            assertTrue("ENTERTAINMENT" in ids)
            assertTrue("SHOPPING" in ids)
            assertTrue("OTHER" in ids)
        }

        @Test
        fun `maps display text from resource provider`() {
            every { resourceProvider.getString(ExpenseCategory.FOOD.toStringRes()) } returns "Food & Restaurants"

            val result = mapper.mapCategories(listOf(ExpenseCategory.FOOD))

            assertEquals(1, result.size)
            assertEquals("FOOD", result[0].id)
            assertEquals("Food & Restaurants", result[0].displayText)
            assertEquals(ExpenseCategory.FOOD.toIconVector(), result[0].icon)
        }

        @Test
        fun `returns empty list for empty input`() {
            val result = mapper.mapCategories(emptyList())
            assertTrue(result.isEmpty())
        }
    }

    @Nested
    inner class MapPaymentStatuses {

        @Test
        fun `includes FINISHED, SCHEDULED, and REFUNDABLE when payment method is null`() {
            val result = mapper.mapPaymentStatuses(PaymentStatus.entries)

            assertEquals(3, result.size)
            val ids = result.map { it.id }
            assertTrue("FINISHED" in ids)
            assertTrue("SCHEDULED" in ids)
            assertTrue("REFUNDABLE" in ids)
        }

        @Test
        fun `includes FINISHED, SCHEDULED, and REFUNDABLE when payment method is non-cash`() {
            val result = mapper.mapPaymentStatuses(PaymentStatus.entries, PaymentMethod.CREDIT_CARD)

            assertEquals(3, result.size)
            val ids = result.map { it.id }
            assertTrue("FINISHED" in ids)
            assertTrue("SCHEDULED" in ids)
            assertTrue("REFUNDABLE" in ids)
        }

        @Test
        fun `includes FINISHED, SCHEDULED, and REFUNDABLE when payment method is DIRECT_DEBIT`() {
            val result = mapper.mapPaymentStatuses(PaymentStatus.entries, PaymentMethod.DIRECT_DEBIT)

            assertEquals(3, result.size)
            val ids = result.map { it.id }
            assertTrue("FINISHED" in ids)
            assertTrue("SCHEDULED" in ids)
            assertTrue("REFUNDABLE" in ids)
        }

        @Test
        fun `excludes SCHEDULED when payment method is CASH`() {
            val result = mapper.mapPaymentStatuses(PaymentStatus.entries, PaymentMethod.CASH)

            assertEquals(2, result.size)
            val ids = result.map { it.id }
            assertTrue("FINISHED" in ids)
            assertTrue("REFUNDABLE" in ids)
            assertTrue("SCHEDULED" !in ids)
        }

        @Test
        fun `excludes RECEIVED, PENDING, and CANCELLED across both cash and non-cash methods`() {
            val nonCashResult = mapper.mapPaymentStatuses(PaymentStatus.entries, PaymentMethod.CREDIT_CARD)
            val cashResult = mapper.mapPaymentStatuses(PaymentStatus.entries, PaymentMethod.CASH)

            val nonCashIds = nonCashResult.map { it.id }
            val cashIds = cashResult.map { it.id }

            assertTrue("RECEIVED" !in nonCashIds)
            assertTrue("PENDING" !in nonCashIds)
            assertTrue("CANCELLED" !in nonCashIds)

            assertTrue("RECEIVED" !in cashIds)
            assertTrue("PENDING" !in cashIds)
            assertTrue("CANCELLED" !in cashIds)
        }

        @Test
        fun `excludes CANCELLED when isEditMode is false`() {
            val result = mapper.mapPaymentStatuses(PaymentStatus.entries, isEditMode = false)

            assertTrue("CANCELLED" !in result.map { it.id })
        }

        @Test
        fun `includes CANCELLED when isEditMode is true`() {
            val result = mapper.mapPaymentStatuses(PaymentStatus.entries, isEditMode = true)

            assertTrue("CANCELLED" in result.map { it.id })
        }

        @Test
        fun `maps display text from resource provider`() {
            every { resourceProvider.getString(PaymentStatus.SCHEDULED.toStringRes()) } returns "Scheduled"

            val result = mapper.mapPaymentStatuses(listOf(PaymentStatus.SCHEDULED))

            assertEquals(1, result.size)
            assertEquals("SCHEDULED", result[0].id)
            assertEquals("Scheduled", result[0].displayText)
            assertEquals(PaymentStatus.SCHEDULED.toIconVector(), result[0].icon)
        }

        @Test
        fun `maps icon vector for every selectable payment status`() {
            val result = mapper.mapPaymentStatuses(
                statuses = PaymentStatus.entries,
                paymentMethod = PaymentMethod.CREDIT_CARD,
                isEditMode = true
            )

            assertEquals(4, result.size)
            val byId = result.associateBy { it.id }
            assertEquals(PaymentStatus.FINISHED.toIconVector(), byId[PaymentStatus.FINISHED.name]?.icon)
            assertEquals(PaymentStatus.SCHEDULED.toIconVector(), byId[PaymentStatus.SCHEDULED.name]?.icon)
            assertEquals(PaymentStatus.REFUNDABLE.toIconVector(), byId[PaymentStatus.REFUNDABLE.name]?.icon)
            assertEquals(PaymentStatus.CANCELLED.toIconVector(), byId[PaymentStatus.CANCELLED.name]?.icon)
        }

        @Test
        fun `returns empty list for empty input`() {
            val result = mapper.mapPaymentStatuses(emptyList())
            assertTrue(result.isEmpty())
        }
    }

    @Nested
    inner class MapFundingSources {

        @BeforeEach
        fun stubFundingSourceStrings() {
            PayerType.entries
                .filter { it != PayerType.SUBUNIT }
                .forEach { payerType ->
                    every {
                        resourceProvider.getString(payerType.toFundingSourceStringRes())
                    } returns payerType.name
                }
        }

        @Test
        fun `excludes SUBUNIT from user-selectable funding sources`() {
            val result = mapper.mapFundingSources(PayerType.entries)

            val ids = result.map { it.id }
            assertTrue("SUBUNIT" !in ids)
        }

        @Test
        fun `includes GROUP and USER`() {
            val result = mapper.mapFundingSources(PayerType.entries)

            val ids = result.map { it.id }
            assertTrue("GROUP" in ids)
            assertTrue("USER" in ids)
        }

        @Test
        fun `maps display text description and icon from resource provider`() {
            every { resourceProvider.getString(PayerType.GROUP.toFundingSourceStringRes()) } returns "Group Pocket"
            every { resourceProvider.getString(PayerType.USER.toFundingSourceStringRes()) } returns "Your Money"
            every { resourceProvider.getString(PayerType.GROUP.toFundingSourceDescriptionRes()) } returns
                "Shared group pocket funds"
            every { resourceProvider.getString(PayerType.USER.toFundingSourceDescriptionRes()) } returns
                "Paid with your own money"

            val result = mapper.mapFundingSources(listOf(PayerType.GROUP, PayerType.USER))

            assertEquals(2, result.size)
            assertEquals("GROUP", result[0].id)
            assertEquals("Group Pocket", result[0].displayText)
            assertEquals("Shared group pocket funds", result[0].description)
            assertEquals(TablerIcons.Outline.UsersGroup, result[0].icon)
            assertEquals("USER", result[1].id)
            assertEquals("Your Money", result[1].displayText)
            assertEquals("Paid with your own money", result[1].description)
            assertEquals(TablerIcons.Outline.User, result[1].icon)
        }

        @Test
        fun `returns empty list for empty input`() {
            val result = mapper.mapFundingSources(emptyList())
            assertTrue(result.isEmpty())
        }

        @Test
        fun `returns only GROUP when only GROUP and SUBUNIT provided`() {
            val result = mapper.mapFundingSources(listOf(PayerType.GROUP, PayerType.SUBUNIT))

            assertEquals(1, result.size)
            assertEquals("GROUP", result[0].id)
        }
    }

    // ── MapCashTranchePreviews ────────────────────────────────────────────────

    @Nested
    inner class MapCashTranchePreviews {

        private val sourceCurrency = "THB"
        private val date = LocalDateTime.of(2026, 1, 10, 12, 0)

        private val trancheWithTitle = CashTranchePreview(
            withdrawalId = "w-1",
            withdrawalTitle = "Airport ATM",
            withdrawalDate = date,
            amountConsumedCents = 50000L,
            remainingAfterCents = 950000L,
            withdrawalRate = BigDecimal("37.037037")
        )

        private val trancheNoTitle = CashTranchePreview(
            withdrawalId = "w-2",
            withdrawalTitle = null,
            withdrawalDate = date,
            amountConsumedCents = 30000L,
            remainingAfterCents = 470000L,
            withdrawalRate = BigDecimal("36.496350")
        )

        private val trancheBlankTitle = CashTranchePreview(
            withdrawalId = "w-3",
            withdrawalTitle = "  ",
            withdrawalDate = date,
            amountConsumedCents = 20000L,
            remainingAfterCents = 0L,
            withdrawalRate = BigDecimal("37.000000")
        )

        private val trancheNullDate = CashTranchePreview(
            withdrawalId = "w-4",
            withdrawalTitle = null,
            withdrawalDate = null,
            amountConsumedCents = 10000L,
            remainingAfterCents = 10000L,
            withdrawalRate = BigDecimal("36.000000")
        )

        @BeforeEach
        fun stubFormattingHelper() {
            every { formattingHelper.formatShortDate(date) } returns "10 Jan"
            every { formattingHelper.formatShortDate(null as LocalDateTime?) } returns ""
            every { formattingHelper.formatCentsWithCurrency(any(), sourceCurrency) } answers {
                "THB ${firstArg<Long>() / 100}"
            }
            every { formattingHelper.formatRateForDisplay(any()) } answers { firstArg() }
            every {
                resourceProvider.getString(R.string.add_expense_cash_tranche_atm_label, "10 Jan")
            } returns "ATM · 10 Jan"
            every {
                resourceProvider.getString(R.string.add_expense_cash_tranche_atm_label_no_date)
            } returns "ATM"
        }

        @Test
        fun `uses withdrawal title as label when present and non-blank`() {
            val result = mapper.mapCashTranchePreviews(listOf(trancheWithTitle), sourceCurrency)

            assertEquals(1, result.size)
            assertEquals("Airport ATM", result[0].withdrawalLabel)
        }

        @Test
        fun `falls back to ATM date label when title is null`() {
            val result = mapper.mapCashTranchePreviews(listOf(trancheNoTitle), sourceCurrency)

            assertEquals("ATM · 10 Jan", result[0].withdrawalLabel)
        }

        @Test
        fun `falls back to ATM date label when title is blank`() {
            val result = mapper.mapCashTranchePreviews(listOf(trancheBlankTitle), sourceCurrency)

            assertEquals("ATM · 10 Jan", result[0].withdrawalLabel)
        }

        @Test
        fun `falls back to ATM no-date label when title is null and date is null`() {
            val result = mapper.mapCashTranchePreviews(listOf(trancheNullDate), sourceCurrency)

            assertEquals("ATM", result[0].withdrawalLabel)
        }

        @Test
        fun `delegates formattedAmountConsumed to formattingHelper formatCentsWithCurrency`() {
            val result = mapper.mapCashTranchePreviews(listOf(trancheWithTitle), sourceCurrency)

            verify { formattingHelper.formatCentsWithCurrency(50000L, sourceCurrency) }
            assertEquals("THB 500", result[0].formattedAmountConsumed)
        }

        @Test
        fun `delegates formattedRemainingAfter to formattingHelper formatCentsWithCurrency`() {
            val result = mapper.mapCashTranchePreviews(listOf(trancheWithTitle), sourceCurrency)

            verify { formattingHelper.formatCentsWithCurrency(950000L, sourceCurrency) }
            assertEquals("THB 9500", result[0].formattedRemainingAfter)
        }

        @Test
        fun `delegates formattedRate to formattingHelper formatRateForDisplay`() {
            val result = mapper.mapCashTranchePreviews(listOf(trancheWithTitle), sourceCurrency)

            verify { formattingHelper.formatRateForDisplay("37.037037") }
            assertEquals("37.037037", result[0].formattedRate)
        }

        @Test
        fun `maps multiple tranches preserving FIFO order`() {
            val result = mapper.mapCashTranchePreviews(
                listOf(trancheWithTitle, trancheNoTitle),
                sourceCurrency
            )

            assertEquals(2, result.size)
            assertEquals("Airport ATM", result[0].withdrawalLabel)
            assertEquals("ATM · 10 Jan", result[1].withdrawalLabel)
        }

        @Test
        fun `returns empty list for empty input`() {
            val result = mapper.mapCashTranchePreviews(emptyList(), sourceCurrency)

            assertTrue(result.isEmpty())
        }
    }

    // ── MapWithdrawalPoolOptions ─────────────────────────────────────────────

    @Nested
    inner class MapWithdrawalPoolOptions {

        @BeforeEach
        fun setupPoolStrings() {
            every {
                resourceProvider.getString(R.string.add_expense_cash_pool_personal)
            } returns "Your personal cash"

            every {
                resourceProvider.getString(R.string.add_expense_cash_pool_group)
            } returns "Group cash"

            every { resourceProvider.getString(R.string.add_expense_cash_pool_subunit, "Alpha") } returns "Alpha cash"
            every { resourceProvider.getString(R.string.add_expense_cash_pool_subunit, "Beta") } returns "Beta cash"
            every {
                resourceProvider.getString(R.string.add_expense_cash_pool_subunit_generic)
            } returns "Subunit cash"
        }

        @Test
        fun `returns empty list when pools is empty`() {
            val result = mapper.mapWithdrawalPoolOptions(emptyList())

            assertTrue(result.isEmpty())
        }

        @Test
        fun `maps USER pool to personal cash label`() {
            val pool = WithdrawalPoolOption(scope = PayerType.USER, ownerId = "user-1")

            val result = mapper.mapWithdrawalPoolOptions(listOf(pool))

            assertEquals(1, result.size)
            assertEquals(PayerType.USER, result[0].scope)
            assertEquals("user-1", result[0].ownerId)
            assertEquals("Your personal cash", result[0].displayLabel)
        }

        @Test
        fun `maps GROUP pool to group cash label with null ownerId`() {
            val pool = WithdrawalPoolOption(scope = PayerType.GROUP, ownerId = null)

            val result = mapper.mapWithdrawalPoolOptions(listOf(pool))

            assertEquals(1, result.size)
            assertEquals(PayerType.GROUP, result[0].scope)
            assertNull(result[0].ownerId)
            assertEquals("Group cash", result[0].displayLabel)
        }

        @Test
        fun `maps SUBUNIT pool with known name from lookup`() {
            val pool = WithdrawalPoolOption(scope = PayerType.SUBUNIT, ownerId = "sub-1")
            val lookup = mapOf("sub-1" to "Alpha")

            val result = mapper.mapWithdrawalPoolOptions(listOf(pool), lookup)

            assertEquals(1, result.size)
            assertEquals(PayerType.SUBUNIT, result[0].scope)
            assertEquals("sub-1", result[0].ownerId)
            assertEquals("Alpha cash", result[0].displayLabel)
        }

        @Test
        fun `maps SUBUNIT pool with unknown ownerId to generic label`() {
            val pool = WithdrawalPoolOption(scope = PayerType.SUBUNIT, ownerId = "sub-99")
            val lookup = mapOf("sub-1" to "Alpha")

            val result = mapper.mapWithdrawalPoolOptions(listOf(pool), lookup)

            assertEquals("Subunit cash", result[0].displayLabel)
        }

        @Test
        fun `maps SUBUNIT pool with null ownerId to generic label`() {
            val pool = WithdrawalPoolOption(scope = PayerType.SUBUNIT, ownerId = null)

            val result = mapper.mapWithdrawalPoolOptions(listOf(pool))

            assertEquals("Subunit cash", result[0].displayLabel)
        }

        @Test
        fun `maps SUBUNIT pool with blank name in lookup to generic label`() {
            val pool = WithdrawalPoolOption(scope = PayerType.SUBUNIT, ownerId = "sub-1")
            val lookup = mapOf("sub-1" to "   ")

            val result = mapper.mapWithdrawalPoolOptions(listOf(pool), lookup)

            assertEquals("Subunit cash", result[0].displayLabel)
        }

        @Test
        fun `maps multiple pools preserving order`() {
            val pools = listOf(
                WithdrawalPoolOption(scope = PayerType.GROUP, ownerId = null),
                WithdrawalPoolOption(scope = PayerType.USER, ownerId = "user-1"),
                WithdrawalPoolOption(scope = PayerType.SUBUNIT, ownerId = "sub-1")
            )
            val lookup = mapOf("sub-1" to "Alpha")

            val result = mapper.mapWithdrawalPoolOptions(pools, lookup)

            assertEquals(3, result.size)
            assertEquals(PayerType.GROUP, result[0].scope)
            assertEquals(PayerType.USER, result[1].scope)
            assertEquals(PayerType.SUBUNIT, result[2].scope)
        }
    }

    @Nested
    inner class ContextAwareCategoryMapping {

        @Test
        fun `mapCategoriesForContext filters to TRAVEL categories when showAll is false`() {
            val result = mapper.mapCategoriesForContext(GroupContext.TRAVEL, showAll = false)
            assertEquals(ExpenseCategory.forContext(GroupContext.TRAVEL).map { it.name }, result.map { it.id })
        }

        @Test
        fun `mapCategoriesForContext filters to EVERYDAY categories when showAll is false`() {
            val result = mapper.mapCategoriesForContext(GroupContext.EVERYDAY, showAll = false)
            assertEquals(ExpenseCategory.forContext(GroupContext.EVERYDAY).map { it.name }, result.map { it.id })
        }

        @Test
        fun `mapCategoriesForContext returns all categories when showAll is true`() {
            val result = mapper.mapCategoriesForContext(GroupContext.TRAVEL, showAll = true)
            assertEquals(ExpenseCategory.entries.map { it.name }, result.map { it.id })
        }

        @Test
        fun `mapCategoriesForContext keeps alwaysInclude category visible when showAll is false`() {
            val result = mapper.mapCategoriesForContext(
                context = GroupContext.TRAVEL,
                showAll = false,
                alwaysInclude = ExpenseCategory.HOME
            )
            assertTrue(result.any { it.id == ExpenseCategory.HOME.name })
            assertEquals(ExpenseCategory.forContext(GroupContext.TRAVEL).size + 1, result.size)
        }

        @Test
        fun `mapSubcategories filters by GroupContext when showAll is false and returns all when showAll is true`() {
            val filtered = mapper.mapSubcategories(
                category = ExpenseCategory.TRANSPORT,
                context = GroupContext.EVERYDAY,
                showAll = false
            )
            val all = mapper.mapSubcategories(
                category = ExpenseCategory.TRANSPORT,
                context = GroupContext.EVERYDAY,
                showAll = true
            )

            assertEquals(
                ExpenseSubcategory.forCategory(ExpenseCategory.TRANSPORT, GroupContext.EVERYDAY),
                filtered.map { it.subcategory }
            )
            assertEquals(
                ExpenseSubcategory.forCategory(ExpenseCategory.TRANSPORT),
                all.map { it.subcategory }
            )
        }

        @Test
        fun `resolveCategorySelectionForEdit enables showAllCategories when outside groupContext`() {
            val categoryOutside = mapper.resolveCategorySelectionForEdit(
                category = ExpenseCategory.HOME,
                subcategory = ExpenseSubcategory.RENT_MORTGAGE,
                groupContext = GroupContext.TRAVEL
            )
            assertTrue(categoryOutside.showAllCategories)
            assertEquals(ExpenseCategory.HOME.name, categoryOutside.selectedCategory?.id)
            assertEquals(ExpenseSubcategory.RENT_MORTGAGE, categoryOutside.selectedSubcategory?.subcategory)

            val subcategoryOutside = mapper.resolveCategorySelectionForEdit(
                category = ExpenseCategory.TRANSPORT,
                subcategory = ExpenseSubcategory.CAR_REPAIR_MAINTENANCE,
                groupContext = GroupContext.TRAVEL
            )
            assertTrue(subcategoryOutside.showAllCategories)
            assertEquals(ExpenseCategory.TRANSPORT.name, subcategoryOutside.selectedCategory?.id)
            assertEquals(ExpenseSubcategory.CAR_REPAIR_MAINTENANCE, subcategoryOutside.selectedSubcategory?.subcategory)
        }

        @Test
        fun `resolveCategorySelectionForEdit keeps showAllCategories false when inside groupContext`() {
            val result = mapper.resolveCategorySelectionForEdit(
                category = ExpenseCategory.FOOD,
                subcategory = ExpenseSubcategory.RESTAURANT,
                groupContext = GroupContext.TRAVEL
            )
            assertFalse(result.showAllCategories)
            assertEquals(ExpenseCategory.FOOD.name, result.selectedCategory?.id)
            assertEquals(ExpenseSubcategory.RESTAURANT, result.selectedSubcategory?.subcategory)
        }
    }

    @Nested
    inner class MapRecurrenceFrequencies {

        @Test
        fun `returns NONE WEEKLY MONTHLY for card finished expense`() {
            val result = availableRecurrenceFrequencies(
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.FINISHED
            )

            assertEquals(
                listOf(RecurrenceFrequency.NONE, RecurrenceFrequency.WEEKLY, RecurrenceFrequency.MONTHLY),
                result
            )
        }

        @Test
        fun `returns NONE WEEKLY MONTHLY for DIRECT_DEBIT finished expense`() {
            val result = availableRecurrenceFrequencies(
                paymentMethod = PaymentMethod.DIRECT_DEBIT,
                paymentStatus = PaymentStatus.FINISHED
            )

            assertEquals(
                listOf(RecurrenceFrequency.NONE, RecurrenceFrequency.WEEKLY, RecurrenceFrequency.MONTHLY),
                result
            )
        }

        @Test
        fun `returns only NONE for CASH payment method`() {
            val result = availableRecurrenceFrequencies(
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.FINISHED
            )

            assertEquals(listOf(RecurrenceFrequency.NONE), result)
        }

        @Test
        fun `returns only NONE for CANCELLED payment status`() {
            val result = availableRecurrenceFrequencies(
                paymentMethod = PaymentMethod.CREDIT_CARD,
                paymentStatus = PaymentStatus.CANCELLED
            )

            assertEquals(listOf(RecurrenceFrequency.NONE), result)
        }
    }
}
