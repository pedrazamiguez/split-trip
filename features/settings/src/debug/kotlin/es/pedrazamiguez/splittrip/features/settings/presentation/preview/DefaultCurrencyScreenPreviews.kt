package es.pedrazamiguez.splittrip.features.settings.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewLocaleProvider
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.domain.enums.Currency
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.impl.SettingsCurrencyUiMapperImpl
import es.pedrazamiguez.splittrip.features.settings.presentation.screen.DefaultCurrencyScreen

@PreviewComplete
@Composable
private fun DefaultCurrencyScreenPreview() {
    val mapper = SettingsCurrencyUiMapperImpl(
        formattingHelper = FormattingHelper(PreviewLocaleProvider(LocalContext.current))
    )
    PreviewThemeWrapper {
        DefaultCurrencyScreen(
            availableCurrencies = mapper.toUiModels(Currency.entries),
            selectedCurrencyCode = Currency.EUR.name,
            onCurrencySelected = {}
        )
    }
}
