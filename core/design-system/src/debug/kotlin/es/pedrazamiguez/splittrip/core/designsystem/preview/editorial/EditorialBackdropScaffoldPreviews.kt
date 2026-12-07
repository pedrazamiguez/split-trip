package es.pedrazamiguez.splittrip.core.designsystem.preview.editorial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand.BrandMarkLockup
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand.BrandMarkLockupSize
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdrop
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdropScaffold
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialTopBar
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.GlassmorphicSheet
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.GradientButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.SecondaryButtonDefaults
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.TertiaryButtonStyle
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.PasswordTextField
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input.StyledOutlinedTextField
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.BodyText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.ScreenTitleText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.SecondaryBodyText
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewComplete
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewNarrowThemes
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemeWrapper
import es.pedrazamiguez.splittrip.core.designsystem.preview.PreviewThemes

@PreviewThemes
@Composable
private fun EditorialBackdropScaffoldDaylightLoginPreview() {
    PreviewThemeWrapper {
        EditorialDaylightSampleContent()
    }
}

@PreviewThemes
@Composable
private fun EditorialBackdropScaffoldDuskStepPreview() {
    PreviewThemeWrapper {
        EditorialBackdropScaffold(
            backdrop = EditorialBackdrop.ONBOARDING_NOTIFICATIONS,
            topBar = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandMarkLockup(size = BrandMarkLockupSize.COMPACT)
                    TertiaryButton(
                        text = "Skip",
                        onClick = {},
                        style = TertiaryButtonStyle.BORDERLESS
                    )
                }
            },
            headline = {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)) {
                    ScreenTitleText(text = "Stay in sync along the road")
                    BodyText(
                        text = "Get gentle alerts when teammates log meals, fuel, or settlements.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        ) {
            GlassmorphicSheet(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Default)) {
                    BodyText(text = "Only expense updates and settlement nudges — never spam.")
                    GradientButton(
                        text = "Enable notifications",
                        onClick = {},
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@PreviewThemes
@Composable
private fun EditorialBackdropScaffoldWithBackTopBarPreview() {
    PreviewThemeWrapper {
        EditorialBackdropScaffold(
            backdrop = EditorialBackdrop.FORGOT_PASSWORD,
            topBar = {
                EditorialTopBar(onBackClick = {})
            },
            headline = {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)) {
                    ScreenTitleText(text = "Reset Password")
                    BodyText(
                        text = "Enter your email address to receive a password reset link.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        ) {
            GlassmorphicSheet(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Default)) {
                    StyledOutlinedTextField(
                        value = "alex@splittrip.app",
                        onValueChange = {},
                        label = "Email",
                        modifier = Modifier.fillMaxWidth()
                    )
                    GradientButton(
                        text = "Send Reset Link",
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
private fun EditorialBackdropScaffoldNarrowPreview() {
    PreviewThemeWrapper {
        EditorialDaylightSampleContent()
    }
}

@PreviewComplete
@Composable
private fun EditorialBackdropScaffoldCompletePreview() {
    PreviewThemeWrapper {
        EditorialDaylightSampleContent()
    }
}

@Composable
private fun EditorialDaylightSampleContent() {
    EditorialBackdropScaffold(
        backdrop = EditorialBackdrop.LOGIN,
        topBar = {
            BrandMarkLockup(frostedPill = true)
        },
        headline = {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Small)) {
                ScreenTitleText(text = "Split every mile together")
                BodyText(
                    text = "Track shared travel expenses offline and settle with zero friction.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        footer = {
            SecondaryBodyText(text = "New to SplitTrip? Create your free travel journal")
        }
    ) {
        GlassmorphicSheet(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Default)) {
                StyledOutlinedTextField(
                    value = "alex@splittrip.app",
                    onValueChange = {},
                    label = "Email",
                    modifier = Modifier.fillMaxWidth()
                )
                PasswordTextField(
                    value = "passport2026",
                    onValueChange = {},
                    label = "Password",
                    modifier = Modifier.fillMaxWidth()
                )
                GradientButton(
                    text = "Sign in",
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
                SecondaryButton(
                    text = "Continue with Google",
                    onClick = {},
                    elevation = SecondaryButtonDefaults.TonalElevation,
                    modifier = Modifier.fillMaxWidth()
                )
                TertiaryButton(
                    text = "Continue as Guest",
                    onClick = {},
                    style = TertiaryButtonStyle.BORDERLESS,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}
