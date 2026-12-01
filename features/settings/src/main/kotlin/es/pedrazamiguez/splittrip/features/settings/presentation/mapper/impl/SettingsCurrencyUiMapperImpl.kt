package es.pedrazamiguez.splittrip.features.settings.presentation.mapper.impl

import es.pedrazamiguez.splittrip.core.designsystem.extension.getNameRes
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.domain.enums.Currency
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.SettingsCurrencyUiMapper
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SettingsCurrencyUiModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

class SettingsCurrencyUiMapperImpl(
    private val formattingHelper: FormattingHelper
) : SettingsCurrencyUiMapper {

    override fun toUiModel(currency: Currency): SettingsCurrencyUiModel {
        val code = currency.name
        val symbol = formattingHelper.resolveCurrencySymbol(code).ifBlank { code }
        val codeWithSymbol = if (symbol != code) "$code ($symbol)" else code
        return SettingsCurrencyUiModel(
            code = code,
            nameRes = currency.getNameRes(),
            symbol = symbol,
            codeWithSymbol = codeWithSymbol
        )
    }

    override fun toUiModels(currencies: List<Currency>): ImmutableList<SettingsCurrencyUiModel> =
        currencies.map { toUiModel(it) }.toImmutableList()
}
