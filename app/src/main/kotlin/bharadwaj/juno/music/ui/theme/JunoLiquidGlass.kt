/*
 * Liquid Glass rendering pipeline uses Kyant0/backdrop (Apache-2.0) vendored at
 * bharadwaj.juno.music.ui.theme.backdrop, with configuration & vibrancy/lens
 * parameters adapted from BitChord (GPL-3.0, kushagrasinghx/BitChord) and
 * droplet magnification adapted from PrismalAGSL (MIT, styropyr0/PrismalAGSL).
 */
package bharadwaj.juno.music.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import bharadwaj.juno.music.ui.theme.backdrop.Backdrop
import bharadwaj.juno.music.ui.theme.backdrop.backdrops.LayerBackdrop
import bharadwaj.juno.music.ui.theme.backdrop.drawBackdrop
import bharadwaj.juno.music.ui.theme.backdrop.effects.blur
import bharadwaj.juno.music.ui.theme.backdrop.effects.colorControls
import bharadwaj.juno.music.ui.theme.backdrop.effects.dropletMagnify
import bharadwaj.juno.music.ui.theme.backdrop.effects.lens
import bharadwaj.juno.music.ui.theme.backdrop.highlight.Highlight
import bharadwaj.juno.music.ui.theme.backdrop.highlight.HighlightStyle
import bharadwaj.juno.music.ui.theme.backdrop.shadow.InnerShadow
import bharadwaj.juno.music.ui.theme.backdrop.shadow.Shadow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * The app content backdrop recorded by [MainActivity] or [BottomSheetPlayer]
 * for Liquid Glass surfaces.
 */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * Optional exported glass surface backdrop so an inner lens/capsule can sample
 * the blurred glass layer beneath it.
 */
val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/**
 * User-tunable Liquid Glass rendering configuration provided once at app root.
 */
@Immutable
data class LiquidGlassConfig(
    val enabled: Boolean = true,
    val blurScale: Float = 1.0f,
    val opacityScale: Float = 1.0f,
    val refractionEnabled: Boolean = true,
    val dispersionEnabled: Boolean = true,
    val magnifyEnabled: Boolean = true,
)

val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }

/**
 * Material hierarchy for JUNO's Liquid Glass surfaces.
 */
enum class GlassLevel {
    /** Prominent interactive surfaces and main player primary playback control. */
    Primary,
    /** Mini-player, secondary player buttons, search bar, and floating controls. */
    Secondary,
    /** Understated contextual pills, chips, and compact action surfaces. */
    Subtle,
    /** Dialogs, menus, and bottom sheets requiring higher text readability. */
    Overlay,
}

private data class GlassPreset(
    val blurDp: Float,
    val refractionHeightDp: Float,
    val refractionAmountDp: Float,
    val chromaticAberration: Boolean,
    val darkTintAlpha: Float,
    val lightTintAlpha: Float,
    val highlightWidthDp: Float,
    val darkHighlightAlpha: Float,
    val lightHighlightAlpha: Float,
    val saturation: Float,
)

/**
 * JUNO Liquid Glass Design System.
 */
object JunoLiquidGlass {

    private const val GLASS_RESOLUTION_SCALE = 0.33f

    private val PrimaryPreset = GlassPreset(
        blurDp = 4.0f,
        refractionHeightDp = 20f,
        refractionAmountDp = 24f,
        chromaticAberration = true,
        darkTintAlpha = 0.18f,
        lightTintAlpha = 0.34f,
        highlightWidthDp = 0.85f,
        darkHighlightAlpha = 0.56f,
        lightHighlightAlpha = 0.88f,
        saturation = 1.55f,
    )

    private val SecondaryPreset = GlassPreset(
        blurDp = 3.5f,
        refractionHeightDp = 16f,
        refractionAmountDp = 18f,
        chromaticAberration = true,
        darkTintAlpha = 0.16f,
        lightTintAlpha = 0.24f,
        highlightWidthDp = 0.75f,
        darkHighlightAlpha = 0.44f,
        lightHighlightAlpha = 0.78f,
        saturation = 1.52f,
    )

    private val SubtlePreset = GlassPreset(
        blurDp = 2.5f,
        refractionHeightDp = 10f,
        refractionAmountDp = 12f,
        chromaticAberration = false,
        darkTintAlpha = 0.12f,
        lightTintAlpha = 0.18f,
        highlightWidthDp = 0.55f,
        darkHighlightAlpha = 0.30f,
        lightHighlightAlpha = 0.62f,
        saturation = 1.40f,
    )

    private val OverlayPreset = GlassPreset(
        blurDp = 12.0f,
        refractionHeightDp = 18f,
        refractionAmountDp = 16f,
        chromaticAberration = false,
        darkTintAlpha = 0.64f,
        lightTintAlpha = 0.80f,
        highlightWidthDp = 0.75f,
        darkHighlightAlpha = 0.36f,
        lightHighlightAlpha = 0.75f,
        saturation = 1.35f,
    )

