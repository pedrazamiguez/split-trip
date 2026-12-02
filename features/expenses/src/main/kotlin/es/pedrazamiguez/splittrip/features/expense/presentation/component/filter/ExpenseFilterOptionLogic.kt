package es.pedrazamiguez.splittrip.features.expense.presentation.component.filter

import es.pedrazamiguez.splittrip.domain.enums.ExpenseAttribute
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

internal object ExpenseFilterOptionLogic {

    val FILTERABLE_PAYMENT_STATUSES: List<PaymentStatus> = listOf(
        PaymentStatus.FINISHED,
        PaymentStatus.SCHEDULED,
        PaymentStatus.REFUNDABLE,
        PaymentStatus.CANCELLED
    )

    fun resolveVisiblePaymentMethods(
        availablePaymentMethods: List<PaymentMethod>,
        selectedPaymentMethods: Set<PaymentMethod>
    ): ImmutableList<PaymentMethod> = resolveVisibleInOrder(
        orderedEntries = PaymentMethod.entries,
        available = availablePaymentMethods,
        selected = selectedPaymentMethods
    )

    fun resolveVisiblePaymentStatuses(
        availablePaymentStatuses: List<PaymentStatus>,
        selectedPaymentStatuses: Set<PaymentStatus>
    ): ImmutableList<PaymentStatus> {
        if (availablePaymentStatuses.isEmpty() && selectedPaymentStatuses.isEmpty()) {
            return persistentListOf()
        }
        val visibleSet = buildSet {
            addAll(availablePaymentStatuses)
            addAll(selectedPaymentStatuses)
        }
        val orderedFilterable = FILTERABLE_PAYMENT_STATUSES.filter { it in visibleSet }
        val extraSelected = PaymentStatus.entries.filter {
            it in visibleSet && it !in FILTERABLE_PAYMENT_STATUSES
        }
        return (orderedFilterable + extraSelected).toImmutableList()
    }

    fun resolveVisibleAttributes(
        availableAttributes: List<ExpenseAttribute>,
        selectedAttributes: Set<ExpenseAttribute>
    ): ImmutableList<ExpenseAttribute> = resolveVisibleInOrder(
        orderedEntries = ExpenseAttribute.entries,
        available = availableAttributes,
        selected = selectedAttributes
    )

    private fun <T> resolveVisibleInOrder(
        orderedEntries: List<T>,
        available: List<T>,
        selected: Set<T>
    ): ImmutableList<T> {
        if (available.isEmpty() && selected.isEmpty()) {
            return persistentListOf()
        }
        val visibleSet = buildSet {
            addAll(available)
            addAll(selected)
        }
        return orderedEntries
            .filter { it in visibleSet }
            .toImmutableList()
    }
}
