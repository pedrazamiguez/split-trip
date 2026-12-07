package es.pedrazamiguez.splittrip.features.onboarding.presentation.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import es.pedrazamiguez.splittrip.core.designsystem.icon.TablerIcons
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Bell
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Cash
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.PlaneTilt
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Receipt
import es.pedrazamiguez.splittrip.core.designsystem.icon.outline.Scale
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdrop
import es.pedrazamiguez.splittrip.features.onboarding.R

enum class OnboardingStep(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val backdrop: EditorialBackdrop
) {
    TRIPS_AND_GROUPS(
        titleRes = R.string.onboarding_step_trips_title,
        descriptionRes = R.string.onboarding_step_trips_description,
        icon = TablerIcons.Outline.PlaneTilt,
        backdrop = EditorialBackdrop.ONBOARDING_TRIPS
    ),
    SMART_SPLITTING(
        titleRes = R.string.onboarding_step_split_title,
        descriptionRes = R.string.onboarding_step_split_description,
        icon = TablerIcons.Outline.Receipt,
        backdrop = EditorialBackdrop.ONBOARDING_SPLIT
    ),
    CASH_AND_POCKET(
        titleRes = R.string.onboarding_step_cash_title,
        descriptionRes = R.string.onboarding_step_cash_description,
        icon = TablerIcons.Outline.Cash,
        backdrop = EditorialBackdrop.ONBOARDING_CASH
    ),
    REAL_TIME_NOTIFICATIONS(
        titleRes = R.string.onboarding_step_notifications_title,
        descriptionRes = R.string.onboarding_step_notifications_description,
        icon = TablerIcons.Outline.Bell,
        backdrop = EditorialBackdrop.ONBOARDING_NOTIFICATIONS
    ),
    CONSENSUS_AND_SETTLEMENT(
        titleRes = R.string.onboarding_step_settle_title,
        descriptionRes = R.string.onboarding_step_settle_description,
        icon = TablerIcons.Outline.Scale,
        backdrop = EditorialBackdrop.ONBOARDING_SETTLE
    )
}
