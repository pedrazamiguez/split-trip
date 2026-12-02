package es.pedrazamiguez.splittrip.domain.enums

enum class PaymentMethod {
    CASH,
    BIZUM,
    PIX,
    CREDIT_CARD,
    DEBIT_CARD,
    BANK_TRANSFER,
    DIRECT_DEBIT,
    PAYPAL,
    VENMO,
    ALIPAY,
    WECHAT_PAY,
    OTHER;

    companion object {
        private val EVERYDAY_PRIORITY: List<PaymentMethod> = listOf(
            CASH,
            BIZUM,
            CREDIT_CARD,
            DEBIT_CARD,
            BANK_TRANSFER,
            DIRECT_DEBIT
        )

        fun fromString(method: String): PaymentMethod = entries.find {
            it.name.equals(
                method,
                ignoreCase = true
            )
        } ?: throw IllegalArgumentException("Unknown payment method: $method")

        fun orderedForContext(context: GroupContext): List<PaymentMethod> = when (context) {
            GroupContext.TRAVEL -> entries
            GroupContext.EVERYDAY -> EVERYDAY_PRIORITY + entries.filterNot { it in EVERYDAY_PRIORITY }
        }
    }
}
