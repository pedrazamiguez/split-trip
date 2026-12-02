package es.pedrazamiguez.splittrip.domain.usecase.expense.impl

import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.model.CashTranche
import es.pedrazamiguez.splittrip.domain.model.CashWithdrawal
import es.pedrazamiguez.splittrip.domain.model.WithdrawalPoolOption
import es.pedrazamiguez.splittrip.domain.repository.CashWithdrawalRepository
import es.pedrazamiguez.splittrip.domain.usecase.expense.GetAvailableWithdrawalPoolsUseCase
import es.pedrazamiguez.splittrip.domain.usecase.expense.support.CashWithdrawalRefundMerger

class GetAvailableWithdrawalPoolsUseCaseImpl(
    private val cashWithdrawalRepository: CashWithdrawalRepository
) : GetAvailableWithdrawalPoolsUseCase {

    /**
     * Returns the list of pools that have at least one withdrawal with `remainingAmount > 0`
     * for the given [groupId] / [currency] combination.
     *
     * @param groupId          The group the expense belongs to.
     * @param currency         The source currency of the expense (ISO 4217, e.g. "THB").
     * @param payerType        The expense's payer scope (GROUP / USER / SUBUNIT).
     * @param payerId          For USER scope: the userId. For SUBUNIT scope: the subunitId.
     *                         For GROUP scope: the current userId, used to probe the user's
     *                         personal (USER-scoped) pool as a supplement to the GROUP pool.
     * @param subunitIds       For GROUP scope: IDs of subunits the current user belongs to.
     *                         Each subunit's pool is probed independently and surfaced as a
     *                         selectable option when funds are available. Ignored for USER/SUBUNIT scope.
     * @param refundedTranches Tranches already consumed by the expense being edited, virtually
     *                         refunded in memory so depleted withdrawals remain discoverable.
     * @return A list of [WithdrawalPoolOption] values with available cash, in priority order.
     *         For GROUP: GROUP pool first (primary), USER pool second (supplement),
     *         then SUBUNIT pools in the order provided by [subunitIds].
     *         For USER/SUBUNIT: personal/subunit pool first, GROUP pool second.
     *         Empty when no pool has funds.
     */
    override suspend operator fun invoke(
        groupId: String,
        currency: String,
        payerType: PayerType,
        payerId: String?,
        subunitIds: List<String>,
        refundedTranches: List<CashTranche>
    ): List<WithdrawalPoolOption> {
        val refundByWithdrawalId = CashWithdrawalRefundMerger.sumRefundsByWithdrawalId(refundedTranches)
        val refundedWithdrawals = if (refundByWithdrawalId.isNotEmpty()) {
            cashWithdrawalRepository.getWithdrawalsByIds(refundByWithdrawalId.keys.toList())
        } else {
            emptyList()
        }
        val refundContext = RefundContext(refundedWithdrawals, refundByWithdrawalId)

        return if (payerType == PayerType.GROUP) {
            buildGroupPools(groupId, currency, payerId, subunitIds, refundContext)
        } else {
            buildPersonalPools(groupId, currency, payerType, payerId, refundContext)
        }
    }

    private data class RefundContext(
        val refundedWithdrawals: List<CashWithdrawal>,
        val refundByWithdrawalId: Map<String, Long>
    )

    private fun hasAvailableFundsAfterRefund(
        available: List<CashWithdrawal>,
        groupId: String,
        currency: String,
        scope: PayerType,
        scopeOwnerId: String?,
        refundContext: RefundContext
    ): Boolean {
        if (refundContext.refundByWithdrawalId.isEmpty()) return available.isNotEmpty()
        return CashWithdrawalRefundMerger.mergeForExactScope(
            availableWithdrawals = available,
            refundedWithdrawals = refundContext.refundedWithdrawals,
            refundByWithdrawalId = refundContext.refundByWithdrawalId,
            groupId = groupId,
            currency = currency,
            scope = scope,
            scopeOwnerId = scopeOwnerId
        ).isNotEmpty()
    }

    private suspend fun probePoolIfFunded(
        groupId: String,
        currency: String,
        scope: PayerType,
        scopeOwnerId: String?,
        refundContext: RefundContext
    ): WithdrawalPoolOption? {
        val available = cashWithdrawalRepository.getAvailableWithdrawalsByExactScope(
            groupId = groupId,
            currency = currency,
            scope = scope,
            scopeOwnerId = scopeOwnerId
        )
        val hasFunds = hasAvailableFundsAfterRefund(
            available = available,
            groupId = groupId,
            currency = currency,
            scope = scope,
            scopeOwnerId = scopeOwnerId,
            refundContext = refundContext
        )
        return if (hasFunds) WithdrawalPoolOption(scope, scopeOwnerId) else null
    }

    /**
     * Probes GROUP, USER, and SUBUNIT pools for a GROUP-scoped expense.
     * Returns available pools in priority order: GROUP first, then USER supplement,
     * then each SUBUNIT that has funded cash.
     */
    private suspend fun buildGroupPools(
        groupId: String,
        currency: String,
        payerId: String?,
        subunitIds: List<String>,
        refundContext: RefundContext
    ): List<WithdrawalPoolOption> {
        val groupOption = probePoolIfFunded(groupId, currency, PayerType.GROUP, null, refundContext)
        val userOption = if (!payerId.isNullOrBlank()) {
            probePoolIfFunded(groupId, currency, PayerType.USER, payerId, refundContext)
        } else {
            null
        }
        val subunitPools = subunitIds.mapNotNull { subunitId ->
            probePoolIfFunded(groupId, currency, PayerType.SUBUNIT, subunitId, refundContext)
        }
        return buildList {
            groupOption?.let(::add)
            userOption?.let(::add)
            addAll(subunitPools)
        }
    }

    /**
     * Probes personal/subunit and GROUP pools independently for USER/SUBUNIT-scoped expenses.
     * Returns personal pool first (primary), then GROUP pool (fallback supplement).
     */
    private suspend fun buildPersonalPools(
        groupId: String,
        currency: String,
        payerType: PayerType,
        payerId: String?,
        refundContext: RefundContext
    ): List<WithdrawalPoolOption> {
        val personalOption = if (!payerId.isNullOrBlank()) {
            probePoolIfFunded(groupId, currency, payerType, payerId, refundContext)
        } else {
            null
        }
        val groupOption = probePoolIfFunded(groupId, currency, PayerType.GROUP, null, refundContext)

        return buildList {
            personalOption?.let(::add)
            groupOption?.let(::add)
        }
    }
}
