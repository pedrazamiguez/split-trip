package es.pedrazamiguez.splittrip.features.settings.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import es.pedrazamiguez.splittrip.core.designsystem.presentation.formatter.FormattingHelper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewLocaleProvider
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.domain.enums.Currency
import es.pedrazamiguez.splittrip.features.settings.presentation.mapper.impl.SettingsCurrencyUiMapperImpl
import es.pedrazamiguez.splittrip.features.settings.presentation.screen.SettingsScreen

@PreviewComplete
@Composable
private fun SettingsScreenPreview() {
    val mapper = SettingsCurrencyUiMapperImpl(
        formattingHelper = FormattingHelper(PreviewLocaleProvider(LocalContext.current))
    )
    PreviewThemeWrapper {
        SettingsScreen(
            hasNotificationPermission = true,
            currentCurrency = mapper.toUiModel(Currency.JPY)
        )
    }
}
