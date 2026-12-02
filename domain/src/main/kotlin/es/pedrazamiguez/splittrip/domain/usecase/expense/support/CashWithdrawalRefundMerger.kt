package es.pedrazamiguez.splittrip.domain.usecase.expense.support

import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.model.CashTranche
import es.pedrazamiguez.splittrip.domain.model.CashWithdrawal

/**
 * Merges virtually refunded [CashTranche] amounts back into available [CashWithdrawal] lists
 * for read-only edit-mode pool discovery and cash rate previews.
 *
 * Mirrors [es.pedrazamiguez.splittrip.domain.usecase.expense.strategy.UpdateExpensePersistStrategy]
 * refund-before-FIFO behavior in memory without mutating persisted withdrawals.
 */
internal object CashWithdrawalRefundMerger {

    fun sumRefundsByWithdrawalId(refundedTranches: List<CashTranche>): Map<String, Long> =
        refundedTranches
            .asSequence()
            .filter { it.withdrawalId.isNotBlank() && it.amountConsumed > 0L }
            .groupBy { it.withdrawalId }
            .mapValues { (_, tranches) -> tranches.sumOf { it.amountConsumed } }

    fun matchesExactScope(
        withdrawal: CashWithdrawal,
        scope: PayerType,
        scopeOwnerId: String?
    ): Boolean = when (scope) {
        PayerType.GROUP -> withdrawal.withdrawalScope == PayerType.GROUP
        PayerType.USER ->
            !scopeOwnerId.isNullOrBlank() &&
                withdrawal.withdrawalScope == PayerType.USER &&
                withdrawal.withdrawnBy == scopeOwnerId
        PayerType.SUBUNIT ->
            !scopeOwnerId.isNullOrBlank() &&
                withdrawal.withdrawalScope == PayerType.SUBUNIT &&
                withdrawal.subunitId == scopeOwnerId
    }

    fun mergeForExactScope(
        availableWithdrawals: List<CashWithdrawal>,
        refundedWithdrawals: List<CashWithdrawal>,
        refundByWithdrawalId: Map<String, Long>,
        groupId: String,
        currency: String,
        scope: PayerType,
        scopeOwnerId: String?
    ): List<CashWithdrawal> {
        if (refundByWithdrawalId.isEmpty()) return availableWithdrawals

        val existingIds = availableWithdrawals.mapTo(HashSet()) { it.id }

        val updatedAvailable = availableWithdrawals.map { withdrawal ->
            val refund = refundByWithdrawalId[withdrawal.id] ?: 0L
            if (refund > 0L) {
                withdrawal.copy(remainingAmount = cappedRemaining(withdrawal, refund))
            } else {
                withdrawal
            }
        }

        val restoredDepleted = refundedWithdrawals.mapNotNull { withdrawal ->
            restoreIfEligible(
                withdrawal = withdrawal,
                existingIds = existingIds,
                refundByWithdrawalId = refundByWithdrawalId,
                groupId = groupId,
                currency = currency,
                scope = scope,
                scopeOwnerId = scopeOwnerId
            )
        }

        return (updatedAvailable + restoredDepleted)
            .sortedWith(compareBy(nullsLast()) { it.createdAt })
    }

    @Suppress("LongParameterList")
    private fun restoreIfEligible(
        withdrawal: CashWithdrawal,
        existingIds: Set<String>,
        refundByWithdrawalId: Map<String, Long>,
        groupId: String,
        currency: String,
        scope: PayerType,
        scopeOwnerId: String?
    ): CashWithdrawal? {
        if (withdrawal.id in existingIds) return null
        if (withdrawal.groupId != groupId || withdrawal.currency != currency) return null
        if (!matchesExactScope(withdrawal, scope, scopeOwnerId)) return null

        val refund = refundByWithdrawalId[withdrawal.id] ?: return null
        val newRemaining = cappedRemaining(withdrawal, refund)
        return if (newRemaining > 0L) withdrawal.copy(remainingAmount = newRemaining) else null
    }

    fun mergeForPriorityScope(
        availableWithdrawals: List<CashWithdrawal>,
        refundedWithdrawals: List<CashWithdrawal>,
        refundByWithdrawalId: Map<String, Long>,
        groupId: String,
        currency: String,
        payerType: PayerType,
        payerId: String?
    ): List<CashWithdrawal> {
        if (payerType == PayerType.GROUP) {
            return mergeForExactScope(
                availableWithdrawals = availableWithdrawals,
                refundedWithdrawals = refundedWithdrawals,
                refundByWithdrawalId = refundByWithdrawalId,
                groupId = groupId,
                currency = currency,
                scope = PayerType.GROUP,
                scopeOwnerId = null
            )
        }

        val (primaryAvailable, groupAvailable) = availableWithdrawals.partition {
            matchesExactScope(it, payerType, payerId)
        }
        val groupFallbackOnly = groupAvailable.filter { it.withdrawalScope == PayerType.GROUP }

        val mergedPrimary = mergeForExactScope(
            availableWithdrawals = primaryAvailable,
            refundedWithdrawals = refundedWithdrawals,
            refundByWithdrawalId = refundByWithdrawalId,
            groupId = groupId,
            currency = currency,
            scope = payerType,
            scopeOwnerId = payerId
        )
        val mergedGroup = mergeForExactScope(
            availableWithdrawals = groupFallbackOnly,
            refundedWithdrawals = refundedWithdrawals,
            refundByWithdrawalId = refundByWithdrawalId,
            groupId = groupId,
            currency = currency,
            scope = PayerType.GROUP,
            scopeOwnerId = null
        )
        return mergedPrimary + mergedGroup
    }

    private fun cappedRemaining(withdrawal: CashWithdrawal, refund: Long): Long {
        val rawRemaining = withdrawal.remainingAmount + refund
        return if (withdrawal.amountWithdrawn > 0L) {
            minOf(rawRemaining, withdrawal.amountWithdrawn)
        } else {
            rawRemaining
        }
    }
}
