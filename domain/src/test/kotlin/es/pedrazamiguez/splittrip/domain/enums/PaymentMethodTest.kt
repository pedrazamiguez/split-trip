package es.pedrazamiguez.splittrip.domain.enums

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class PaymentMethodTest {

    @Nested
    inner class FromString {

        @ParameterizedTest
        @EnumSource(PaymentMethod::class)
        fun `resolves all enum entries by exact name`(method: PaymentMethod) {
            assertEquals(method, PaymentMethod.fromString(method.name))
        }

        @Test
        fun `resolves DIRECT_DEBIT case-insensitively`() {
            assertEquals(PaymentMethod.DIRECT_DEBIT, PaymentMethod.fromString("direct_debit"))
            assertEquals(PaymentMethod.DIRECT_DEBIT, PaymentMethod.fromString("Direct_Debit"))
            assertEquals(PaymentMethod.DIRECT_DEBIT, PaymentMethod.fromString("DIRECT_DEBIT"))
        }

        @Test
        fun `throws IllegalArgumentException for unknown payment method`() {
            assertThrows(IllegalArgumentException::class.java) {
                PaymentMethod.fromString("UNKNOWN")
            }
        }
    }

    @Nested
    inner class OrderedForContext {

        @Test
        fun `TRAVEL context returns canonical PaymentMethod entries order`() {
            assertEquals(PaymentMethod.entries, PaymentMethod.orderedForContext(GroupContext.TRAVEL))
        }

        @Test
        fun `EVERYDAY context prioritizes DIRECT_DEBIT in the top 6 methods alongside BANK_TRANSFER`() {
            val ordered = PaymentMethod.orderedForContext(GroupContext.EVERYDAY)
            assertEquals(
                listOf(
                    PaymentMethod.CASH,
                    PaymentMethod.BIZUM,
                    PaymentMethod.CREDIT_CARD,
                    PaymentMethod.DEBIT_CARD,
                    PaymentMethod.BANK_TRANSFER,
                    PaymentMethod.DIRECT_DEBIT
                ),
                ordered.take(6)
            )
            assertTrue(ordered.indexOf(PaymentMethod.DIRECT_DEBIT) < 6)
        }

        @Test
        fun `every GroupContext contains all PaymentMethod entries without duplicates`() {
            GroupContext.entries.forEach { context ->
                val ordered = PaymentMethod.orderedForContext(context)
                assertEquals(PaymentMethod.entries.size, ordered.size)
                assertEquals(PaymentMethod.entries.toSet(), ordered.toSet())
            }
        }
    }
}
