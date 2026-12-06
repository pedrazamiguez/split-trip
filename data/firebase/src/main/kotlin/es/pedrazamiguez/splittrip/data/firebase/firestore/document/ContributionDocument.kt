package es.pedrazamiguez.splittrip.data.firebase.firestore.document

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class ContributionDocument(
    val contributionId: String = "",
    val groupId: String = "",
    val userId: String = "",
    val contributionScope: String = "USER",
    val subunitId: String? = null,
    val linkedExpenseId: String? = null,
    val linkedSettlementId: String? = null,
    val amountCents: Long = 0L,
    val currency: String = "EUR",
    val equivalentBaseAmountCents: Long? = null,
    val exchangeRate: String? = null,
    val createdBy: String = "",
    var contributionDate: Timestamp? = null,
    var createdAt: Timestamp? = null,
    var lastUpdatedAt: Timestamp? = null,
    @field:ServerTimestamp
    val serverUpdatedAt: Timestamp? = null,
    @get:PropertyName("isDeleted") @set:PropertyName("isDeleted")
    var isDeleted: Boolean = false,
    val deletedAt: Timestamp? = null,
    val expireAt: Timestamp? = null,
    val memberSharesSnapshot: Map<String, String> = emptyMap()
) {
    companion object {
        const val COLLECTION_PATH = "contributions"
    }
}
