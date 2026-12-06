package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand

import androidx.compose.ui.text.SpanStyle
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonBlue
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonBlueDark
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonOnSurface
import es.pedrazamiguez.splittrip.core.designsystem.foundation.HorizonOnSurfaceDark
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("BrandWordmark")
class BrandWordmarkTest {

    @Test
    fun `buildBrandWordmark splits SplitTrip into leading and accent spans`() {
        val result = buildBrandWordmark(
            appName = "SplitTrip",
            leadingColor = HorizonOnSurface,
            accentColor = HorizonBlue
        )

        assertEquals("SplitTrip", result.text)
        assertEquals(2, result.spanStyles.size)
        assertEquals(SpanStyle(color = HorizonOnSurface), result.spanStyles[0].item)
        assertEquals(0, result.spanStyles[0].start)
        assertEquals(5, result.spanStyles[0].end)
        assertEquals(SpanStyle(color = HorizonBlue), result.spanStyles[1].item)
        assertEquals(5, result.spanStyles[1].start)
        assertEquals(9, result.spanStyles[1].end)
    }

    @Test
    fun `buildBrandWordmark applies dark theme leading and accent colors`() {
        val result = buildBrandWordmark(
            appName = "SplitTrip",
            leadingColor = HorizonOnSurfaceDark,
            accentColor = HorizonBlueDark
        )

        assertEquals("SplitTrip", result.text)
        assertEquals(2, result.spanStyles.size)
        assertEquals(SpanStyle(color = HorizonOnSurfaceDark), result.spanStyles[0].item)
        assertEquals(0, result.spanStyles[0].start)
        assertEquals(5, result.spanStyles[0].end)
        assertEquals(SpanStyle(color = HorizonBlueDark), result.spanStyles[1].item)
        assertEquals(5, result.spanStyles[1].start)
        assertEquals(9, result.spanStyles[1].end)
    }

    @Test
    fun `buildBrandWordmark falls back to single leading color span when accent suffix is absent`() {
        val result = buildBrandWordmark(
            appName = "CustomApp",
            leadingColor = HorizonOnSurface,
            accentColor = HorizonBlue
        )

        assertEquals("CustomApp", result.text)
        assertEquals(1, result.spanStyles.size)
        assertEquals(SpanStyle(color = HorizonOnSurface), result.spanStyles[0].item)
        assertEquals(0, result.spanStyles[0].start)
        assertEquals(9, result.spanStyles[0].end)
    }

    @Test
    fun `buildBrandWordmark falls back to single leading color span when string starts with accent suffix`() {
        val result = buildBrandWordmark(
            appName = "Trip",
            leadingColor = HorizonOnSurface,
            accentColor = HorizonBlue
        )

        assertEquals("Trip", result.text)
        assertEquals(1, result.spanStyles.size)
        assertEquals(SpanStyle(color = HorizonOnSurface), result.spanStyles[0].item)
        assertEquals(0, result.spanStyles[0].start)
        assertEquals(4, result.spanStyles[0].end)
    }
}
