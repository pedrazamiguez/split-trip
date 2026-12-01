package es.pedrazamiguez.splittrip.data.firebase.firestore.document

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class ExpenseDocument(
    val expenseId: String = "",
    val groupId: String = "",
    val operationDate: Timestamp? = null,
    val expenseCategory: String = "OTHER",
    val expenseSubcategory: String? = null,
    val title: String = "",
    val description: String? = null,
    val vendor: String? = null,
    val amountCents: Long = 0L,
    val currency: String = "EUR",
    val groupCurrency: String = "EUR",
    val exchangeRate: String? = null,
    val rateSource: String? = null,
    val rateTimestamp: Timestamp? = null,
    val groupAmountCents: Long? = null,
    val expectedGroupAmountCents: Long? = null,
    val addOns: List<AddOnDocument> = emptyList(),
    val paymentMethod: String = "DEBIT_CARD",
    val paymentStatus: String = "FINISHED",
    val dueDate: Timestamp? = null,
    val payerType: String = "GROUP",
    val payerId: String? = null,
    val paidAt: Timestamp? = null,
    val splits: List<ExpenseSplitDocument> = emptyList(),
    val splitType: String = "EQUAL",
    val attachments: List<AttachmentDocument> = emptyList(),
    val cashTranches: List<Map<String, Any>> = emptyList(),
    val notes: String? = null,
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val lastUpdatedBy: String? = null,
    val lastUpdatedAt: Timestamp? = null,
    val refundedAt: Timestamp? = null,
    val recurrenceFrequency: String? = null,
    val recurringSourceExpenseId: String? = null,
    val lastMaterializedAt: Timestamp? = null,
    @field:ServerTimestamp
    val serverUpdatedAt: Timestamp? = null,
    @get:PropertyName("isDeleted") @set:PropertyName("isDeleted")
    var isDeleted: Boolean = false,
    val deletedAt: Timestamp? = null,
    val expireAt: Timestamp? = null
) {
    companion object {
        const val COLLECTION_PATH = "expenses"
    }
}
