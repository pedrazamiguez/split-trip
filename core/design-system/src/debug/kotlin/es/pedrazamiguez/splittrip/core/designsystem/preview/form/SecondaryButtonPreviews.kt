package es.pedrazamiguez.splittrip.core.designsystem.preview.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.ArrowLeft
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButtonDefaults
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes

@PreviewThemes
@Composable
private fun SecondaryButtonComparisonPreview() {
    PreviewThemeWrapper {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SecondaryButton(
                text = "Default Elevated",
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = "Shadow-Free Tonal",
                onClick = {},
                elevation = SecondaryButtonDefaults.TonalElevation,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = "Loading",
                onClick = {},
                elevation = SecondaryButtonDefaults.TonalElevation,
                isLoading = true,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = "Disabled",
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = "With Leading Icon",
                onClick = {},
                elevation = SecondaryButtonDefaults.TonalElevation,
                leadingIcon = TablerIcons.Outline.ArrowLeft,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
