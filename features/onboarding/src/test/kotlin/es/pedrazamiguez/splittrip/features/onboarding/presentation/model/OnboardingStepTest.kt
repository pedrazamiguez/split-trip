package es.pedrazamiguez.splittrip.features.onboarding.presentation.model

import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdrop
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.editorial.EditorialBackdropScrimTone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class OnboardingStepTest {

    @Test
    fun `entries_preserveExpectedFiveStepOrder`() {
        assertEquals(
            listOf(
                OnboardingStep.TRIPS_AND_GROUPS,
                OnboardingStep.SMART_SPLITTING,
                OnboardingStep.CASH_AND_POCKET,
                OnboardingStep.REAL_TIME_NOTIFICATIONS,
                OnboardingStep.CONSENSUS_AND_SETTLEMENT
            ),
            OnboardingStep.entries
        )
    }

    @Test
    fun `eachStep_mapsToExpectedDedicatedEditorialBackdrop`() {
        assertEquals(EditorialBackdrop.ONBOARDING_TRIPS, OnboardingStep.TRIPS_AND_GROUPS.backdrop)
        assertEquals(EditorialBackdrop.ONBOARDING_SPLIT, OnboardingStep.SMART_SPLITTING.backdrop)
        assertEquals(EditorialBackdrop.ONBOARDING_CASH, OnboardingStep.CASH_AND_POCKET.backdrop)
        assertEquals(
            EditorialBackdrop.ONBOARDING_NOTIFICATIONS,
            OnboardingStep.REAL_TIME_NOTIFICATIONS.backdrop
        )
        assertEquals(EditorialBackdrop.ONBOARDING_SETTLE, OnboardingStep.CONSENSUS_AND_SETTLEMENT.backdrop)
    }

    @Test
    fun `allSteps_haveDistinctEditorialBackdrops`() {
        val uniqueBackdrops = OnboardingStep.entries.map { it.backdrop }.toSet()
        assertEquals(OnboardingStep.entries.size, uniqueBackdrops.size)
    }

    @Test
    fun `notificationsStep_usesDuskScrimToneWhileOtherStepsUseDaylight`() {
        assertEquals(
            EditorialBackdropScrimTone.DUSK,
            OnboardingStep.REAL_TIME_NOTIFICATIONS.backdrop.scrimTone
        )
        val otherSteps = OnboardingStep.entries.filter { it != OnboardingStep.REAL_TIME_NOTIFICATIONS }
        otherSteps.forEach { step ->
            assertEquals(EditorialBackdropScrimTone.DAYLIGHT, step.backdrop.scrimTone)
        }
    }
}
