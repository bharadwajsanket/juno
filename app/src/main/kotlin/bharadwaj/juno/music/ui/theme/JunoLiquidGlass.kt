package bharadwaj.juno.music.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * JUNO Liquid Glass Design System.
 *
 * Synthesizes BitChord's layered depth, directional specular rim, and API-tiered
 * blur strategy with JUNO's Theming Engine ([JTE]) and artwork-adaptive colors.
 *
 * Design invariants:
 * - Controlled transparency & subtle blur (never excessive blur over large scroll regions)
 * - Automatic fallback to lightweight tinted surfaces below Android 12 (API 31)
 * - Reduced-motion & accessibility contrast awareness
 * - Seamless Light / Dark / PureBlack / JTE adaptive color integration
 */
object JunoLiquidGlass {

    fun isRealTimeBlurSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= Build.VERSION_CODES.S

    @Composable
    fun isReducedMotionEnabled(): Boolean {
        val context = LocalContext.current
        return remember(context) {
            runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) == 0f
            }.getOrDefault(false)
        }
    }

    /**
     * Content tint guaranteed to remain legible over translucent glass surfaces.
     */
    @Composable
    fun contentColor(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

    /**
     * Full Liquid Glass surface with optional [HazeState] backdrop blur,
     * directional top-edge specular highlight, and restrained elevation.
     */
    @Composable
    fun Modifier.surface(
        hazeState: HazeState? = null,
        shape: Shape = RoundedCornerShape(24.dp),
        pureBlack: Boolean = false,
        isDark: Boolean = isSystemInDarkTheme(),
        blurRadius: Dp = 18.dp,
        elevation: Dp = 6.dp,
        surfaceAlpha: Float = if (isDark) 0.58f else 0.76f,
    ): Modifier {
        val tokens = JTE.glassTokens(pureBlack = pureBlack, isDark = isDark)
        val useBlur = hazeState != null && isRealTimeBlurSupported()
        val effectiveSurface = if (pureBlack) {
            Color.Black.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer.copy(
                alpha = if (useBlur) surfaceAlpha else (surfaceAlpha + 0.16f).coerceAtMost(0.94f),
            )
        }

        val hazeStyle = remember(effectiveSurface, blurRadius, pureBlack) {
            HazeStyle(
                backgroundColor = effectiveSurface,
                blurRadius = blurRadius,
                tint = HazeTint(effectiveSurface.copy(alpha = if (pureBlack) 0.55f else 0.35f)),
            )
        }

        var result = this
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = tokens.shadowColor,
                spotColor = tokens.shadowColor,
            )
            .clip(shape)

        if (useBlur && hazeState != null) {
            result = result.hazeChild(state = hazeState, shape = shape, style = hazeStyle)
        }

        val topHighlight = if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.72f)
        val bottomEdge = if (isDark) Color.White.copy(alpha = 0.06f) else tokens.borderColor.copy(alpha = 0.22f)

        return result
            .background(color = effectiveSurface, shape = shape)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(listOf(topHighlight, bottomEdge)),
                shape = shape,
            )
    }

    /**
     * Lightweight Liquid Glass surface without real-time backdrop capture/blur,
     * ideal for dense lists, chips, menus, and scrolling cards where 60/120fps matters.
     */
    @Composable
    fun Modifier.lightweightSurface(
        shape: Shape = RoundedCornerShape(18.dp),
        pureBlack: Boolean = false,
        isDark: Boolean = isSystemInDarkTheme(),
    ): Modifier {
        val tokens = JTE.glassTokens(pureBlack = pureBlack, isDark = isDark)
        val fill = if (pureBlack) {
            Color(0xCC0A0A0A)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.68f else 0.84f)
        }
        val topHighlight = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.55f)
        val bottomEdge = tokens.borderColor.copy(alpha = 0.16f)

        return this
            .clip(shape)
            .background(color = fill, shape = shape)
            .border(
                width = 0.5.dp,
                brush = Brush.verticalGradient(listOf(topHighlight, bottomEdge)),
                shape = shape,
            )
    }
}
