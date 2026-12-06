package es.pedrazamiguez.splittrip.domain.usecase.balance.impl.strategy

import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.Settlement
import es.pedrazamiguez.splittrip.domain.model.SettlementPocketType
import es.pedrazamiguez.splittrip.domain.model.SettlementRecord
import es.pedrazamiguez.splittrip.domain.model.SettlementStatus
import java.time.LocalDateTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PocketSettlementPaymentStrategyTest {

    private val strategy = PocketSettlementPaymentStrategy()
    private val groupId = "group-1"
    private val group = Group(id = groupId, currency = "EUR", members = listOf("user-1", "user-2"))

    @Test
    fun `appliesTo returns true for POCKET pocket`() {
        assertTrue(strategy.appliesTo(SettlementPocketType.POCKET))
    }

    @Test
    fun `appliesTo returns true for NET pocket`() {
        assertTrue(strategy.appliesTo(SettlementPocketType.NET))
    }

    @Test
    fun `appliesTo returns false for CASH pocket`() {
        assertFalse(strategy.appliesTo(SettlementPocketType.CASH))
    }

    @Test
    fun `processPayment completes as no-op for POCKET settlement`() = runTest {
        val now = LocalDateTime.now()
        val record = SettlementRecord(
            id = "set-1",
            groupId = groupId,
            settlement = Settlement(
                fromUserId = "user-1",
                toUserId = "user-2",
                amount = 25000L,
                currency = "EUR",
                sourcePocket = SettlementPocketType.POCKET
            ),
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            createdAt = now
        )
        val updated = record.copy(
            status = SettlementStatus.RESOLVED,
            confirmedByPayeeAt = now,
            resolvedAt = now
        )

        strategy.processPayment(record, updated, group, groupId, "user-2")
    }

    @Test
    fun `processPayment completes as no-op for NET settlement`() = runTest {
        val now = LocalDateTime.now()
        val record = SettlementRecord(
            id = "set-2",
            groupId = groupId,
            settlement = Settlement(
                fromUserId = "user-1",
                toUserId = "user-2",
                amount = 15000L,
                currency = "EUR",
                sourcePocket = SettlementPocketType.NET
            ),
            status = SettlementStatus.CONFIRMED_BY_PAYER,
            createdAt = now
        )
        val updated = record.copy(
            status = SettlementStatus.RESOLVED,
            confirmedByPayeeAt = now,
            resolvedAt = now
        )

        strategy.processPayment(record, updated, group, groupId, "user-2")
    }
}
