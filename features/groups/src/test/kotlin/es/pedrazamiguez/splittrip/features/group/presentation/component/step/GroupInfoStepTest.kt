package es.pedrazamiguez.splittrip.features.group.presentation.component.step

import es.pedrazamiguez.splittrip.features.group.presentation.viewmodel.event.CreateEditGroupUiEvent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GroupInfoStepTest {

    @Test
    fun `handleGroupInfoImeDone invokes clearFocus and onImeNext when step is valid`() {
        var clearFocusCalled = false
        var imeNextCalled = false
        val emittedEvents = mutableListOf<CreateEditGroupUiEvent>()

        handleGroupInfoImeDone(
            isCurrentStepValid = true,
            clearFocus = { clearFocusCalled = true },
            onImeNext = { imeNextCalled = true },
            onEvent = { emittedEvents.add(it) }
        )

        assertTrue(clearFocusCalled)
        assertTrue(imeNextCalled)
        assertTrue(emittedEvents.isEmpty())
    }

    @Test
    fun `handleGroupInfoImeDone emits NextStep without onImeNext when step is invalid`() {
        var clearFocusCalled = false
        var imeNextCalled = false
        val emittedEvents = mutableListOf<CreateEditGroupUiEvent>()

        handleGroupInfoImeDone(
            isCurrentStepValid = false,
            clearFocus = { clearFocusCalled = true },
            onImeNext = { imeNextCalled = true },
            onEvent = { emittedEvents.add(it) }
        )

        assertTrue(clearFocusCalled)
        assertFalse(imeNextCalled)
        assertEquals(listOf(CreateEditGroupUiEvent.NextStep), emittedEvents)
    }
}
