package es.pedrazamiguez.splittrip.features.onboarding.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import es.pedrazamiguez.splittrip.core.designsystem.R as DesignSystemR
import es.pedrazamiguez.splittrip.core.designsystem.foundation.spacing
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdrop
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdropScaffold
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialSheetPlacement
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialTopBar
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.GlassmorphicSheet
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.form.GradientButton
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.BrandedLoadingScreen
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.BodyText
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.ScreenTitleText
import es.pedrazamiguez.splittrip.features.onboarding.R
import es.pedrazamiguez.splittrip.features.onboarding.presentation.viewmodel.state.ReconciliationUiState

@Composable
fun ReconciliationScreen(
    uiState: ReconciliationUiState,
    email: String,
    onMigrateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Prevent leaving the screen via back gestures
    BackHandler(enabled = true) {
        // Non-dismissible
    }

    if (uiState is ReconciliationUiState.Migrating) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            BrandedLoadingScreen(
                painter = painterResource(DesignSystemR.drawable.ic_brand_logo),
                contentDescription = stringResource(R.string.reconciliation_progress_message)
            )
        }
    } else {
        EditorialBackdropScaffold(
            backdrop = EditorialBackdrop.RECONCILIATION,
            modifier = modifier,
            topBar = { EditorialTopBar() },
            sheetPlacement = EditorialSheetPlacement.BOTTOM_ANCHORED
        ) {
            GlassmorphicSheet(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.Medium)
                ) {
                    ScreenTitleText(
                        text = stringResource(R.string.reconciliation_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )

                    BodyText(
                        text = stringResource(R.string.reconciliation_message, email),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(MaterialTheme.spacing.Small))

                    GradientButton(
                        text = stringResource(R.string.reconciliation_migrate_button),
                        onClick = onMigrateClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
