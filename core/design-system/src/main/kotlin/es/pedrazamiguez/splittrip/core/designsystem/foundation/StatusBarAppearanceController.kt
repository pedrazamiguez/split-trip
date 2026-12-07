package es.pedrazamiguez.splittrip.core.designsystem.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Coordinates status bar icon contrast with active dark top-of-screen surfaces (such as [DynamicTopAppBar]).
 *
 * Uses a set of active tokens so overlapping transitions (e.g. crossfading top bars or NavHost
 * transitions) keep [hasDarkTopSurface] true until every dark top surface has disposed.
 */
@Stable
class StatusBarAppearanceController {

    private val activeDarkTopSurfaceTokens = mutableSetOf<Any>()

    var hasDarkTopSurface: Boolean by mutableStateOf(false)
        private set

    fun acquireDarkTopSurface(token: Any) {
        if (activeDarkTopSurfaceTokens.add(token)) {
            hasDarkTopSurface = true
        }
    }

    fun releaseDarkTopSurface(token: Any) {
        if (activeDarkTopSurfaceTokens.remove(token)) {
            hasDarkTopSurface = activeDarkTopSurfaceTokens.isNotEmpty()
        }
    }
}

@Composable
fun rememberStatusBarAppearanceController(): StatusBarAppearanceController =
    remember { StatusBarAppearanceController() }

val LocalStatusBarAppearanceController = compositionLocalOf<StatusBarAppearanceController?> { null }

fun resolveDarkStatusBarStyle(
    darkTheme: Boolean,
    hasDarkTopSurface: Boolean
): Boolean = darkTheme || hasDarkTopSurface
