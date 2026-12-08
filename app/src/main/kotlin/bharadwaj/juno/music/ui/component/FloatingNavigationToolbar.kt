/*
 * Adapted from BitChord's FloatingBottomBar (GPL-3.0, kushagrasinghx/BitChord)
 * for JUNO's navigation destinations, Haze backdrop, JTE theming, and haptics.
 */
package bharadwaj.juno.music.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bharadwaj.juno.music.ui.screens.Screens
import bharadwaj.juno.music.ui.theme.JunoLiquidGlass
import bharadwaj.juno.music.utils.HapticManager
import bharadwaj.juno.music.utils.HapticType
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import kotlin.math.abs
import kotlin.math.roundToInt

private val PillInset = 4.dp
private val NavBarGutter = 18.dp
private val NavBarLift = 6.dp
private val TabVerticalPadding = 6.dp
private val TabIconSize = 23.dp
private val TabIconLabelGap = 2.dp
private const val Stretch = 0.16f
private const val Squash = 0.5f

private val GlassSpring: AnimationSpec<Float> = spring(
    dampingRatio = 0.72f,
    stiffness = 320f,
)

/**
 * JUNO Liquid Glass Floating Navigation Pill.
 *
 * Adapted from BitChord's `FloatingBottomBar`:
 * - Continuous horizontal rounded pill (`RoundedCornerShape(50)`)
 * - Haze-backed frosted glass with directional top-edge specular rim
 * - Spring-driven sliding selection pill with liquid stretch/squash during travel
 * - Horizontal drag scrubbing across destinations with haptic feedback
 */
