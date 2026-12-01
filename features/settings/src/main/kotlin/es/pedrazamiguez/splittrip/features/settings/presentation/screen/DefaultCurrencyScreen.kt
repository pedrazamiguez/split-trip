package es.pedrazamiguez.splittrip.features.settings.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.FlatCard
import es.pedrazamiguez.splittrip.features.settings.presentation.component.DefaultCurrencyItemRow
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SettingsCurrencyUiModel
import kotlinx.collections.immutable.ImmutableList

@Composable
fun DefaultCurrencyScreen(
    availableCurrencies: ImmutableList<SettingsCurrencyUiModel>,
    selectedCurrencyCode: String?,
    onCurrencySelected: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(MaterialTheme.spacing.Default)
    ) {
        item {
            FlatCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(MaterialTheme.spacing.ExtraSmall),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.ExtraSmall)
                ) {
                    availableCurrencies.forEach { currency ->
                        DefaultCurrencyItemRow(
                            currency = currency,
                            isSelected = currency.code == selectedCurrencyCode,
                            onCurrencySelected = onCurrencySelected
                        )
                    }
                }
            }
        }
    }
}
