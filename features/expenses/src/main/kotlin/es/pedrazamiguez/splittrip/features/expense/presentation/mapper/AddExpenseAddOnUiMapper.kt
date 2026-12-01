package es.pedrazamiguez.splittrip.features.expense.presentation.mapper

import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.presentation.model.CurrencyUiModel
import es.pedrazamiguez.splittrip.domain.constant.DomainConstants
import es.pedrazamiguez.splittrip.domain.converter.CurrencyConverter
import es.pedrazamiguez.splittrip.domain.enums.AddOnMode
import es.pedrazamiguez.splittrip.domain.enums.AddOnType
import es.pedrazamiguez.splittrip.domain.enums.AddOnValueType
import es.pedrazamiguez.splittrip.domain.enums.PaymentMethod
import es.pedrazamiguez.splittrip.domain.model.AddOn
import es.pedrazamiguez.splittrip.features.expense.presentation.model.AddOnUiModel
import es.pedrazamiguez.splittrip.features.expense.presentation.model.PaymentMethodUiModel
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Maps add-on UI models to/from domain [AddOn] objects.
 *
 * Extracted from [AddExpenseUiMapper] so each mapper stays within detekt's
 * function-count threshold.
 */
class AddExpenseAddOnUiMapper {

    /**
     * Context parameters required to reconstruct [AddOnUiModel] items from domain [AddOn] objects.
     */
    data class AddOnStateMappingContext(
        val availableCurrencies: List<CurrencyUiModel>,
        val paymentMethods: List<PaymentMethodUiModel>,
        val groupCurrency: String?,
        val groupDecimalDigits: Int,
        val baseSourceAmount: Long,
        val enteredSourceAmount: Long,
        val addExpenseOptionsUiMapper: AddExpenseOptionsUiMapper,
        val formattingHelper: FormattingHelper
    )

    /**
     * Maps add-on UI models to domain [AddOn] objects.
     * Only includes add-ons with a valid resolved amount.
     */
    fun mapAddOnsToDomain(
        addOns: List<AddOnUiModel>,
        fallbackCurrencyCode: String
    ): List<AddOn> = addOns
        .filter { it.resolvedAmountCents > 0 }
        .map { uiModel ->
            val exchangeRate = resolveAddOnExchangeRate(uiModel.displayExchangeRate)
            AddOn(
                id = uiModel.id,
                type = uiModel.type,
                mode = uiModel.mode,
                valueType = uiModel.valueType,
                amountCents = uiModel.resolvedAmountCents,
                currency = uiModel.currency?.code ?: fallbackCurrencyCode,
                exchangeRate = exchangeRate,
                groupAmountCents = uiModel.groupAmountCents,
                paymentMethod = uiModel.paymentMethod?.let {
                    runCatching {
                        PaymentMethod.fromString(it.id)
                    }.getOrDefault(PaymentMethod.OTHER)
                } ?: PaymentMethod.OTHER,
                description = uiModel.description.trim().ifBlank { null }
            )
        }

