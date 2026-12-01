package es.pedrazamiguez.splittrip.features.settings.presentation.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SecondaryBodyText
import es.pedrazamiguez.splittrip.features.settings.presentation.model.SettingsCurrencyUiModel

@Composable
internal fun CurrencyDescription(currentCurrency: SettingsCurrencyUiModel?) {
    Crossfade(
        targetState = currentCurrency,
        label = "CurrencyFade"
    ) { currency ->
        if (currency == null) {
            Box(
                modifier = Modifier
                    .width(100.dp)
                    .height(20.dp)
            )
        } else {
            val currencyName = stringResource(id = currency.nameRes)
            SecondaryBodyText(
                text = "$currencyName (${currency.symbol})",
                maxLines = Int.MAX_VALUE
            )
        }
    }
}
