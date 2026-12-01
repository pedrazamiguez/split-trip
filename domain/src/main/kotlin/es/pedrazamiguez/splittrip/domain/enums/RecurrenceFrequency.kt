package es.pedrazamiguez.splittrip.domain.enums

enum class RecurrenceFrequency {
    NONE,
    WEEKLY,
    MONTHLY;

    val isRecurring: Boolean
        get() = this != NONE

    companion object {
        fun fromString(value: String): RecurrenceFrequency =
            entries.find { it.name.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown RecurrenceFrequency: $value")

        fun fromStringOrDefault(
            value: String?,
            default: RecurrenceFrequency = NONE
        ): RecurrenceFrequency =
            value?.let { runCatching { fromString(it) }.getOrNull() } ?: default
    }
}
