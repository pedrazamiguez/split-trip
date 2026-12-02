package es.pedrazamiguez.splittrip.features.expense.presentation.component.filter

import es.pedrazamiguez.splittrip.domain.enums.ExpenseAttribute
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.enums.PaymentStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("ExpenseFilterOptionLogic")
class ExpenseFilterOptionLogicTest {

    @Nested
    @DisplayName("resolveVisiblePaymentMethods")
    inner class ResolveVisiblePaymentMethods {

        @Test
        fun `returns empty list when both available and selected payment methods are empty`() {
            val result = ExpenseFilterOptionLogic.resolveVisiblePaymentMethods(
                availablePaymentMethods = emptyList(),
                selectedPaymentMethods = emptySet()
            )

            assertTrue(result.isEmpty())
        }

        @Test
        fun `returns available payment methods in canonical enum order`() {
            val result = ExpenseFilterOptionLogic.resolveVisiblePaymentMethods(
                availablePaymentMethods = listOf(
                    PaymentMethod.BIZUM,
                    PaymentMethod.CASH,
                    PaymentMethod.CREDIT_CARD
                ),
                selectedPaymentMethods = emptySet()
            )

            assertEquals(
                listOf(PaymentMethod.CASH, PaymentMethod.BIZUM, PaymentMethod.CREDIT_CARD),
                result
            )
        }

        @Test
        fun `unions available and pre-selected missing payment methods without duplicates in canonical enum order`() {
            val result = ExpenseFilterOptionLogic.resolveVisiblePaymentMethods(
                availablePaymentMethods = listOf(PaymentMethod.CREDIT_CARD, PaymentMethod.CASH),
                selectedPaymentMethods = setOf(PaymentMethod.CASH, PaymentMethod.PAYPAL)
            )

            assertEquals(
                listOf(PaymentMethod.CASH, PaymentMethod.CREDIT_CARD, PaymentMethod.PAYPAL),
                result
            )
        }

        @Test
        fun `retains pre-selected payment methods when available list is empty`() {
            val result = ExpenseFilterOptionLogic.resolveVisiblePaymentMethods(
                availablePaymentMethods = emptyList(),
                selectedPaymentMethods = setOf(PaymentMethod.ALIPAY, PaymentMethod.CASH)
            )

            assertEquals(
                listOf(PaymentMethod.CASH, PaymentMethod.ALIPAY),
                result
            )
        }
    }

    @Nested
    @DisplayName("resolveVisiblePaymentStatuses")
    inner class ResolveVisiblePaymentStatuses {

        @Test
        fun `returns empty list when both available and selected payment statuses are empty`() {
            val result = ExpenseFilterOptionLogic.resolveVisiblePaymentStatuses(
                availablePaymentStatuses = emptyList(),
                selectedPaymentStatuses = emptySet()
            )

            assertTrue(result.isEmpty())
        }

        @Test
        fun `returns available payment statuses in FILTERABLE_PAYMENT_STATUSES order`() {
            val result = ExpenseFilterOptionLogic.resolveVisiblePaymentStatuses(
                availablePaymentStatuses = listOf(
                    PaymentStatus.CANCELLED,
                    PaymentStatus.FINISHED,
                    PaymentStatus.REFUNDABLE,
                    PaymentStatus.SCHEDULED
                ),
                selectedPaymentStatuses = emptySet()
            )

            assertEquals(
                listOf(
                    PaymentStatus.FINISHED,
                    PaymentStatus.SCHEDULED,
                    PaymentStatus.REFUNDABLE,
                    PaymentStatus.CANCELLED
                ),
                result
            )
        }

        @Test
        fun `unions available and pre-selected missing payment statuses without duplicates in filterable order`() {
            val result = ExpenseFilterOptionLogic.resolveVisiblePaymentStatuses(
                availablePaymentStatuses = listOf(PaymentStatus.SCHEDULED, PaymentStatus.FINISHED),
                selectedPaymentStatuses = setOf(PaymentStatus.FINISHED, PaymentStatus.CANCELLED)
            )

            assertEquals(
                listOf(
                    PaymentStatus.FINISHED,
                    PaymentStatus.SCHEDULED,
                    PaymentStatus.CANCELLED
                ),
                result
            )
        }

        @Test
        fun `retains pre-selected payment statuses when available list is empty`() {
            val result = ExpenseFilterOptionLogic.resolveVisiblePaymentStatuses(
                availablePaymentStatuses = emptyList(),
                selectedPaymentStatuses = setOf(PaymentStatus.CANCELLED, PaymentStatus.FINISHED)
            )

            assertEquals(
                listOf(PaymentStatus.FINISHED, PaymentStatus.CANCELLED),
                result
            )
        }

        @Test
        fun `appends non-standard pre-selected statuses like PENDING in enum order`() {
            val result = ExpenseFilterOptionLogic.resolveVisiblePaymentStatuses(
                availablePaymentStatuses = listOf(PaymentStatus.FINISHED),
                selectedPaymentStatuses = setOf(PaymentStatus.PENDING, PaymentStatus.RECEIVED)
            )

            assertEquals(
                listOf(PaymentStatus.FINISHED, PaymentStatus.RECEIVED, PaymentStatus.PENDING),
                result
            )
        }
    }

    @Nested
    @DisplayName("resolveVisibleAttributes")
    inner class ResolveVisibleAttributes {

        @Test
        fun `returns empty list when both available and selected attributes are empty`() {
            val result = ExpenseFilterOptionLogic.resolveVisibleAttributes(
                availableAttributes = emptyList(),
                selectedAttributes = emptySet()
            )

            assertTrue(result.isEmpty())
        }

        @Test
        fun `returns available attributes in canonical enum order`() {
            val result = ExpenseFilterOptionLogic.resolveVisibleAttributes(
                availableAttributes = listOf(
                    ExpenseAttribute.HAS_EXTRAS,
                    ExpenseAttribute.HAS_RECEIPT
                ),
                selectedAttributes = emptySet()
            )

            assertEquals(
                listOf(ExpenseAttribute.HAS_RECEIPT, ExpenseAttribute.HAS_EXTRAS),
                result
            )
        }

        @Test
        fun `unions available and pre-selected missing attributes without duplicates in canonical enum order`() {
            val result = ExpenseFilterOptionLogic.resolveVisibleAttributes(
                availableAttributes = listOf(ExpenseAttribute.HAS_NOTE),
                selectedAttributes = setOf(ExpenseAttribute.HAS_NOTE, ExpenseAttribute.HAS_RECEIPT)
            )

            assertEquals(
                listOf(ExpenseAttribute.HAS_RECEIPT, ExpenseAttribute.HAS_NOTE),
                result
            )
        }

        @Test
        fun `retains pre-selected attributes when available list is empty`() {
            val result = ExpenseFilterOptionLogic.resolveVisibleAttributes(
                availableAttributes = emptyList(),
                selectedAttributes = setOf(ExpenseAttribute.HAS_EXTRAS)
            )

            assertEquals(listOf(ExpenseAttribute.HAS_EXTRAS), result)
        }
    }
}
