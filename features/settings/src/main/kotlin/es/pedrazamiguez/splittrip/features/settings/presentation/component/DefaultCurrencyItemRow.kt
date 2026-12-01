package es.pedrazamiguez.splittrip.features.settings.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SettingsCurrencyUiModel

@Composable
internal fun DefaultCurrencyItemRow(
    currency: SettingsCurrencyUiModel,
    isSelected: Boolean,
    onCurrencySelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSelectionRow(
        title = stringResource(id = currency.nameRes),
        subtitle = currency.codeWithSymbol,
        isSelected = isSelected,
        leadingBadgeText = currency.symbol,
        onClick = { onCurrencySelected(currency.code) },
        modifier = modifier
    )
}
