package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial

import androidx.annotation.DrawableRes
import es.pedrazamiguez.splittrip.core.designsystem.R

/**
 * Curated registry of 100% offline pre-app editorial travel photography scenes.
 *
 * Raw un-faded WebP assets are mapped to their [EditorialBackdropScrimTone] so
 * [EditorialBackdropScaffold] can apply theme-aware atmospheric fading dynamically.
 */
enum class EditorialBackdrop(
    @DrawableRes val drawableRes: Int,
    val scrimTone: EditorialBackdropScrimTone = EditorialBackdropScrimTone.DAYLIGHT
) {
    LOGIN(R.drawable.bg_editorial_login),
    REGISTER(R.drawable.bg_editorial_register),
    FORGOT_PASSWORD(R.drawable.bg_editorial_forgot_password),
    ONBOARDING_TRIPS(R.drawable.bg_editorial_onboarding_trips),
    ONBOARDING_SPLIT(R.drawable.bg_editorial_onboarding_split),
    ONBOARDING_CASH(R.drawable.bg_editorial_onboarding_cash),
    ONBOARDING_NOTIFICATIONS(
        drawableRes = R.drawable.bg_editorial_onboarding_notifications,
        scrimTone = EditorialBackdropScrimTone.DUSK
    ),
    ONBOARDING_SETTLE(R.drawable.bg_editorial_onboarding_settle),
    RECONCILIATION(R.drawable.bg_editorial_reconciliation)
}
