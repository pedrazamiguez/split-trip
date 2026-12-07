package es.pedrazamiguez.splittrip.core.designsystem.foundation

import androidx.compose.runtime.CompositionLocal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class LocalIsInsideGlassSheetTest {

    @Test
    fun `LocalIsInsideGlassSheet defaults to false`() {
        assertNotNull(LocalIsInsideGlassSheet)
        val field = CompositionLocal::class.java.getDeclaredField("defaultValueHolder")
        field.isAccessible = true
        val holder = field.get(LocalIsInsideGlassSheet)
        val getCurrentMethod = holder.javaClass.getDeclaredMethod("getCurrent")
        getCurrentMethod.isAccessible = true
        val defaultValue = getCurrentMethod.invoke(holder)
        assertEquals(false, defaultValue)
    }
}
