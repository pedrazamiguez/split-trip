package es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CondensedChipsPartitionTest {

    @Test
    fun `returns all items as visible and empty overflow when item count is within visibleCount`() {
        val items = listOf("a", "b", "c")

        val (visible, overflow) = partitionCondensedChipItems(
            items = items,
            selectedId = "a",
            itemId = { it },
            visibleCount = 3
        )

        assertEquals(listOf("a", "b", "c"), visible)
        assertEquals(emptyList<String>(), overflow)
    }

    @Test
    fun `splits items into visible and overflow when selected item is already visible`() {
        val items = listOf("a", "b", "c", "d", "e")

        val (visible, overflow) = partitionCondensedChipItems(
            items = items,
            selectedId = "b",
            itemId = { it },
            visibleCount = 3
        )

        assertEquals(listOf("a", "b", "c"), visible)
        assertEquals(listOf("d", "e"), overflow)
    }

    @Test
    fun `splits items without promotion when selectedId is null`() {
        val items = listOf("a", "b", "c", "d", "e")

        val (visible, overflow) = partitionCondensedChipItems(
            items = items,
            selectedId = null,
            itemId = { it },
            visibleCount = 3
        )

        assertEquals(listOf("a", "b", "c"), visible)
        assertEquals(listOf("d", "e"), overflow)
    }

    @Test
    fun `promotes selected overflow item into last visible slot and moves displaced item to front of overflow`() {
        val items = listOf("a", "b", "c", "d", "e")

        val (visible, overflow) = partitionCondensedChipItems(
            items = items,
            selectedId = "e",
            itemId = { it },
            visibleCount = 3
        )

        assertEquals(listOf("a", "b", "e"), visible)
        assertEquals(listOf("c", "d"), overflow)
    }

    @Test
    fun `handles empty item list safely`() {
        val (visible, overflow) = partitionCondensedChipItems(
            items = emptyList<String>(),
            selectedId = null,
            itemId = { it },
            visibleCount = 3
        )

        assertEquals(emptyList<String>(), visible)
        assertEquals(emptyList<String>(), overflow)
    }
}
