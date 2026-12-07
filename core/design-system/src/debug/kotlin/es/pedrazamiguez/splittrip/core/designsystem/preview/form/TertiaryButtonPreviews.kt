package es.pedrazamiguez.splittrip.core.designsystem.preview.form

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.User
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButtonStyle
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes

@PreviewThemes
@Composable
private fun TertiaryButtonEnabledPreview() {
    PreviewThemeWrapper {
        TertiaryButton(
            text = "Continue as Guest",
            onClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@PreviewThemes
@Composable
private fun TertiaryButtonDisabledPreview() {
    PreviewThemeWrapper {
        TertiaryButton(
            text = "Continue as Guest",
            onClick = {},
            enabled = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@PreviewThemes
@Composable
private fun TertiaryButtonLoadingPreview() {
    PreviewThemeWrapper {
        TertiaryButton(
            text = "Continue as Guest",
            onClick = {},
            isLoading = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@PreviewThemes
@Composable
private fun TertiaryButtonLeadingIconPreview() {
    PreviewThemeWrapper {
        TertiaryButton(
            text = "Continue as Guest",
            onClick = {},
            leadingIcon = TablerIcons.Outline.User,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@PreviewThemes
@Composable
private fun TertiaryButtonBorderlessEnabledPreview() {
    PreviewThemeWrapper {
        TertiaryButton(
            text = "Continue as Guest",
            onClick = {},
            style = TertiaryButtonStyle.BORDERLESS,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@PreviewThemes
@Composable
private fun TertiaryButtonBorderlessDisabledPreview() {
    PreviewThemeWrapper {
        TertiaryButton(
            text = "Continue as Guest",
            onClick = {},
            enabled = false,
            style = TertiaryButtonStyle.BORDERLESS,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@PreviewThemes
@Composable
private fun TertiaryButtonBorderlessLoadingPreview() {
    PreviewThemeWrapper {
        TertiaryButton(
            text = "Continue as Guest",
            onClick = {},
            isLoading = true,
            style = TertiaryButtonStyle.BORDERLESS,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@PreviewThemes
@Composable
private fun TertiaryButtonBorderlessLeadingIconPreview() {
    PreviewThemeWrapper {
        TertiaryButton(
            text = "Continue as Guest",
            onClick = {},
            leadingIcon = TablerIcons.Outline.User,
            style = TertiaryButtonStyle.BORDERLESS,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}