    private fun presetFor(level: GlassLevel): GlassPreset = when (level) {
        GlassLevel.Primary -> PrimaryPreset
        GlassLevel.Secondary -> SecondaryPreset
        GlassLevel.Subtle -> SubtlePreset
        GlassLevel.Overlay -> OverlayPreset
    }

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
     * Tactile spring press scale shared by Liquid Glass buttons and interactive surfaces.
     */
    @Composable
    fun Modifier.liquidGlassPress(
        interactionSource: InteractionSource,
        pressedScale: Float = 0.94f,
        enabled: Boolean = true,
    ): Modifier {
        val reducedMotion = isReducedMotionEnabled()
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (enabled && isPressed && !reducedMotion) pressedScale else 1f,
            animationSpec = if (reducedMotion) snap() else spring(
                dampingRatio = 0.65f,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "junoLiquidGlassPressScale",
        )
        return this.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }

    /**
     * Real GPU Liquid Glass modifier backed by Kyant0/backdrop & PrismalAGSL:
     * - Vibrancy saturation boost (`colorControls`)
     * - Crisp optical blur (`backdropScale = 0.33f`)
     * - AGSL `RuntimeShader` optical lens refraction + chromatic dispersion on API 33+
     * - Optional press-responsive `dropletMagnify` dome zoom
     * - Directional specular [HighlightStyle.Default], [InnerShadow], & [Shadow.Default]
     */
    @Composable
    fun Modifier.liquidGlass(
        shape: CornerBasedShape,
        surfaceTint: Color? = null,
        isDark: Boolean = isSystemInDarkTheme() || MaterialTheme.colorScheme.surface.luminance() <= 0.5f,
        level: GlassLevel = GlassLevel.Secondary,
        pressProgress: Float = 0f,
        enableMagnify: Boolean = false,
    ): Modifier {
        val backdrop = LocalAppBackdrop.current
        val reducedMotion = isReducedMotionEnabled()
        val config = LocalLiquidGlassConfig.current
        if (!config.enabled || !isRealTimeBlurSupported() || backdrop == null || reducedMotion) {
            return lightweightSurface(shape = shape, pureBlack = false, isDark = isDark)
        }

        val preset = presetFor(level)
        val exportedBackdrop = LocalGlassExport.current
        val density = LocalDensity.current
        val blurScale = config.blurScale.coerceIn(0.25f, 2.0f)
        val opacityScale = config.opacityScale.coerceIn(0.4f, 1.8f)
        val blurPx = with(density) { (preset.blurDp * blurScale).dp.toPx() } * GLASS_RESOLUTION_SCALE
        val lensHeightPx = with(density) { (preset.refractionHeightDp + 6f * pressProgress).dp.toPx() } * GLASS_RESOLUTION_SCALE
        val lensAmountPx = with(density) { (preset.refractionAmountDp + 8f * pressProgress).dp.toPx() } * GLASS_RESOLUTION_SCALE

        val themeTint = if (isDark) Color(0xFF101010) else Color(0xFFFAFAFA)
        val tintAlpha = ((if (isDark) preset.darkTintAlpha else preset.lightTintAlpha) * opacityScale).coerceIn(0.04f, 0.92f)
        val surfaceTintColor = surfaceTint ?: themeTint.copy(alpha = tintAlpha)

        val highlightAlpha = (if (isDark) preset.darkHighlightAlpha else preset.lightHighlightAlpha) +
            (0.18f * pressProgress).coerceAtMost(0.22f)
        val highlight = Highlight(
            width = (preset.highlightWidthDp + 0.25f * pressProgress).dp,
            blurRadius = 0.45.dp,
            alpha = if (isDark) 0.88f else 1f,
            style = HighlightStyle.Default(
                color = Color.White.copy(alpha = highlightAlpha.coerceIn(0f, 1f)),
                angle = 45f,
                falloff = 1.1f,
            ),
        )
        val innerShadow = InnerShadow(
            radius = 10.dp,
            offset = DpOffset(0.dp, 1.5.dp),
            color = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f),
            alpha = 1f,
        )

        return drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                colorControls(saturation = preset.saturation)
                blur(blurPx)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (enableMagnify && config.magnifyEnabled && pressProgress > 0.01f) {
                        dropletMagnify(bulge = 0.18f * pressProgress)
                    }
                    if (config.refractionEnabled) {
                        lens(
                            refractionHeight = lensHeightPx,
                            refractionAmount = lensAmountPx,
                            depthEffect = true,
                            chromaticAberration = preset.chromaticAberration && config.dispersionEnabled,
                        )
                    }
                }
            },
            highlight = { highlight },
            shadow = { Shadow.Default },
            innerShadow = { innerShadow },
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
        level: GlassLevel = GlassLevel.Secondary,
    ): Modifier {
        if (shape is CornerBasedShape && LocalAppBackdrop.current != null && isRealTimeBlurSupported() && !isReducedMotionEnabled()) {
            return liquidGlass(shape = shape, isDark = isDark, level = level)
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
        isDark: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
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
