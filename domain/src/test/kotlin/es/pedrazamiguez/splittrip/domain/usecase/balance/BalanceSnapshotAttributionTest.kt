package es.pedrazamiguez.splittrip.domain.usecase.balance

import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.model.CashWithdrawal
import es.pedrazamiguez.splittrip.domain.model.Contribution
import es.pedrazamiguez.splittrip.domain.model.Subunit
import es.pedrazamiguez.splittrip.domain.service.impl.AddOnCalculationServiceImpl
import es.pedrazamiguez.splittrip.domain.usecase.balance.strategy.StandardContributionAttributionStrategy
import es.pedrazamiguez.splittrip.domain.usecase.balance.support.attributeRemainingByScope
import es.pedrazamiguez.splittrip.domain.usecase.balance.support.attributeWithdrawals
import es.pedrazamiguez.splittrip.domain.usecase.balance.support.balanceDistributeBySnapshot
import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BalanceSnapshotAttributionTest {

    private val addOnCalculationService = AddOnCalculationServiceImpl()

    @Test
    fun `balanceDistributeBySnapshot distributes equally with exact remainder when all weights are equal`() {
        val result = balanceDistributeBySnapshot(
            totalAmount = 1000L,
            memberSharesSnapshot = mapOf(
                "user-1" to BigDecimal.ONE,
                "user-2" to BigDecimal.ONE,
                "user-3" to BigDecimal.ONE
            )
        )

        assertEquals(
            mapOf(
                "user-1" to 334L,
                "user-2" to 333L,
                "user-3" to 333L
            ),
            result
        )
    }

    @Test
    fun `balanceDistributeBySnapshot distributes proportionally by BigDecimal weights when weights differ`() {
        val result = balanceDistributeBySnapshot(
            totalAmount = 1000L,
            memberSharesSnapshot = mapOf(
                "user-1" to BigDecimal("0.60"),
                "user-2" to BigDecimal("0.40")
            )
        )

        assertEquals(
            mapOf(
                "user-1" to 600L,
                "user-2" to 400L
            ),
            result
        )
    }

    @Test
    fun `StandardContributionAttributionStrategy uses memberSharesSnapshot after member removal`() {
        val historicalContribution = Contribution(
            id = "contrib-1",
            userId = "user-1",
            contributionScope = PayerType.GROUP,
            amount = 10000L,
            memberSharesSnapshot = mapOf(
                "user-1" to BigDecimal.ONE,
                "user-2" to BigDecimal.ONE,
                "user-3" to BigDecimal.ONE,
                "user-4" to BigDecimal.ONE
            )
        )

        val result = StandardContributionAttributionStrategy.attribute(
            contributions = listOf(historicalContribution),
            subunitMap = emptyMap(),
            groupMemberIds = listOf("user-1", "user-2", "user-3")
        )

        assertEquals(
            mapOf(
                "user-1" to 2500L,
                "user-2" to 2500L,
                "user-3" to 2500L,
                "user-4" to 2500L
            ),
            result
        )
    }

    private fun historicalGroupWithdrawal() = CashWithdrawal(
        id = "wd-group",
        withdrawnBy = "user-1",
        withdrawalScope = PayerType.GROUP,
        amountWithdrawn = 10000L,
        remainingAmount = 4000L,
        deductedBaseAmount = 10000L,
        currency = "EUR",
        memberSharesSnapshot = mapOf(
            "user-1" to BigDecimal.ONE,
            "user-2" to BigDecimal.ONE,
            "user-3" to BigDecimal.ONE,
            "user-4" to BigDecimal.ONE
        )
    )

    private fun historicalSubunitWithdrawal() = CashWithdrawal(
        id = "wd-sub",
        withdrawnBy = "user-1",
        withdrawalScope = PayerType.SUBUNIT,
        subunitId = "sub-1",
        amountWithdrawn = 1000L,
        remainingAmount = 500L,
        deductedBaseAmount = 1000L,
        currency = "EUR",
        memberSharesSnapshot = mapOf(
            "user-1" to BigDecimal("0.5"),
            "user-2" to BigDecimal("0.3"),
            "user-4" to BigDecimal("0.2")
        )
    )

    private fun rescaledSubunit() = Subunit(
        id = "sub-1",
        groupId = "group-1",
        name = "Couple + Friend",
        memberIds = listOf("user-1", "user-2"),
        memberShares = mapOf(
            "user-1" to BigDecimal("0.625"),
            "user-2" to BigDecimal("0.375")
        )
    )

    @Test
    fun `attributeWithdrawals uses memberSharesSnapshot over current members and subunit shares`() {
        val withdrawalResult = attributeWithdrawals(
            withdrawals = listOf(historicalGroupWithdrawal(), historicalSubunitWithdrawal()),
            subunitMap = mapOf("sub-1" to rescaledSubunit()),
            groupMemberIds = listOf("user-1", "user-2", "user-3"),
            addOnCalculationService = addOnCalculationService
        )

        assertEquals(
            mapOf(
                "user-1" to 3000L,
                "user-2" to 2800L,
                "user-3" to 2500L,
                "user-4" to 2700L
            ),
            withdrawalResult.groupCurrencyMap
        )
    }

    @Test
    fun `attributeRemainingByScope uses memberSharesSnapshot over current members and subunit shares`() {
        val remainingResult = attributeRemainingByScope(
            withdrawals = listOf(historicalGroupWithdrawal(), historicalSubunitWithdrawal()),
            subunitMap = mapOf("sub-1" to rescaledSubunit()),
            groupMemberIds = listOf("user-1", "user-2", "user-3")
        )

        assertEquals(
            mapOf(
                "user-1" to 1250L,
                "user-2" to 1150L,
                "user-3" to 1000L,
                "user-4" to 1100L
            ),
            remainingResult.groupCurrencyMap
        )
    }
}
