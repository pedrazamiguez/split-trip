package es.pedrazamiguez.splittrip.domain.service.settlement

import es.pedrazamiguez.splittrip.domain.model.CashWithdrawal
import es.pedrazamiguez.splittrip.domain.model.Contribution
import es.pedrazamiguez.splittrip.domain.model.MemberBalance
import es.pedrazamiguez.splittrip.domain.model.SettlementPocketType
import es.pedrazamiguez.splittrip.domain.model.SettlementRecord

class PocketSettlementReconciliationStrategy : SettlementReconciliationStrategy {

    override fun appliesTo(sourcePocket: SettlementPocketType): Boolean {
        return sourcePocket == SettlementPocketType.POCKET || sourcePocket == SettlementPocketType.NET
    }

    override fun apply(
        balanceMap: MutableMap<String, MemberBalance>,
        record: SettlementRecord,
        fromUser: MemberBalance,
        toUser: MemberBalance,
        contributions: List<Contribution>,
        withdrawals: List<CashWithdrawal>,
        groupCurrency: String
    ) {
        if (record.settlement.fromUserId == record.settlement.toUserId) return

        // Backward compatibility: legacy settlements already materialized as a linked Contribution
        // are reflected in fromUser's pocketBalance and group.virtualBalance via contributions.
        val isAlreadyMaterialized = contributions.any { it.linkedSettlementId == record.id }
        if (isAlreadyMaterialized) return

        // Peer-to-peer pocket settlements occur outside the shared pot: adjust pocketBalance
        // symmetrically without mutating contributed or withdrawn.
        balanceMap[record.settlement.fromUserId] = fromUser.copy(
            pocketBalance = fromUser.pocketBalance + record.settlement.amount
        )
        balanceMap[record.settlement.toUserId] = toUser.copy(
            pocketBalance = toUser.pocketBalance - record.settlement.amount
        )
    }
}
