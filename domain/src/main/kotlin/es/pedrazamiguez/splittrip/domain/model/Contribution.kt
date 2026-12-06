package es.pedrazamiguez.splittrip.domain.model

import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.SyncStatus
import java.math.BigDecimal
import java.time.LocalDateTime

data class Contribution(
    val id: String = "",
    val groupId: String = "",
    val userId: String = "",
    val createdBy: String = "",
    val contributionScope: PayerType = PayerType.USER,
    val subunitId: String? = null,
    val amount: Long = 0,
    val currency: String = "EUR",
    val linkedExpenseId: String? = null,
    val linkedSettlementId: String? = null,
    val equivalentBaseAmount: Long? = null,
    val exchangeRate: BigDecimal? = null,
    val contributionDate: LocalDateTime? = null,
    val createdAt: LocalDateTime? = null,
    val lastUpdatedAt: LocalDateTime? = null,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val memberSharesSnapshot: Map<String, BigDecimal> = emptyMap()
)
