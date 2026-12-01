package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.input

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("StyledOutlinedTextField helpers")
class StyledOutlinedTextFieldHelperTest {

    @Test
    fun `resolveFieldLabel returns null when label is null regardless of isRequired`() {
        assertNull(resolveFieldLabel(label = null, isRequired = false))
        assertNull(resolveFieldLabel(label = null, isRequired = true))
    }

    @Test
    fun `resolveFieldLabel returns unchanged label when isRequired is false`() {
        assertEquals("Group name", resolveFieldLabel(label = "Group name", isRequired = false))
    }

    @Test
    fun `resolveFieldLabel appends asterisk when isRequired is true`() {
        assertEquals("Group name *", resolveFieldLabel(label = "Group name", isRequired = true))
    }

    @Test
    fun `resolveFieldLabel does not duplicate asterisk when label already ends with asterisk`() {
        assertEquals("Group name *", resolveFieldLabel(label = "Group name *", isRequired = true))
    }

    @Test
    fun `resolveSupportingText returns explicit supportingText over required helper when present`() {
        val result = resolveSupportingText(
            supportingText = "Group name is required",
            isRequired = true,
            isError = true,
            requiredHelperText = "Required"
        )

        assertEquals("Group name is required", result)
    }

    @Test
    fun `resolveSupportingText returns requiredHelperText when isRequired and not error and supportingText null`() {
        val result = resolveSupportingText(
            supportingText = null,
            isRequired = true,
            isError = false,
            requiredHelperText = "Required"
        )

        assertEquals("Required", result)
    }

    @Test
    fun `resolveSupportingText returns null when isRequired is true, isError is true, and supportingText is null`() {
        val result = resolveSupportingText(
            supportingText = null,
            isRequired = true,
            isError = true,
            requiredHelperText = "Required"
        )

        assertNull(result)
    }

    @Test
    fun `resolveSupportingText returns null when isRequired is false and supportingText is null`() {
        val result = resolveSupportingText(
            supportingText = null,
            isRequired = false,
            isError = false,
            requiredHelperText = "Required"
        )

        assertNull(result)
    }
}
