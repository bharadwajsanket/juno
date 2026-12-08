/*
 * Liquid Glass rendering pipeline uses Kyant0/backdrop (Apache-2.0) vendored at
 * bharadwaj.juno.music.ui.theme.backdrop, with configuration & vibrancy/lens
 * parameters adapted from BitChord (GPL-3.0, kushagrasinghx/BitChord).
 */
package bharadwaj.juno.music.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import bharadwaj.juno.music.ui.theme.backdrop.Backdrop
import bharadwaj.juno.music.ui.theme.backdrop.backdrops.LayerBackdrop
import bharadwaj.juno.music.ui.theme.backdrop.drawBackdrop
import bharadwaj.juno.music.ui.theme.backdrop.effects.blur
import bharadwaj.juno.music.ui.theme.backdrop.effects.colorControls
import bharadwaj.juno.music.ui.theme.backdrop.effects.lens
import bharadwaj.juno.music.ui.theme.backdrop.highlight.Highlight
import bharadwaj.juno.music.ui.theme.backdrop.shadow.Shadow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * The app content backdrop recorded by [MainActivity] for Liquid Glass surfaces.
 */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * Optional exported glass surface backdrop so an inner lens/capsule can sample
 * the blurred glass layer beneath it.
 */
val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/**
 * JUNO Liquid Glass Design System.
 */
object JunoLiquidGlass {

    private const val VIBRANCY = 1f
    private const val BLUR_RADIUS_DP = 8f
    private const val LENS_HEIGHT = 0.5f
    private const val LENS_AMOUNT = 0.5f
    private const val LENS_MAX_DP = 48f
    private const val SURFACE_OPACITY = 0.40f
    private const val GLASS_RESOLUTION_SCALE = 0.33f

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

    @Composable
    fun contentColor(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

    /**
     * Real GPU Liquid Glass modifier backed by Kyant0/backdrop:
     * - Vibrancy saturation boost (`colorControls`)
     * - Crisp optical blur (`8.dp` at `0.33x` scale)
     * - AGSL `RuntimeShader` optical lens refraction + chromatic aberration on API 33+
     * - Directional specular [Highlight.Default] & soft [Shadow.Default]
     * - Controlled translucent surface tint (`0.40f` alpha)
     */
    @Composable
    fun Modifier.liquidGlass(
        shape: CornerBasedShape,
        surfaceTint: Color? = null,
        isDark: Boolean = isSystemInDarkTheme() || MaterialTheme.colorScheme.surface.luminance() <= 0.5f,
    ): Modifier {
        val backdrop = LocalAppBackdrop.current
        if (!isRealTimeBlurSupported() || backdrop == null) {
            return lightweightSurface(shape = shape, pureBlack = false, isDark = isDark)
        }

        val exportedBackdrop = LocalGlassExport.current
        val density = LocalDensity.current
        val blurPx = with(density) { BLUR_RADIUS_DP.dp.toPx() } * GLASS_RESOLUTION_SCALE
        val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * GLASS_RESOLUTION_SCALE
        val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * GLASS_RESOLUTION_SCALE

        val themeTint = if (isDark) Color(0xFF121212) else Color(0xFFFAFAFA)
        val surfaceTintColor = surfaceTint ?: themeTint.copy(alpha = SURFACE_OPACITY)

        return drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                colorControls(saturation = 1f + 0.5f * VIBRANCY)
                blur(blurPx)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(
                        refractionHeight = lensHeightPx,
                        refractionAmount = lensAmountPx,
                        depthEffect = true,
                        chromaticAberration = true,
                    )
                }
            },
            highlight = { Highlight.Default },
            shadow = { Shadow.Default },
            onDrawSurface = {
                drawRect(color = surfaceTintColor, size = size)
            },
            exportedBackdrop = exportedBackdrop,
            backdropScale = GLASS_RESOLUTION_SCALE,
        )
    }

    /**
     * Full Liquid Glass surface with optional [HazeState] backdrop blur fallback.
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
        if (shape is CornerBasedShape && LocalAppBackdrop.current != null && isRealTimeBlurSupported()) {
            return liquidGlass(shape = shape, isDark = isDark)
        }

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
     * Lightweight Liquid Glass surface without real-time backdrop capture/blur.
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
