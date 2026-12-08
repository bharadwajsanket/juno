package bharadwaj.juno.music.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Observable controller for JTE (JUNO Theming Engine) adaptive lifecycle.
 */
class JTEController {
    var isPlayerVisible by mutableStateOf(false)
    var currentArtworkColor by mutableStateOf<Color?>(null)
    var deviceThemeColor by mutableStateOf(DefaultThemeColor)

    val activeThemeColor: Color
        get() = if (isPlayerVisible && currentArtworkColor != null) {
            currentArtworkColor!!
        } else {
            deviceThemeColor
        }
}

val LocalJTEController = compositionLocalOf { JTEController() }