    /**
     * Maps domain [AddOn] items back into editable [AddOnUiModel] instances for edit mode.
     */
    fun mapAddOnsToState(
        addOns: List<AddOn>,
        context: AddOnStateMappingContext
    ): List<AddOnUiModel> = addOns.map { addOn ->
        val currencyUiModel = context.availableCurrencies.find { it.code == addOn.currency }
        val paymentMethodUiModel = context.paymentMethods.find { it.id == addOn.paymentMethod.name }
        val isAddOnForeign = addOn.currency != context.groupCurrency

        val addOnDisplayRate = getAddOnDisplayRate(addOn.exchangeRate)
        val addOnDecimalDigits = currencyUiModel?.decimalDigits ?: 2
        val amountInput = getAddOnAmountInput(
            addOn = addOn,
            baseSourceAmount = context.baseSourceAmount,
            enteredSourceAmount = context.enteredSourceAmount,
            decimalDigits = addOnDecimalDigits,
            formattingHelper = context.formattingHelper
        )
        val resolvedGroupCents = resolveAddOnGroupAmountCents(addOn)
        val groupCurrencyUiModel = context.availableCurrencies.find { it.code == context.groupCurrency }
        val exchangeRateLabel = if (isAddOnForeign && groupCurrencyUiModel != null && currencyUiModel != null) {
            context.addExpenseOptionsUiMapper.buildExchangeRateLabel(groupCurrencyUiModel, currencyUiModel)
        } else {
            ""
        }
        val groupAmountLabel = if (isAddOnForeign && groupCurrencyUiModel != null) {
            context.addExpenseOptionsUiMapper.buildGroupAmountLabel(groupCurrencyUiModel)
        } else {
            ""
        }
        val formattedAmount = if (resolvedGroupCents > 0L && context.groupCurrency != null) {
            context.formattingHelper.formatCentsWithCurrency(resolvedGroupCents, context.groupCurrency)
        } else {
            ""
        }

        AddOnUiModel(
            id = addOn.id,
            type = addOn.type,
            mode = addOn.mode,
            valueType = addOn.valueType,
            amountInput = amountInput,
            resolvedAmountCents = addOn.amountCents,
            currency = currencyUiModel,
            displayExchangeRate = addOnDisplayRate,
            showExchangeRateSection = isAddOnForeign,
            isExchangeRateLocked = addOn.paymentMethod == PaymentMethod.CASH && isAddOnForeign,
            exchangeRateLabel = exchangeRateLabel,
            groupAmountLabel = groupAmountLabel,
            calculatedGroupAmount = BigDecimal(
                resolvedGroupCents
            ).movePointLeft(context.groupDecimalDigits).toPlainString(),
            groupAmountCents = resolvedGroupCents,
            paymentMethod = paymentMethodUiModel,
            description = addOn.description ?: "",
            isExpanded = false,
            formattedAmount = formattedAmount
        )
    }

    private fun getAddOnDisplayRate(exchangeRate: BigDecimal): String =
        if (exchangeRate.compareTo(BigDecimal.ZERO) != 0) {
            BigDecimal.ONE.divide(exchangeRate, DomainConstants.RATE_PRECISION, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString()
        } else {
            "1.0"
        }

    private fun getAddOnAmountInput(
        addOn: AddOn,
        baseSourceAmount: Long,
        enteredSourceAmount: Long,
        decimalDigits: Int,
        formattingHelper: FormattingHelper
    ): String {
        if (addOn.valueType != AddOnValueType.PERCENTAGE) {
            return formattingHelper.formatForEditing(
                value = BigDecimal(addOn.amountCents).movePointLeft(decimalDigits),
                maxDecimalPlaces = decimalDigits,
                minDecimalPlaces = 0
            )
        }

        val baseCents = resolvePercentageBaseCents(addOn, baseSourceAmount, enteredSourceAmount)
        return if (baseCents > 0) {
            val pct = BigDecimal(addOn.amountCents * 100).divide(BigDecimal(baseCents), 2, RoundingMode.HALF_UP)
            formattingHelper.formatForEditing(
                value = pct,
                maxDecimalPlaces = 2,
                minDecimalPlaces = 0
            )
        } else {
            ""
        }
    }

    private fun resolvePercentageBaseCents(
        addOn: AddOn,
        baseSourceAmount: Long,
        enteredSourceAmount: Long
    ): Long = when {
        addOn.mode == AddOnMode.INCLUDED && addOn.type == AddOnType.DISCOUNT -> {
            enteredSourceAmount + addOn.amountCents
        }
        addOn.mode == AddOnMode.INCLUDED || addOn.type == AddOnType.DISCOUNT -> baseSourceAmount
        else -> enteredSourceAmount
    }

    private fun resolveAddOnExchangeRate(displayExchangeRate: String): BigDecimal {
        val normalizedRate = CurrencyConverter.normalizeAmountString(displayExchangeRate.trim())
        val displayRate = normalizedRate.toBigDecimalOrNull() ?: BigDecimal.ONE
        return if (displayRate > BigDecimal.ZERO) {
            BigDecimal.ONE.divide(displayRate, DomainConstants.RATE_PRECISION, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ONE
        }
    }
}
