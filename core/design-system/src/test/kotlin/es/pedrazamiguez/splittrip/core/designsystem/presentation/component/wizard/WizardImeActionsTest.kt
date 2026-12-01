package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.wizard

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("WizardImeActions")
class WizardImeActionsTest {

    @Test
    fun `handleWizardImeDone clears focus and invokes onImeNext when step is valid`() {
        var focusCleared = false
        var imeNextCalled = false
        var invalidAttemptCalled = false

        handleWizardImeDone(
            isCurrentStepValid = true,
            clearFocus = { focusCleared = true },
            onImeNext = { imeNextCalled = true },
            onInvalidAttempt = { invalidAttemptCalled = true }
        )

        assertTrue(focusCleared)
        assertTrue(imeNextCalled)
        assertFalse(invalidAttemptCalled)
    }

    @Test
    fun `handleWizardImeDone clears focus and invokes onInvalidAttempt without onImeNext when step is invalid`() {
        var focusCleared = false
        var imeNextCalled = false
        var invalidAttemptCalled = false

        handleWizardImeDone(
            isCurrentStepValid = false,
            clearFocus = { focusCleared = true },
            onImeNext = { imeNextCalled = true },
            onInvalidAttempt = { invalidAttemptCalled = true }
        )

        assertTrue(focusCleared)
        assertFalse(imeNextCalled)
        assertTrue(invalidAttemptCalled)
    }
}
