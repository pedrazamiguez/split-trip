package es.pedrazamiguez.splittrip.core.designsystem.foundation

import androidx.compose.runtime.CompositionLocal
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StatusBarAppearanceControllerTest {

    @Test
    fun `initial hasDarkTopSurface is false`() {
        val controller = StatusBarAppearanceController()

        assertFalse(controller.hasDarkTopSurface)
    }

    @Test
    fun `acquireDarkTopSurface sets hasDarkTopSurface to true`() {
        val controller = StatusBarAppearanceController()
        val token = Any()

        controller.acquireDarkTopSurface(token)

        assertTrue(controller.hasDarkTopSurface)
    }

    @Test
    fun `releaseDarkTopSurface resets hasDarkTopSurface to false when last token is released`() {
        val controller = StatusBarAppearanceController()
        val tokenA = Any()

        controller.acquireDarkTopSurface(tokenA)
        controller.releaseDarkTopSurface(tokenA)

        assertFalse(controller.hasDarkTopSurface)
    }

    @Test
    fun `overlapping transitions keep hasDarkTopSurface true without onDispose race`() {
        val controller = StatusBarAppearanceController()
        val tokenA = Any()
        val tokenB = Any()

        controller.acquireDarkTopSurface(tokenA)
        controller.acquireDarkTopSurface(tokenB)
        controller.releaseDarkTopSurface(tokenA)

        assertTrue(controller.hasDarkTopSurface)

        controller.releaseDarkTopSurface(tokenB)

        assertFalse(controller.hasDarkTopSurface)
    }

    @Test
    fun `duplicate acquire and duplicate release of same token are idempotent`() {
        val controller = StatusBarAppearanceController()
        val tokenA = Any()
        val tokenUnknown = Any()

        controller.acquireDarkTopSurface(tokenA)
        controller.acquireDarkTopSurface(tokenA)
        controller.releaseDarkTopSurface(tokenA)

        assertFalse(controller.hasDarkTopSurface)

        controller.releaseDarkTopSurface(tokenA)
        controller.releaseDarkTopSurface(tokenUnknown)

        assertFalse(controller.hasDarkTopSurface)
    }

    @Test
    fun `LocalStatusBarAppearanceController defaults to null`() {
        assertNotNull(LocalStatusBarAppearanceController)
        val field = CompositionLocal::class.java.getDeclaredField("defaultValueHolder")
        field.isAccessible = true
        val holder = field.get(LocalStatusBarAppearanceController)
        val getCurrentMethod = holder.javaClass.getDeclaredMethod("getCurrent")
        getCurrentMethod.isAccessible = true
        val defaultValue = getCurrentMethod.invoke(holder)
        assertNull(defaultValue)
    }

    @Test
    fun `resolveDarkStatusBarStyle returns false in light mode without dark top surface`() {
        assertFalse(resolveDarkStatusBarStyle(darkTheme = false, hasDarkTopSurface = false))
    }

    @Test
    fun `resolveDarkStatusBarStyle returns true in light mode with dark top surface`() {
        assertTrue(resolveDarkStatusBarStyle(darkTheme = false, hasDarkTopSurface = true))
    }

    @Test
    fun `resolveDarkStatusBarStyle returns true in dark mode regardless of top surface`() {
        assertTrue(resolveDarkStatusBarStyle(darkTheme = true, hasDarkTopSurface = false))
        assertTrue(resolveDarkStatusBarStyle(darkTheme = true, hasDarkTopSurface = true))
    }
}