@Composable
fun FloatingNavigationToolbar(
    items: NavigationItemsList,
    pureBlack: Boolean,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    isSelected: (Screens) -> Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    val density = LocalDensity.current
    val reducedMotion = JunoLiquidGlass.isReducedMotionEnabled()
    val glassSpec: AnimationSpec<Float> = if (reducedMotion) snap() else GlassSpring
    val isDark = pureBlack || isSystemInDarkTheme() || MaterialTheme.colorScheme.surface.luminance() <= 0.5f

    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val tabs = items.items
    val selectedIndex = remember(tabs, isSelected) {
        tabs.indexOfFirst { isSelected(it) }.coerceAtLeast(0)
    }

    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    val gapPx = with(density) { 4.dp.toPx() }
    val n = tabs.size.coerceAtLeast(1)

    val tabWidthPx = if (rowSize.width > 0) (rowSize.width - gapPx * (n - 1)) / n else 0f
    val tabStepPx = if (rowSize.width > 0) (rowSize.width + gapPx) / n else 0f

    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentTabStepPx by rememberUpdatedState(tabStepPx)
    val currentLastIndex by rememberUpdatedState(tabs.lastIndex.coerceAtLeast(0))
    val currentTabs by rememberUpdatedState(tabs)
    val currentOnItemClick by rememberUpdatedState(onItemClick)

    val pillTargetPx = if (tabStepPx > 0f) {
        (selectedIndex * tabStepPx + dragOffset).coerceIn(0f, (n - 1) * tabStepPx)
    } else 0f

    val animatedPillOffset by animateFloatAsState(
        targetValue = pillTargetPx,
        animationSpec = glassSpec,
        label = "junoLiquidPillOffset",
    )

    val lag = if (tabStepPx > 0f) {
        (abs(pillTargetPx - animatedPillOffset) / tabStepPx).coerceIn(0f, 1f)
    } else 0f

    var lastHapticTab by remember { mutableIntStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex) {
        dragOffset = 0f
        lastHapticTab = selectedIndex
    }

    val useBlur = JunoLiquidGlass.isRealTimeBlurSupported() && !reducedMotion
    val surfaceColor = when {
        pureBlack -> Color(0xFF0A0A0A).copy(alpha = if (useBlur) 0.58f else 0.86f)
        isDark -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (useBlur) 0.46f else 0.84f)
        else -> Color(0xFFFAFAFA).copy(alpha = if (useBlur) 0.68f else 0.90f)
    }

    val hazeStyle = remember(surfaceColor, isDark) {
        HazeStyle(
            backgroundColor = surfaceColor,
            blurRadius = 20.dp,
            tint = HazeTint(surfaceColor.copy(alpha = if (isDark) 0.32f else 0.45f)),
        )
    }

    val topRim = if (isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.80f)
    val bottomRim = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    val indicatorFill = if (isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.62f)
    }
    val indicatorTopRim = if (isDark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.90f)
    val indicatorBottomRim = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = NavBarGutter)
            .padding(bottom = NavBarLift),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 10.dp,
                    shape = pillShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.32f),
                )
                .clip(pillShape)
                .then(
                    if (useBlur) {
                        Modifier.hazeChild(state = hazeState, shape = pillShape, style = hazeStyle)
                    } else {
                        Modifier
                    },
                )
                .background(color = surfaceColor, shape = pillShape)
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(listOf(topRim, bottomRim)),
                    shape = pillShape,
                )
                .padding(PillInset),
        ) {
            if (tabWidthPx > 0f && rowSize.height > 0) {
                Box(
                    modifier = Modifier
                        .width(with(density) { tabWidthPx.toDp() })
                        .height(with(density) { rowSize.height.toDp() })
                        .graphicsLayer {
                            translationX = animatedPillOffset
                            scaleX = 1f + lag * Stretch
                            scaleY = 1f - lag * Stretch * Squash
                        }
                        .clip(pillShape)
                        .background(color = indicatorFill, shape = pillShape)
                        .border(
                            width = 0.5.dp,
                            brush = Brush.verticalGradient(listOf(indicatorTopRim, indicatorBottomRim)),
                            shape = pillShape,
                        ),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { rowSize = it }
                    .pointerInput(Unit) {
                        var totalDrag = 0f
                        var dragStartIndex = currentSelectedIndex
                        detectHorizontalDragGestures(
                            onDragStart = {
                                totalDrag = 0f
                                dragStartIndex = currentSelectedIndex
                            },
                            onDragCancel = { dragOffset = 0f },
                            onDragEnd = {
                                val step = currentTabStepPx
                                if (step > 0f) {
                                    val absoluteIndexFloat = (dragStartIndex + totalDrag / step)
                                        .coerceIn(0f, currentLastIndex.toFloat())
                                    val newIndex = absoluteIndexFloat.roundToInt()
                                    if (newIndex != currentSelectedIndex && newIndex in currentTabs.indices) {
                                        currentOnItemClick(currentTabs[newIndex], false)
                                    }
                                }
                                dragOffset = 0f
                            },
                            onHorizontalDrag = { _, delta ->
                                val step = currentTabStepPx
                                if (step <= 0f) return@detectHorizontalDragGestures
                                totalDrag += delta
                                val absoluteIndexFloat = (dragStartIndex + totalDrag / step)
                                    .coerceIn(0f, currentLastIndex.toFloat())
                                dragOffset = absoluteIndexFloat * step - currentSelectedIndex * step

                                val approxTab = absoluteIndexFloat.roundToInt()
                                if (approxTab != lastHapticTab) {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    lastHapticTab = approxTab
                                }
                            },
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val baseContent = if (isDark) Color.White else Color.Black
                tabs.forEachIndexed { index, screen ->
                    val selected = index == selectedIndex
                    FloatingNavigationToolbarItem(
                        screen = screen,
                        selected = selected,
                        glassSpec = glassSpec,
                        selectedColor = baseContent,
                        unselectedColor = baseContent.copy(alpha = 0.62f),
                        onClick = {
                            hapticManager.performHaptic(HapticType.MEDIUM)
                            onItemClick(screen, isSelected(screen))
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingNavigationToolbarItem(
    screen: Screens,
    selected: Boolean,
    glassSpec: AnimationSpec<Float>,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tintColor by animateColorAsState(
        targetValue = if (selected) selectedColor else unselectedColor,
        animationSpec = tween(durationMillis = 180),
        label = "junoNavTint",
    )

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 1.0f,
        animationSpec = glassSpec,
        label = "junoNavIconScale",
    )

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = TabVerticalPadding),
    ) {
        Icon(
            painter = painterResource(if (selected) screen.iconIdActive else screen.iconIdInactive),
            contentDescription = stringResource(screen.titleId),
            tint = tintColor,
            modifier = Modifier
                .size(TabIconSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
        Spacer(Modifier.height(TabIconLabelGap))
        Text(
            text = stringResource(screen.titleId),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.35.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = tintColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
