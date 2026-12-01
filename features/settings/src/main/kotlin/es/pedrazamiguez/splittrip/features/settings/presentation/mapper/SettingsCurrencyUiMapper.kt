package es.pedrazamiguez.splittrip.features.settings.presentation.mapper

import es.pedrazamiguez.splittrip.domain.enums.Currency
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SettingsCurrencyUiModel
import kotlinx.collections.immutable.ImmutableList

interface SettingsCurrencyUiMapper {
    fun toUiModel(currency: Currency): SettingsCurrencyUiModel
    fun toUiModels(currencies: List<Currency>): ImmutableList<SettingsCurrencyUiModel>
}
