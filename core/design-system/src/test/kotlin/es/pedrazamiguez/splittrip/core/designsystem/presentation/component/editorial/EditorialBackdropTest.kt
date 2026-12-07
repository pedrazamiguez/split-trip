package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial

import es.pedrazamiguez.splittrip.core.designsystem.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EditorialBackdropTest {

    @Test
    fun `all 9 curated editorial backdrops are registered with distinct drawable resources`() {
        val entries = EditorialBackdrop.entries
        assertEquals(9, entries.size)
        assertEquals(R.drawable.bg_editorial_login, EditorialBackdrop.LOGIN.drawableRes)
        assertEquals(R.drawable.bg_editorial_register, EditorialBackdrop.REGISTER.drawableRes)
        assertEquals(R.drawable.bg_editorial_forgot_password, EditorialBackdrop.FORGOT_PASSWORD.drawableRes)
        assertEquals(R.drawable.bg_editorial_onboarding_trips, EditorialBackdrop.ONBOARDING_TRIPS.drawableRes)
        assertEquals(R.drawable.bg_editorial_onboarding_split, EditorialBackdrop.ONBOARDING_SPLIT.drawableRes)
        assertEquals(R.drawable.bg_editorial_onboarding_cash, EditorialBackdrop.ONBOARDING_CASH.drawableRes)
        assertEquals(
            R.drawable.bg_editorial_onboarding_notifications,
            EditorialBackdrop.ONBOARDING_NOTIFICATIONS.drawableRes
        )
        assertEquals(R.drawable.bg_editorial_onboarding_settle, EditorialBackdrop.ONBOARDING_SETTLE.drawableRes)
        assertEquals(R.drawable.bg_editorial_reconciliation, EditorialBackdrop.RECONCILIATION.drawableRes)
        assertEquals(9, entries.map { it.drawableRes }.distinct().size)
    }

    @Test
    fun `only ONBOARDING_NOTIFICATIONS uses DUSK scrim tone while daytime scenes use DAYLIGHT`() {
        assertEquals(
            EditorialBackdropScrimTone.DUSK,
            EditorialBackdrop.ONBOARDING_NOTIFICATIONS.scrimTone
        )
        EditorialBackdrop.entries
            .filter { it != EditorialBackdrop.ONBOARDING_NOTIFICATIONS }
            .forEach { backdrop ->
                assertEquals(EditorialBackdropScrimTone.DAYLIGHT, backdrop.scrimTone)
            }
    }
}
