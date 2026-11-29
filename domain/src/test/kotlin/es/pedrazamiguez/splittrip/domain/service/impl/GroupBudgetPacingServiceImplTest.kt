package es.pedrazamiguez.splittrip.domain.service.impl

import es.pedrazamiguez.splittrip.domain.enums.AddOnMode
import es.pedrazamiguez.splittrip.domain.enums.AddOnType
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.BudgetPacingStatus
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.model.AddOn
import es.pedrazamiguez.splittrip.domain.model.Expense
import es.pedrazamiguez.splittrip.domain.model.ExpenseSplit
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.SpendingInsightsPeriod
import es.pedrazamiguez.splittrip.domain.service.GroupBudgetPacingService
import es.pedrazamiguez.splittrip.domain.service.addon.AddOnResolverFactory
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GroupBudgetPacingServiceImplTest {

    private lateinit var service: GroupBudgetPacingService
    private val today = LocalDate.of(2026, 11, 20)

    @BeforeEach
    fun setUp() {
        service = GroupBudgetPacingServiceImpl(
            addOnCalculationService = AddOnCalculationServiceImpl(AddOnResolverFactory())
        )
    }

    @Test
    fun `returns null when group is null or budgetAmount is null or non-positive`() {
        assertNull(service.calculateCurrentProgress(group = null, expenses = emptyList(), today = today))
        assertNull(
            service.calculateCurrentProgress(
                group = Group(id = "g1", currency = "EUR", budgetAmount = null),
                expenses = emptyList(),
                today = today
            )
        )
        assertNull(
            service.calculateCurrentProgress(
                group = Group(id = "g1", currency = "EUR", budgetAmount = BigDecimal.ZERO),
                expenses = emptyList(),
                today = today
            )
        )
        assertNull(
            service.calculateCurrentProgress(
                group = Group(id = "g1", currency = "EUR", budgetAmount = BigDecimal("-10.00")),
                expenses = emptyList(),
                today = today
            )
        )
    }

    @Test
    fun `returns null when budgetAmount rounds to zero atomic units`() {
        val result = service.calculateProgress(
            budgetAmount = BigDecimal("0.001"),
            budgetCycle = BudgetCycle.TOTAL_TRIP,
            currency = "EUR",
            expenses = emptyList(),
            today = today
        )

        assertNull(result)
    }

    @Test
    fun `calculates ON_TRACK progress for TOTAL_TRIP budget below 80 percent`() {
        val group = Group(
            id = "g1",
            currency = "EUR",
            budgetAmount = BigDecimal("100.00"),
            budgetCycle = BudgetCycle.TOTAL_TRIP
        )
        val expenses = listOf(
            createExpense(id = "e1", groupAmount = 5000L, date = today.minusDays(2)),
            createExpense(id = "e2", groupAmount = 1000L, date = today.minusMonths(2))
        )

        val result = service.calculateCurrentProgress(group, expenses, today)

        assertNotNull(result)
        assertEquals(BudgetCycle.TOTAL_TRIP, result!!.budgetCycle)
        assertEquals(10000L, result.targetAmountCents)
        assertEquals(6000L, result.consumedAmountCents)
        assertEquals(4000L, result.remainingAmountCents)
        assertEquals(0L, result.overBudgetAmountCents)
        assertEquals(BigDecimal("60.00"), result.consumedPercentage)
        assertEquals(BigDecimal("0.6000"), result.progressRatio)
        assertEquals(BudgetPacingStatus.ON_TRACK, result.status)
        assertNull(result.targetYearMonth)
    }

    @Test
    fun `calculates APPROACHING_LIMIT progress at exact 80 percent threshold`() {
        val group = Group(
            id = "g1",
            currency = "EUR",
            budgetAmount = BigDecimal("100.00"),
            budgetCycle = BudgetCycle.TOTAL_TRIP
        )
        val expenses = listOf(createExpense(id = "e1", groupAmount = 8000L, date = today))

        val result = service.calculateCurrentProgress(group, expenses, today)

        assertNotNull(result)
        assertEquals(BigDecimal("80.00"), result!!.consumedPercentage)
        assertEquals(BudgetPacingStatus.APPROACHING_LIMIT, result.status)
    }

    @Test
    fun `clamps consumedPercentage to 99_99 and keeps APPROACHING_LIMIT when consumed is 1 cent below target`() {
        val group = Group(
            id = "g1",
            currency = "EUR",
            budgetAmount = BigDecimal("1000.00"),
            budgetCycle = BudgetCycle.TOTAL_TRIP
        )
        val expenses = listOf(createExpense(id = "e1", groupAmount = 99999L, date = today))

        val result = service.calculateCurrentProgress(group, expenses, today)

        assertNotNull(result)
        assertEquals(100000L, result!!.targetAmountCents)
        assertEquals(99999L, result.consumedAmountCents)
        assertEquals(1L, result.remainingAmountCents)
        assertEquals(0L, result.overBudgetAmountCents)
        assertEquals(BigDecimal("99.99"), result.consumedPercentage)
        assertEquals(BudgetPacingStatus.APPROACHING_LIMIT, result.status)
    }

    @Test
    fun `calculates OVER_BUDGET progress and overBudgetAmountCents when consumed reaches or exceeds 100 percent`() {
        val group = Group(
            id = "g1",
            currency = "EUR",
            budgetAmount = BigDecimal("100.00"),
            budgetCycle = BudgetCycle.TOTAL_TRIP
        )
        val expenses = listOf(createExpense(id = "e1", groupAmount = 12500L, date = today))

        val result = service.calculateCurrentProgress(group, expenses, today)

        assertNotNull(result)
        assertEquals(0L, result!!.remainingAmountCents)
        assertEquals(2500L, result.overBudgetAmountCents)
        assertEquals(BigDecimal("125.00"), result.consumedPercentage)
        assertEquals(BigDecimal("1.0000"), result.progressRatio)
        assertEquals(BudgetPacingStatus.OVER_BUDGET, result.status)
    }

    @Test
    fun `filters expenses to current calendar month and sets targetYearMonth when budgetCycle is MONTHLY`() {
        val group = Group(
            id = "g1",
            currency = "EUR",
            budgetAmount = BigDecimal("200.00"),
            budgetCycle = BudgetCycle.MONTHLY
        )
        val expenses = listOf(
            createExpense(id = "e-prev", groupAmount = 15000L, date = today.minusMonths(1)),
            createExpense(id = "e-curr", groupAmount = 5000L, date = today.withDayOfMonth(5))
        )

        val result = service.calculateCurrentProgress(group, expenses, today)

        assertNotNull(result)
        assertEquals(BudgetCycle.MONTHLY, result!!.budgetCycle)
        assertEquals(YearMonth.of(2026, 11), result.targetYearMonth)
        assertEquals(5000L, result.consumedAmountCents)
        assertEquals(15000L, result.remainingAmountCents)
        assertEquals(BudgetPacingStatus.ON_TRACK, result.status)
    }

    @Test
    fun `filters expenses to previous calendar month when budgetCycle is MONTHLY and period is LastMonth`() {
        val expenses = listOf(
            createExpense(id = "e-oct", groupAmount = 9000L, date = LocalDate.of(2026, 10, 14)),
            createExpense(id = "e-nov", groupAmount = 15000L, date = LocalDate.of(2026, 11, 2))
        )

        val result = service.calculateProgress(
            budgetAmount = BigDecimal("100.00"),
            budgetCycle = BudgetCycle.MONTHLY,
            currency = "EUR",
            expenses = expenses,
            period = SpendingInsightsPeriod.LastMonth,
            today = today
        )

        assertNotNull(result)
        assertEquals(YearMonth.of(2026, 10), result!!.targetYearMonth)
        assertEquals(9000L, result.consumedAmountCents)
        assertEquals(BigDecimal("90.00"), result.consumedPercentage)
        assertEquals(BudgetPacingStatus.APPROACHING_LIMIT, result.status)
    }

    @Test
    fun `excludes cancelled and future scheduled expenses and includes effective add-ons`() {
        val group = Group(
            id = "g1",
            currency = "EUR",
            budgetAmount = BigDecimal("100.00"),
            budgetCycle = BudgetCycle.TOTAL_TRIP
        )
        val expenses = listOf(
            createExpense(
                id = "e-valid",
                groupAmount = 4000L,
                date = today,
                addOns = listOf(
                    AddOn(
                        type = AddOnType.TIP,
                        mode = AddOnMode.ON_TOP,
                        groupAmountCents = 500L
                    )
                )
            ),
            createExpense(
                id = "e-cancelled",
                groupAmount = 5000L,
                paymentStatus = PaymentStatus.CANCELLED,
                date = today
            ),
            createExpense(
                id = "e-future",
                groupAmount = 5000L,
                paymentStatus = PaymentStatus.SCHEDULED,
                dueDate = today.plusDays(1),
                date = today
            )
        )

        val result = service.calculateCurrentProgress(group, expenses, today)

        assertNotNull(result)
        assertEquals(4500L, result!!.consumedAmountCents)
        assertEquals(BigDecimal("45.00"), result.consumedPercentage)
    }

    @Test
    fun `handles zero-decimal currencies like JPY using BigDecimal without precision loss`() {
        val group = Group(
            id = "g1",
            currency = "JPY",
            budgetAmount = BigDecimal("10000"),
            budgetCycle = BudgetCycle.TOTAL_TRIP
        )
        val expenses = listOf(createExpense(id = "e1", groupAmount = 8500L, date = today))

        val result = service.calculateCurrentProgress(group, expenses, today)

        assertNotNull(result)
        assertEquals(10000L, result!!.targetAmountCents)
        assertEquals(8500L, result.consumedAmountCents)
        assertEquals(1500L, result.remainingAmountCents)
        assertEquals(BigDecimal("85.00"), result.consumedPercentage)
        assertEquals(BudgetPacingStatus.APPROACHING_LIMIT, result.status)
    }

    @Test
    fun `interface default parameter overloads resolve with default date and AllTime period`() {
        assertNull(service.calculateCurrentProgress(group = null, expenses = emptyList()))
        assertNull(
            service.calculateProgress(
                budgetAmount = null,
                budgetCycle = BudgetCycle.TOTAL_TRIP,
                currency = "EUR",
                expenses = emptyList()
            )
        )
        assertNull(service.calculateMemberProgress(group = null, expenses = emptyList(), memberId = "u1"))
    }

    @Test
    fun `calculateMemberProgress divides budget equally and sums member splits`() {
        val group = Group(
            id = "g1",
            currency = "EUR",
            members = listOf("u1", "u2"),
            budgetAmount = BigDecimal("100.00"),
            budgetCycle = BudgetCycle.TOTAL_TRIP
        )
        val expenses = listOf(
            Expense(
                id = "e1",
                sourceAmount = 6000L,
                groupAmount = 6000L,
                operationDate = today.atStartOfDay(),
                splits = listOf(
                    ExpenseSplit(userId = "u1", amountCents = 4500L),
                    ExpenseSplit(userId = "u2", amountCents = 1500L)
                )
            )
        )

        val u1Progress = service.calculateMemberProgress(group, expenses, "u1", today)
        val u2Progress = service.calculateMemberProgress(group, expenses, "u2", today)

        assertNotNull(u1Progress)
        assertEquals(BigDecimal("50.00"), u1Progress!!.targetAmount)
        assertEquals(5000L, u1Progress.targetAmountCents)
        assertEquals(4500L, u1Progress.consumedAmountCents)
        assertEquals(BudgetPacingStatus.APPROACHING_LIMIT, u1Progress.status)

        assertNotNull(u2Progress)
        assertEquals(1500L, u2Progress!!.consumedAmountCents)
        assertEquals(BudgetPacingStatus.ON_TRACK, u2Progress.status)
    }

    private fun createExpense(
        id: String,
        groupAmount: Long,
        paymentStatus: PaymentStatus = PaymentStatus.FINISHED,
        date: LocalDate = today,
        dueDate: LocalDate? = null,
        addOns: List<AddOn> = emptyList()
    ): Expense = Expense(
        id = id,
        groupId = "g1",
        groupAmount = groupAmount,
        paymentStatus = paymentStatus,
        operationDate = date.atTime(12, 0),
        dueDate = dueDate?.atTime(12, 0),
        addOns = addOns
    )
}
