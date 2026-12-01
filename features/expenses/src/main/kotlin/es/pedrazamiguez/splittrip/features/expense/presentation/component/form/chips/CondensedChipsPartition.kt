package es.pedrazamiguez.splittrip.features.expense.presentation.component.form.chips

/**
 * Result of partitioning [CondensedChips] items into visible and overflow lists.
 */
internal data class CondensedChipsPartition<T>(
    val visible: List<T>,
    val overflow: List<T>
)
