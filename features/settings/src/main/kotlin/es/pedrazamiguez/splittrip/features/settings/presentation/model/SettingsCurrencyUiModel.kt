package es.pedrazamiguez.splittrip.features.settings.presentation.model

import androidx.annotation.StringRes

data class SettingsCurrencyUiModel(
    val code: String,
    @param:StringRes val nameRes: Int,
    val symbol: String,
    val codeWithSymbol: String
)
