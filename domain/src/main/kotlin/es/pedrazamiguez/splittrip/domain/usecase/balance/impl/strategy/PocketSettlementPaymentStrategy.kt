package es.pedrazamiguez.splittrip.domain.usecase.balance.impl.strategy

import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.SettlementPocketType
import es.pedrazamiguez.splittrip.domain.model.SettlementRecord

class PocketSettlementPaymentStrategy : SettlementPaymentProcessingStrategy {

    override fun appliesTo(sourcePocket: SettlementPocketType): Boolean {
        return sourcePocket == SettlementPocketType.POCKET || sourcePocket == SettlementPocketType.NET
    }

    override suspend fun processPayment(
        record: SettlementRecord,
        updated: SettlementRecord,
        group: Group,
        groupId: String,
        currentUserId: String
    ) {
        // Peer-to-peer POCKET / NET settlements occur outside the shared pot,
        // require no linked Contribution write, and are reconciled symmetrically
        // in PocketSettlementReconciliationStrategy.
    }
}
