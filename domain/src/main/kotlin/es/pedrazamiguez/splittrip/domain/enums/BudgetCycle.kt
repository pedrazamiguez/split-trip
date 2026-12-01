package es.pedrazamiguez.splittrip.domain.enums

enum class BudgetCycle {
    TOTAL_TRIP,
    MONTHLY;

    companion object {
        fun fromString(value: String): BudgetCycle = when {
            value.equals("TOTAL_TRIP", ignoreCase = true) ||
                value.equals("TOTAL", ignoreCase = true) -> TOTAL_TRIP
            value.equals("MONTHLY", ignoreCase = true) -> MONTHLY
            else -> throw IllegalArgumentException("Unknown BudgetCycle: $value")
        }

        fun fromStringOrDefault(
            value: String?,
            default: BudgetCycle = TOTAL_TRIP
        ): BudgetCycle = value?.let { runCatching { fromString(it) }.getOrNull() } ?: default
    }
}
