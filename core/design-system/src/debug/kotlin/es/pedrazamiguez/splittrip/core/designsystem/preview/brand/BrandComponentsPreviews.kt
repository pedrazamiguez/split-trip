package es.pedrazamiguez.splittrip.core.designsystem.preview.brand

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand.BrandLogoBadge
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand.BrandWordmark
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes

@PreviewThemes
@Composable
private fun BrandLogoBadgePreview() {
    PreviewThemeWrapper {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandLogoBadge()
        }
    }
}

@PreviewThemes
@Composable
private fun BrandWordmarkPreview() {
    PreviewThemeWrapper {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BrandWordmark()
        }
    }
}
