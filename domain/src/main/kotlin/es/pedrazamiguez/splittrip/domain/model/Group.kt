package es.pedrazamiguez.splittrip.domain.model

import es.pedrazamiguez.splittrip.domain.enums.BudgetCycle
import es.pedrazamiguez.splittrip.domain.enums.GroupContext
import es.pedrazamiguez.splittrip.domain.enums.GroupStatus
import es.pedrazamiguez.splittrip.domain.enums.SyncStatus
import java.math.BigDecimal
import java.time.LocalDateTime

data class Group(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val currency: String = "EUR",
    val extraCurrencies: List<String> = emptyList(),
    val members: List<String> = emptyList(),
    val mainImagePath: String? = null,
    val createdAt: LocalDateTime? = null,
    val lastUpdatedAt: LocalDateTime? = null,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val status: GroupStatus = GroupStatus.ACTIVE,
    val createdBy: String = "",
    val lastArchiveEventId: String? = null,
    val context: GroupContext = GroupContext.TRAVEL,
    val budgetAmount: BigDecimal? = null,
    val budgetCycle: BudgetCycle = BudgetCycle.TOTAL_TRIP,
    val deletedMemberIds: List<String> = emptyList()
)
