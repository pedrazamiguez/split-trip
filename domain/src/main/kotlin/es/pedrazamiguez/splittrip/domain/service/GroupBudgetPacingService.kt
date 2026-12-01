package es.pedrazamiguez.splittrip.domain.service

import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.model.Expense
import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.GroupBudgetProgress
import es.pedrazamiguez.splittrip.domain.model.SpendingInsightsPeriod
import java.math.BigDecimal
import java.time.LocalDate

interface GroupBudgetPacingService {
    fun calculateCurrentProgress(
        group: Group?,
        expenses: List<Expense>,
        today: LocalDate = LocalDate.now()
    ): GroupBudgetProgress?

    @Suppress("LongParameterList")
    fun calculateProgress(
        budgetAmount: BigDecimal?,
        budgetCycle: BudgetCycle,
        currency: String,
        expenses: List<Expense>,
        period: SpendingInsightsPeriod = SpendingInsightsPeriod.AllTime,
        today: LocalDate = LocalDate.now()
    ): GroupBudgetProgress?

    fun calculateMemberProgress(
        group: Group?,
        expenses: List<Expense>,
        memberId: String,
        today: LocalDate = LocalDate.now()
    ): GroupBudgetProgress?
}
