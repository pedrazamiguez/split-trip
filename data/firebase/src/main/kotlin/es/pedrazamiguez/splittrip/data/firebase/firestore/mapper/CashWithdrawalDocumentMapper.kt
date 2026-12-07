package es.pedrazamiguez.splittrip.data.firebase.firestore.mapper

import es.pedrazamiguez.splittrip.data.firebase.firestore.document.AddOnDocument
import es.pedrazamiguez.splittrip.data.firebase.firestore.document.CashWithdrawalDocument
import es.pedrazamiguez.splittrip.domain.enums.AddOnMode
import es.pedrazamiguez.splittrip.domain.enums.AddOnType
import es.pedrazamiguez.splittrip.domain.enums.AddOnValueType
import es.pedrazamiguez.splittrip.domain.enums.CashWithdrawalReason
import es.pedrazamiguez.splittrip.domain.enums.PayerType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.model.AddOn
import es.pedrazamiguez.splittrip.domain.model.CashWithdrawal
import java.math.BigDecimal
import java.time.LocalDateTime

fun CashWithdrawal.toDocument(withdrawalId: String, groupId: String, userId: String) =
    CashWithdrawalDocument(
        withdrawalId = withdrawalId,
        groupId = groupId,
        withdrawnBy = withdrawnBy.ifBlank { userId },
        withdrawalScope = withdrawalScope.name,
        subunitId = subunitId,
        amountWithdrawn = amountWithdrawn,
        remainingAmount = remainingAmount,
        currency = currency,
        deductedBaseAmount = deductedBaseAmount,
        exchangeRate = exchangeRate.toPlainString(),
        addOns = addOns.map { it.toAddOnDocument() },
        title = title,
        notes = notes,
        receiptLocalUri = receiptLocalUri,
        createdBy = this.createdBy.ifBlank { userId },
        createdAt = (createdAt ?: LocalDateTime.now()).toTimestampUtc(),
        lastUpdatedAt = (lastUpdatedAt ?: LocalDateTime.now()).toTimestampUtc(),
        reason = reason.name,
        memberSharesSnapshot = memberSharesSnapshot.mapValues { (_, value) -> value.toPlainString() }
    )

fun CashWithdrawalDocument.toDomain() = CashWithdrawal(
    id = withdrawalId,
    groupId = groupId,
    withdrawnBy = withdrawnBy,
    createdBy = createdBy,
    withdrawalScope = runCatching { PayerType.fromString(withdrawalScope) }.getOrDefault(PayerType.GROUP),
    subunitId = subunitId,
    amountWithdrawn = amountWithdrawn,
    remainingAmount = remainingAmount,
    currency = currency,
    deductedBaseAmount = deductedBaseAmount,
    exchangeRate = BigDecimal(exchangeRate),
    addOns = addOns.map { it.toDomainAddOn() },
    title = title,
    notes = notes,
    receiptLocalUri = receiptLocalUri,
    createdAt = createdAt.toLocalDateTimeUtc(),
    lastUpdatedAt = lastUpdatedAt.toLocalDateTimeUtc(),
    reason = runCatching { CashWithdrawalReason.fromString(reason ?: "ATM") }.getOrDefault(CashWithdrawalReason.ATM),
    memberSharesSnapshot = memberSharesSnapshot.mapNotNull { (userId, weight) ->
        weight.toBigDecimalOrNull()?.let { userId to it }
    }.toMap()
)

// ── AddOn ↔ AddOnDocument mappers ────────────────────────────────────

private fun AddOn.toAddOnDocument() = AddOnDocument(
    id = id,
    type = type.name,
    mode = mode.name,
    valueType = valueType.name,
    amountCents = amountCents,
    currency = currency,
    exchangeRate = exchangeRate.toPlainString(),
    groupAmountCents = groupAmountCents,
    paymentMethod = paymentMethod.name,
    description = description
)

private fun AddOnDocument.toDomainAddOn() = AddOn(
    id = id,
    type = runCatching { AddOnType.fromString(type) }.getOrDefault(AddOnType.FEE),
    mode = runCatching { AddOnMode.fromString(mode) }.getOrDefault(AddOnMode.ON_TOP),
    valueType = runCatching { AddOnValueType.fromString(valueType) }.getOrDefault(AddOnValueType.EXACT),
    amountCents = amountCents,
    currency = currency,
    exchangeRate = exchangeRate?.toBigDecimalOrNull() ?: BigDecimal.ONE,
    groupAmountCents = groupAmountCents,
    paymentMethod = runCatching { PaymentMethod.fromString(paymentMethod) }.getOrDefault(
        PaymentMethod.OTHER
    ),
    description = description
)
