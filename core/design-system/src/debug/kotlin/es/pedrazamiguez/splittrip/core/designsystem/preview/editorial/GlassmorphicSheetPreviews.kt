package es.pedrazamiguez.splittrip.core.designsystem.preview.editorial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdrop
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdropScaffold
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.GlassmorphicSheet
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.GradientButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButtonDefaults
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButtonStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.PasswordTextField
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.StyledOutlinedTextField
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewNarrowThemes
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes

@PreviewThemes
@Composable
private fun GlassmorphicSheetOverBackdropPreview() {
    PreviewThemeWrapper {
        EditorialBackdropScaffold(backdrop = EditorialBackdrop.REGISTER) {
            GlassmorphicSheetFormSample()
        }
    }
}

@PreviewThemes
@Composable
private fun GlassmorphicSheetFallbackPreview() {
    PreviewThemeWrapper {
        Box(modifier = Modifier.padding(MaterialTheme.spacing.Default)) {
            GlassmorphicSheet(
                modifier = Modifier.fillMaxWidth(),
                hazeState = null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Default)) {
                    StyledOutlinedTextField(
                        value = "Maria Lopez",
                        onValueChange = {},
                        label = "Traveler name",
                        modifier = Modifier.fillMaxWidth()
                    )
                    GradientButton(
                        text = "Create account",
                        onClick = {},
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@PreviewNarrowThemes
@Composable
private fun GlassmorphicSheetNarrowPreview() {
    PreviewThemeWrapper {
        EditorialBackdropScaffold(backdrop = EditorialBackdrop.REGISTER) {
            GlassmorphicSheetFormSample()
        }
    }
}

@Composable
private fun GlassmorphicSheetFormSample() {
    GlassmorphicSheet(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)) {
            StyledOutlinedTextField(
                value = "",
                onValueChange = {},
                label = "Display name",
                placeholder = "Your travel name",
                modifier = Modifier.fillMaxWidth()
            )
            StyledOutlinedTextField(
                value = "invalid-email",
                onValueChange = {},
                label = "Email",
                isError = true,
                supportingText = "Enter a valid email address",
                modifier = Modifier.fillMaxWidth()
            )
            PasswordTextField(
                value = "secret123",
                onValueChange = {},
                label = "Password",
                modifier = Modifier.fillMaxWidth()
            )
            GradientButton(
                text = "Create account",
                onClick = {},
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = "Back to sign in",
                onClick = {},
                elevation = SecondaryButtonDefaults.TonalElevation,
                modifier = Modifier.fillMaxWidth()
            )
            TertiaryButton(
                text = "Need help?",
                onClick = {},
                style = TertiaryButtonStyle.BORDERLESS,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
