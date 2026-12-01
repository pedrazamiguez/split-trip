package es.pedrazamiguez.splittrip.core.designsystem.presentation.mapper

import es.pedrazamiguez.splittrip.core.common.provider.LocaleProvider
import es.pedrazamiguez.splittrip.core.common.provider.ResourceProvider
import es.pedrazamiguez.splittrip.core.designsystem.R
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.chip.PassportTagStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.BudgetPacingStatus
import es.pedrazamiguez.splittrip.domain.model.GroupBudgetProgress
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import java.time.YearMonth
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BudgetPacingUiMapperTest {

    private val localeProvider = object : LocaleProvider {
        override fun getCurrentLocale(): Locale = Locale.US
    }
    private val resourceProvider = mockk<ResourceProvider> {
        every { getString(R.string.budget_pacing_cycle_total_title) } returns "Total budget"
        every { getString(R.string.budget_pacing_cycle_monthly_title) } returns "Monthly budget"
        every {
            getString(R.string.budget_pacing_cycle_monthly_with_month_title, any())
        } answers {
            val args = secondArg<Array<Any>>()
            "Monthly budget (${args[0]})"
        }
        every { getString(R.string.budget_pacing_status_on_track) } returns "On track"
        every { getString(R.string.budget_pacing_status_approaching_limit) } returns "Approaching limit"
        every { getString(R.string.budget_pacing_status_over_budget) } returns "Over budget"
        every { getString(R.string.budget_pacing_consumed_of_target, any(), any()) } answers {
            val args = secondArg<Array<Any>>()
            "${args[0]} of ${args[1]}"
        }
        every { getString(R.string.budget_pacing_percentage, any()) } answers {
            val args = secondArg<Array<Any>>()
            "${args[0]}%"
        }
        every { getString(R.string.budget_pacing_remaining, any()) } answers {
            val args = secondArg<Array<Any>>()
            "${args[0]} remaining"
        }
        every { getString(R.string.budget_pacing_over_by, any()) } answers {
            val args = secondArg<Array<Any>>()
            "Over by ${args[0]}"
        }
        every { getString(R.string.budget_pacing_limit_reached) } returns "Budget limit reached"
    }

    private val mapper = BudgetPacingUiMapper(
        formattingHelper = FormattingHelper(localeProvider),
        resourceProvider = resourceProvider
    )

    @Test
    fun `returns null when GroupBudgetProgress is null`() {
        assertNull(mapper.map(null))
    }

    @Test
    fun `maps ON_TRACK progress to PassportTagStyle SUCCESS and remaining budget copy`() {
        val progress = GroupBudgetProgress(
            budgetCycle = BudgetCycle.TOTAL_TRIP,
            currency = "USD",
            targetAmount = BigDecimal("100.00"),
            targetAmountCents = 10000L,
            consumedAmountCents = 4000L,
            remainingAmountCents = 6000L,
            overBudgetAmountCents = 0L,
            consumedPercentage = BigDecimal("40.00"),
            progressRatio = BigDecimal("0.4000"),
            status = BudgetPacingStatus.ON_TRACK
        )

        val result = mapper.map(progress)

        assertNotNull(result)
        assertEquals("Total budget", result!!.cycleTitle)
        assertEquals("On track", result.statusBadgeText)
        assertEquals(PassportTagStyle.SUCCESS, result.statusTagStyle)
        assertEquals("40%", result.formattedPercentage)
        assertTrue(result.supportingStatusText.endsWith("remaining"))
        assertEquals(0.4f, result.progress)
    }

    @Test
    fun `maps APPROACHING_LIMIT progress to PassportTagStyle WARNING`() {
        val progress = GroupBudgetProgress(
            budgetCycle = BudgetCycle.TOTAL_TRIP,
            currency = "USD",
            targetAmount = BigDecimal("100.00"),
            targetAmountCents = 10000L,
            consumedAmountCents = 8500L,
            remainingAmountCents = 1500L,
            overBudgetAmountCents = 0L,
            consumedPercentage = BigDecimal("85.00"),
            progressRatio = BigDecimal("0.8500"),
            status = BudgetPacingStatus.APPROACHING_LIMIT
        )

        val result = mapper.map(progress)

        assertNotNull(result)
        assertEquals("Approaching limit", result!!.statusBadgeText)
        assertEquals(PassportTagStyle.WARNING, result.statusTagStyle)
        assertEquals("85%", result.formattedPercentage)
        assertEquals(0.85f, result.progress)
    }

    @Test
    fun `maps OVER_BUDGET progress to PassportTagStyle ERROR with exceeded amount copy`() {
        val progress = GroupBudgetProgress(
            budgetCycle = BudgetCycle.TOTAL_TRIP,
            currency = "USD",
            targetAmount = BigDecimal("100.00"),
            targetAmountCents = 10000L,
            consumedAmountCents = 12000L,
            remainingAmountCents = 0L,
            overBudgetAmountCents = 2000L,
            consumedPercentage = BigDecimal("120.00"),
            progressRatio = BigDecimal("1.0000"),
            status = BudgetPacingStatus.OVER_BUDGET
        )

        val result = mapper.map(progress)

        assertNotNull(result)
        assertEquals("Over budget", result!!.statusBadgeText)
        assertEquals(PassportTagStyle.ERROR, result.statusTagStyle)
        assertTrue(result.supportingStatusText.startsWith("Over by"))
        assertEquals(1f, result.progress)
    }

    @Test
    fun `maps MONTHLY progress with targetYearMonth into localized month title`() {
        val progress = GroupBudgetProgress(
            budgetCycle = BudgetCycle.MONTHLY,
            currency = "USD",
            targetAmount = BigDecimal("500.00"),
            targetAmountCents = 50000L,
            consumedAmountCents = 50000L,
            remainingAmountCents = 0L,
            overBudgetAmountCents = 0L,
            consumedPercentage = BigDecimal("100.00"),
            progressRatio = BigDecimal("1.0000"),
            status = BudgetPacingStatus.OVER_BUDGET,
            targetYearMonth = YearMonth.of(2026, 11)
        )

        val result = mapper.map(progress)

        assertNotNull(result)
        assertTrue(result!!.cycleTitle.startsWith("Monthly budget ("))
        assertEquals("Budget limit reached", result.supportingStatusText)
    }
}
