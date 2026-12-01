package es.pedrazamiguez.splittrip.domain.service.impl

import es.pedrazamiguez.splittrip.domain.constant.DomainConstants
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.BudgetPacingStatus
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import es.pedrazamiguez.splittrip.domain.model.Expense
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.GroupBudgetProgress
import es.pedrazamiguez.splittrip.domain.model.SpendingInsightsPeriod
import es.pedrazamiguez.splittrip.domain.service.AddOnCalculationService
import es.pedrazamiguez.splittrip.domain.service.GroupBudgetPacingService
import es.pedrazamiguez.splittrip.domain.usecase.balance.support.convertSplitToGroupCurrency
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.util.Currency

class GroupBudgetPacingServiceImpl(
    private val addOnCalculationService: AddOnCalculationService
) : GroupBudgetPacingService {

    override fun calculateCurrentProgress(
        group: Group?,
        expenses: List<Expense>,
        today: LocalDate
    ): GroupBudgetProgress? {
        if (group == null) return null
        return calculateProgress(
            budgetAmount = group.budgetAmount,
            budgetCycle = group.budgetCycle,
            currency = group.currency,
            expenses = expenses,
            period = SpendingInsightsPeriod.AllTime,
            today = today
        )
    }

    @Suppress("LongParameterList")
    override fun calculateProgress(
        budgetAmount: BigDecimal?,
        budgetCycle: BudgetCycle,
        currency: String,
        expenses: List<Expense>,
        period: SpendingInsightsPeriod,
        today: LocalDate
    ): GroupBudgetProgress? {
        if (budgetAmount == null || budgetAmount <= BigDecimal.ZERO) return null

        val decimalDigits = resolveDecimalDigits(currency)
        val targetAmountCents = budgetAmount
            .movePointRight(decimalDigits)
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()
        if (targetAmountCents <= 0L) return null

        val targetYearMonth = resolveTargetYearMonth(budgetCycle, period, today)
        val consumedAmountCents = calculateConsumedAmountCents(expenses, targetYearMonth, today)
        return buildBudgetProgress(
            budgetAmount = budgetAmount,
            budgetCycle = budgetCycle,
            currency = currency,
            targetAmountCents = targetAmountCents,
            consumedAmountCents = consumedAmountCents,
            targetYearMonth = targetYearMonth
        )
    }

    override fun calculateMemberProgress(
        group: Group?,
        expenses: List<Expense>,
        memberId: String,
        today: LocalDate
    ): GroupBudgetProgress? {
        if (group == null || memberId.isBlank() || group.members.isEmpty()) return null
        if (memberId !in group.members) return null
        val groupBudgetAmount = group.budgetAmount ?: return null
        if (groupBudgetAmount <= BigDecimal.ZERO) return null

        val decimalDigits = resolveDecimalDigits(group.currency)
        val memberTargetAmount = groupBudgetAmount.divide(
            BigDecimal.valueOf(group.members.size.toLong()),
            decimalDigits,
            RoundingMode.HALF_UP
        )
        val targetAmountCents = memberTargetAmount
            .movePointRight(decimalDigits)
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()
        if (targetAmountCents <= 0L) return null

        val targetYearMonth = resolveTargetYearMonth(group.budgetCycle, SpendingInsightsPeriod.AllTime, today)
        val consumedAmountCents = calculateMemberConsumedAmountCents(
            expenses = expenses,
            memberId = memberId,
            targetYearMonth = targetYearMonth,
            today = today
        )
        return buildBudgetProgress(
            budgetAmount = memberTargetAmount,
            budgetCycle = group.budgetCycle,
            currency = group.currency,
            targetAmountCents = targetAmountCents,
            consumedAmountCents = consumedAmountCents,
            targetYearMonth = targetYearMonth
        )
    }

    @Suppress("LongParameterList")
    private fun buildBudgetProgress(
        budgetAmount: BigDecimal,
        budgetCycle: BudgetCycle,
        currency: String,
        targetAmountCents: Long,
        consumedAmountCents: Long,
        targetYearMonth: YearMonth?
    ): GroupBudgetProgress {
        val remainingAmountCents = (targetAmountCents - consumedAmountCents).coerceAtLeast(0L)
        val overBudgetAmountCents = (consumedAmountCents - targetAmountCents).coerceAtLeast(0L)
        val consumedPercentage = calculateConsumedPercentage(consumedAmountCents, targetAmountCents)
        val progressRatio = BigDecimal.valueOf(consumedAmountCents)
            .divide(BigDecimal.valueOf(targetAmountCents), PROGRESS_RATIO_SCALE, RoundingMode.HALF_UP)
            .coerceIn(
                BigDecimal.ZERO.setScale(PROGRESS_RATIO_SCALE),
                BigDecimal.ONE.setScale(PROGRESS_RATIO_SCALE)
            )
        val status = resolveStatus(consumedAmountCents, targetAmountCents, consumedPercentage)

        return GroupBudgetProgress(
            budgetCycle = budgetCycle,
            currency = currency,
            targetAmount = budgetAmount,
            targetAmountCents = targetAmountCents,
            consumedAmountCents = consumedAmountCents,
            remainingAmountCents = remainingAmountCents,
            overBudgetAmountCents = overBudgetAmountCents,
            consumedPercentage = consumedPercentage,
            progressRatio = progressRatio,
            status = status,
            targetYearMonth = targetYearMonth
        )
    }

    private fun resolveDecimalDigits(currency: String): Int =
        runCatching { Currency.getInstance(currency).defaultFractionDigits }
            .getOrDefault(DomainConstants.DEFAULT_DECIMAL_PLACES)
            .takeIf { it >= 0 } ?: DomainConstants.DEFAULT_DECIMAL_PLACES

    private fun resolveTargetYearMonth(
        budgetCycle: BudgetCycle,
        period: SpendingInsightsPeriod,
        today: LocalDate
    ): YearMonth? = when (budgetCycle) {
        BudgetCycle.TOTAL_TRIP -> null
        BudgetCycle.MONTHLY -> when (period) {
            SpendingInsightsPeriod.LastMonth -> YearMonth.from(today).minusMonths(1)
            else -> YearMonth.from(today)
        }
    }

    private fun filterCycleExpenses(
        expenses: List<Expense>,
        targetYearMonth: YearMonth?,
        today: LocalDate
    ): List<Expense> {
        val eligibleExpenses = expenses.filter { expense ->
            val isCancelled = expense.paymentStatus == PaymentStatus.CANCELLED
            val isFutureScheduled = expense.paymentStatus == PaymentStatus.SCHEDULED &&
                expense.dueDate?.toLocalDate()?.isAfter(today) == true
            !isCancelled && !isFutureScheduled
        }
        return if (targetYearMonth == null) {
            eligibleExpenses
        } else {
            eligibleExpenses.filter { expense ->
                expense.effectiveDate?.toLocalDate()?.let { YearMonth.from(it) == targetYearMonth } == true
            }
        }
    }

    private fun calculateConsumedAmountCents(
        expenses: List<Expense>,
        targetYearMonth: YearMonth?,
        today: LocalDate
    ): Long = filterCycleExpenses(expenses, targetYearMonth, today).sumOf { expense ->
        addOnCalculationService
            .calculateEffectiveGroupAmount(expense.groupAmount, expense.addOns)
            .coerceAtLeast(0L)
    }

    private fun calculateMemberConsumedAmountCents(
        expenses: List<Expense>,
        memberId: String,
        targetYearMonth: YearMonth?,
        today: LocalDate
    ): Long = filterCycleExpenses(expenses, targetYearMonth, today).sumOf { expense ->
        val effectiveGroupAmount = addOnCalculationService
            .calculateEffectiveGroupAmount(expense.groupAmount, expense.addOns)
            .coerceAtLeast(0L)
        expense.splits
            .filter { !it.isExcluded && it.userId == memberId }
            .sumOf { split ->
                convertSplitToGroupCurrency(
                    splitAmountCents = split.amountCents,
                    sourceAmount = expense.sourceAmount,
                    groupAmount = effectiveGroupAmount
                ).coerceAtLeast(0L)
            }
    }

    private fun calculateConsumedPercentage(
        consumedAmountCents: Long,
        targetAmountCents: Long
    ): BigDecimal {
        val rawPercentage = BigDecimal.valueOf(consumedAmountCents)
            .multiply(PERCENT_MULTIPLIER)
            .divide(
                BigDecimal.valueOf(targetAmountCents),
                DomainConstants.DEFAULT_DECIMAL_PLACES,
                RoundingMode.HALF_UP
            )
        return if (consumedAmountCents < targetAmountCents && rawPercentage >= OVER_BUDGET_THRESHOLD) {
            MAX_BELOW_TARGET_PERCENTAGE
        } else {
            rawPercentage
        }
    }

    private fun resolveStatus(
        consumedAmountCents: Long,
        targetAmountCents: Long,
        consumedPercentage: BigDecimal
    ): BudgetPacingStatus = when {
        consumedAmountCents >= targetAmountCents || consumedPercentage >= OVER_BUDGET_THRESHOLD ->
            BudgetPacingStatus.OVER_BUDGET
        consumedPercentage >= APPROACHING_LIMIT_THRESHOLD ->
            BudgetPacingStatus.APPROACHING_LIMIT
        else -> BudgetPacingStatus.ON_TRACK
    }

    private companion object {
        private const val PROGRESS_RATIO_SCALE = 4
        private val PERCENT_MULTIPLIER = BigDecimal("100")
        private val APPROACHING_LIMIT_THRESHOLD = BigDecimal("80.00")
        private val OVER_BUDGET_THRESHOLD = BigDecimal("100.00")
        private val MAX_BELOW_TARGET_PERCENTAGE = BigDecimal("99.99")
    }
}
