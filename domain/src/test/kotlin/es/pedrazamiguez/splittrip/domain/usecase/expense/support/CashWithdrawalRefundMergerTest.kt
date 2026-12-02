package es.pedrazamiguez.splittrip.domain.usecase.expense.support

import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.model.CashTranche
import es.pedrazamiguez.splittrip.domain.model.CashWithdrawal
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CashWithdrawalRefundMergerTest {

    private val groupId = "group-1"
    private val currency = "THB"

    private fun withdrawal(
        id: String,
        scope: PayerType = PayerType.GROUP,
        withdrawnBy: String = "user-1",
        subunitId: String? = null,
        remaining: Long = 0L,
        amountWithdrawn: Long = 10_000L,
        groupId: String = this.groupId,
        currency: String = this.currency,
        createdAt: LocalDateTime? = LocalDateTime.of(2026, 1, 10, 12, 0)
    ) = CashWithdrawal(
        id = id,
        groupId = groupId,
        withdrawnBy = withdrawnBy,
        withdrawalScope = scope,
        subunitId = subunitId,
        amountWithdrawn = amountWithdrawn,
        remainingAmount = remaining,
        currency = currency,
        createdAt = createdAt
    )

    @Nested
    inner class SumRefundsByWithdrawalId {

        @Test
        fun `aggregates amounts per withdrawalId and ignores blank or non-positive tranches`() {
            val result = CashWithdrawalRefundMerger.sumRefundsByWithdrawalId(
                listOf(
                    CashTranche(withdrawalId = "w-1", amountConsumed = 200L),
                    CashTranche(withdrawalId = "w-1", amountConsumed = 300L),
                    CashTranche(withdrawalId = "w-2", amountConsumed = 500L),
                    CashTranche(withdrawalId = "", amountConsumed = 100L),
                    CashTranche(withdrawalId = "   ", amountConsumed = 100L),
                    CashTranche(withdrawalId = "w-3", amountConsumed = 0L),
                    CashTranche(withdrawalId = "w-4", amountConsumed = -50L)
                )
            )

            assertEquals(mapOf("w-1" to 500L, "w-2" to 500L), result)
        }
    }

    @Nested
    inner class MatchesExactScope {

        @Test
        fun `matches GROUP, USER, and SUBUNIT scopes accurately`() {
            val groupW = withdrawal("w-g", scope = PayerType.GROUP)
            val userW = withdrawal("w-u", scope = PayerType.USER, withdrawnBy = "u-1")
            val subunitW = withdrawal("w-s", scope = PayerType.SUBUNIT, subunitId = "s-1")

            assertTrue(CashWithdrawalRefundMerger.matchesExactScope(groupW, PayerType.GROUP, null))
            assertFalse(CashWithdrawalRefundMerger.matchesExactScope(userW, PayerType.GROUP, null))

            assertTrue(CashWithdrawalRefundMerger.matchesExactScope(userW, PayerType.USER, "u-1"))
            assertFalse(CashWithdrawalRefundMerger.matchesExactScope(userW, PayerType.USER, "u-2"))
            assertFalse(CashWithdrawalRefundMerger.matchesExactScope(userW, PayerType.USER, null))
            assertFalse(CashWithdrawalRefundMerger.matchesExactScope(userW, PayerType.USER, " "))

            assertTrue(CashWithdrawalRefundMerger.matchesExactScope(subunitW, PayerType.SUBUNIT, "s-1"))
            assertFalse(CashWithdrawalRefundMerger.matchesExactScope(subunitW, PayerType.SUBUNIT, "s-2"))
            assertFalse(CashWithdrawalRefundMerger.matchesExactScope(subunitW, PayerType.SUBUNIT, null))
            assertFalse(CashWithdrawalRefundMerger.matchesExactScope(subunitW, PayerType.SUBUNIT, ""))
        }
    }

    @Nested
    inner class MergeForExactScope {

        @Test
        fun `returns availableWithdrawals unchanged when refund map is empty`() {
            val available = listOf(withdrawal("w-1", remaining = 4000L))
            val result = CashWithdrawalRefundMerger.mergeForExactScope(
                availableWithdrawals = available,
                refundedWithdrawals = emptyList(),
                refundByWithdrawalId = emptyMap(),
                groupId = groupId,
                currency = currency,
                scope = PayerType.GROUP,
                scopeOwnerId = null
            )
            assertEquals(available, result)
        }

        @Test
        fun `tops up available, caps at amountWithdrawn, restores depleted, and sorts oldest-first`() {
            val w1 = withdrawal(
                id = "w-1",
                remaining = 2000L,
                amountWithdrawn = 5000L,
                createdAt = LocalDateTime.of(2026, 1, 12, 10, 0)
            )
            val wUnrefunded = withdrawal(
                id = "w-2",
                remaining = 3000L,
                amountWithdrawn = 5000L,
                createdAt = LocalDateTime.of(2026, 1, 13, 10, 0)
            )
            val wDepletedOldest = withdrawal(
                id = "w-0",
                remaining = 0L,
                amountWithdrawn = 0L,
                createdAt = LocalDateTime.of(2026, 1, 10, 10, 0)
            )
            val wNullDate = withdrawal(
                id = "w-null",
                remaining = 0L,
                amountWithdrawn = 4000L,
                createdAt = null
            )

            val result = CashWithdrawalRefundMerger.mergeForExactScope(
                availableWithdrawals = listOf(w1, wUnrefunded),
                refundedWithdrawals = listOf(
                    w1, // already in available
                    wDepletedOldest,
                    wNullDate,
                    withdrawal("w-other-group", groupId = "other", remaining = 0L),
                    withdrawal("w-other-curr", currency = "USD", remaining = 0L),
                    withdrawal("w-other-scope", scope = PayerType.USER, withdrawnBy = "u-1", remaining = 0L),
                    withdrawal("w-no-refund", remaining = 0L)
                ),
                refundByWithdrawalId = mapOf(
                    "w-1" to 4000L, // 2000 + 4000 = 6000 -> capped at 5000
                    "w-0" to 1500L, // amountWithdrawn == 0 -> uncapped 1500
                    "w-null" to 1000L,
                    "w-other-group" to 1000L,
                    "w-other-curr" to 1000L,
                    "w-other-scope" to 1000L
                ),
                groupId = groupId,
                currency = currency,
                scope = PayerType.GROUP,
                scopeOwnerId = null
            )

            assertEquals(listOf("w-0", "w-1", "w-2", "w-null"), result.map { it.id })
            assertEquals(1500L, result[0].remainingAmount)
            assertEquals(5000L, result[1].remainingAmount)
            assertEquals(3000L, result[2].remainingAmount)
            assertEquals(1000L, result[3].remainingAmount)
        }
    }

    @Nested
    inner class MergeForPriorityScope {

        @Test
        fun `USER priority keeps personal withdrawals before GROUP fallback`() {
            val userAvailable = withdrawal("w-u1", scope = PayerType.USER, withdrawnBy = "u-1", remaining = 1000L)
            val userDepleted = withdrawal("w-u0", scope = PayerType.USER, withdrawnBy = "u-1", remaining = 0L)
            val groupAvailable = withdrawal("w-g1", scope = PayerType.GROUP, remaining = 2000L)
            val groupDepleted = withdrawal("w-g0", scope = PayerType.GROUP, remaining = 0L)

            val result = CashWithdrawalRefundMerger.mergeForPriorityScope(
                availableWithdrawals = listOf(userAvailable, groupAvailable),
                refundedWithdrawals = listOf(userDepleted, groupDepleted),
                refundByWithdrawalId = mapOf("w-u0" to 500L, "w-g0" to 700L),
                groupId = groupId,
                currency = currency,
                payerType = PayerType.USER,
                payerId = "u-1"
            )

            assertEquals(listOf("w-u1", "w-u0", "w-g1", "w-g0"), result.map { it.id })
        }
    }
}
