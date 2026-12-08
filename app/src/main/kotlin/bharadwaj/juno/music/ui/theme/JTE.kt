package bharadwaj.juno.music.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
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
import androidx.palette.graphics.Palette
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.materialkolor.score.Score
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * ═══════════════════════════════════════════════════════════════════════════════
 * JTE — JUNO THEMING ENGINE
 * 
 * Centralised, reusable adaptive theming architecture providing:
 * - Warm Liquid Minimalism design language
 * - Liquid Glass surface and material treatments
 * - Music-driven adaptive palettes (Now Playing active)
 * - Device-driven dynamic theming (Now Playing dismissed/inactive)
 * - Coordinated light/dark tonal generation with guaranteed contrast
 * - Seamless animated transitions across states
 * ═══════════════════════════════════════════════════════════════════════════════
 */

@Immutable
data class JTEGlassTokens(
    val surfaceColor: Color,
    val surfaceVariantColor: Color,
    val borderColor: Color,
    val borderHighlightColor: Color,
    val shadowColor: Color,
    val blurRadius: Dp = 24.dp,
    val cornerRadius: Dp = 24.dp,
    val elevation: Dp = 8.dp,
    val cardShape: Shape = RoundedCornerShape(24.dp),
    val pillShape: Shape = RoundedCornerShape(50)
)

val LocalJTEGlass = compositionLocalOf {
    JTEGlassTokens(
        surfaceColor = Color(0x1AFFFFFF),
        surfaceVariantColor = Color(0x12FFFFFF),
        borderColor = Color(0x24FFFFFF),
        borderHighlightColor = Color(0x40FFFFFF),
        shadowColor = Color(0x33000000)
    )
}

object JTE {

    /**
     * Resolves cohesive Liquid Glass tokens matching current MaterialTheme & darkTheme state.
     */
    @Composable
    @ReadOnlyComposable
    fun glassTokens(
        pureBlack: Boolean = false,
        isDark: Boolean = isSystemInDarkTheme()
    ): JTEGlassTokens {
        val colorScheme = MaterialTheme.colorScheme
        return if (isDark) {
            if (pureBlack) {
                JTEGlassTokens(
                    surfaceColor = Color(0xDD000000),
                    surfaceVariantColor = Color(0xAA0A0A0A),
                    borderColor = Color(0x26FFFFFF),
                    borderHighlightColor = Color(0x40FFFFFF),
                    shadowColor = Color(0x80000000),
                    blurRadius = 24.dp,
                    cornerRadius = 24.dp,
                    elevation = 10.dp
                )
            } else {
                JTEGlassTokens(
                    surfaceColor = colorScheme.surfaceContainer.copy(alpha = 0.72f),
                    surfaceVariantColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                    borderColor = colorScheme.outlineVariant.copy(alpha = 0.28f),
                    borderHighlightColor = Color.White.copy(alpha = 0.16f),
                    shadowColor = Color.Black.copy(alpha = 0.35f),
                    blurRadius = 24.dp,
                    cornerRadius = 24.dp,
                    elevation = 8.dp
                )
            }
        } else {
            JTEGlassTokens(
                surfaceColor = colorScheme.surfaceContainerLowest.copy(alpha = 0.82f),
                surfaceVariantColor = colorScheme.surfaceContainerLow.copy(alpha = 0.65f),
                borderColor = colorScheme.outline.copy(alpha = 0.18f),
                borderHighlightColor = Color.White.copy(alpha = 0.65f),
                shadowColor = colorScheme.scrim.copy(alpha = 0.12f),
                blurRadius = 20.dp,
                cornerRadius = 24.dp,
                elevation = 6.dp
            )
        }
    }

    /**
     * Reusable modifier providing Warm Liquid Glass styling with optional frosted blur.
     */
    @Composable
    fun liquidGlassModifier(
        modifier: Modifier = Modifier,
        hazeState: HazeState? = null,
        shape: Shape = RoundedCornerShape(24.dp),
        pureBlack: Boolean = false,
        isDark: Boolean = isSystemInDarkTheme(),
        elevation: Dp = 8.dp,
        borderWidth: Dp = 1.dp
    ): Modifier {
        val tokens = glassTokens(pureBlack = pureBlack, isDark = isDark)
        val hazeStyle = remember(pureBlack, isDark, tokens.surfaceColor) {
            HazeStyle(
                backgroundColor = tokens.surfaceColor,
                blurRadius = tokens.blurRadius,
                tint = HazeTint(tokens.surfaceColor.copy(alpha = if (pureBlack) 0.85f else 0.45f))
            )
        }

        var base = modifier
            .shadow(elevation = elevation, shape = shape, clip = false)
        
        if (hazeState != null) {
            base = base.hazeChild(state = hazeState, shape = shape, style = hazeStyle)
        }

        return base
            .background(color = tokens.surfaceColor, shape = shape)
            .border(
                width = borderWidth,
                brush = Brush.verticalGradient(
                    listOf(tokens.borderHighlightColor, tokens.borderColor)
                ),
                shape = shape
            )
    }

    /**
     * Palette cache to eliminate expensive repeated palette calculations.
     */
    private val paletteCache = androidx.collection.LruCache<String, Color>(64)

    fun getCachedColor(key: String): Color? = paletteCache[key]
    fun putCachedColor(key: String, color: Color) {
        paletteCache.put(key, color)
    }
}
