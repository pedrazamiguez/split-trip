package es.pedrazamiguez.splittrip.domain.model

import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.BudgetPacingStatus
import java.math.BigDecimal
import java.time.YearMonth

data class GroupBudgetProgress(
    val budgetCycle: BudgetCycle,
    val currency: String,
    val targetAmount: BigDecimal,
    val targetAmountCents: Long,
    val consumedAmountCents: Long,
    val remainingAmountCents: Long,
    val overBudgetAmountCents: Long,
    val consumedPercentage: BigDecimal,
    val progressRatio: BigDecimal,
    val status: BudgetPacingStatus,
    val targetYearMonth: YearMonth? = null
)
