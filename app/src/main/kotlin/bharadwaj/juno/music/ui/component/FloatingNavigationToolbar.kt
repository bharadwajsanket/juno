package bharadwaj.juno.music.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import bharadwaj.juno.music.ui.screens.Screens
import bharadwaj.juno.music.utils.HapticManager
import bharadwaj.juno.music.utils.HapticType
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * JUNO Liquid Glass Floating Navigation Dock.
 * - Refined floating glass pill dock
 * - Translucent frosted surface with specular top highlight border
 * - Sliding liquid glass selection pill for selected item
 * - Clean, spacious iconography with haptic feedback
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

    // 90% transparent liquid glass dock
    val baseBgColor = if (pureBlack) {
        Color.Black.copy(alpha = 0.10f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.12f)
    }

    val borderColor = if (pureBlack) {
        Color.White.copy(alpha = 0.20f)
    } else {
        Color.White.copy(alpha = 0.28f)
    }

    val themeSurface = MaterialTheme.colorScheme.surface
    val hazeStyle = remember(pureBlack, themeSurface) {
        HazeStyle(
            backgroundColor = (if (pureBlack) Color.Black else themeSurface).copy(alpha = 0.10f),
            blurRadius = 24.dp,
            tint = HazeTint((if (pureBlack) Color.Black else themeSurface).copy(alpha = 0.08f))
        )
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(32.dp),
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.15f),
                    spotColor = Color.Black.copy(alpha = 0.25f)
                )
                .hazeChild(state = hazeState, shape = RoundedCornerShape(32.dp), style = hazeStyle)
                .background(
                    color = baseBgColor,
                    shape = RoundedCornerShape(32.dp)
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.45f),
                            borderColor.copy(alpha = 0.20f)
                        )
                    ),
                    shape = RoundedCornerShape(32.dp)
                )
        ) {
            val itemCount = items.items.size.coerceAtLeast(1)
            val horizontalPadding = 8.dp
            val verticalPadding = 5.dp
            val totalUsableWidth = maxWidth - (horizontalPadding * 2)
            val itemSlotWidth = totalUsableWidth / itemCount

            var activeIndex by remember {
                val initial = items.items.indexOfFirst { isSelected(it) }
                mutableIntStateOf(if (initial >= 0) initial else 0)
            }

            val routeIndex = items.items.indexOfFirst { isSelected(it) }
            LaunchedEffect(routeIndex) {
                if (routeIndex >= 0 && routeIndex != activeIndex) {
                    activeIndex = routeIndex
                }
            }

            val animatedPillOffset by animateDpAsState(
                targetValue = itemSlotWidth * activeIndex,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "slidingPillOffset"
            )

            // ── Single Fluid Sliding Liquid Glass Selection Pill ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding)
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = animatedPillOffset)
                        .width(itemSlotWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(26.dp),
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.15f),
                            spotColor = Color.Black.copy(alpha = 0.25f)
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            if (pureBlack) Color.White.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.22f)
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.50f),
                                    Color.White.copy(alpha = 0.15f)
                                )
                            ),
                            RoundedCornerShape(26.dp)
                        )
                )
            }

            // ── Navigation Items (Icons & Interactions) ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                items.items.forEachIndexed { index, screen ->
                    val selected = isSelected(screen) || activeIndex == index
                    FloatingNavigationToolbarItem(
                        screen = screen,
                        selected = selected,
                        pureBlack = pureBlack,
                        onClick = {
                            activeIndex = index
                            hapticManager.performHaptic(HapticType.MEDIUM)
                            onItemClick(screen, isSelected(screen))
                        },
                        modifier = Modifier.weight(1f)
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
    pureBlack: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeColor = if (pureBlack) Color.White else MaterialTheme.colorScheme.primary
    val inactiveColor = if (pureBlack) Color.White.copy(alpha = 0.55f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f)

    val tintColor by animateColorAsState(
        targetValue = if (selected) activeColor else inactiveColor,
        animationSpec = tween(durationMillis = 180),
        label = "navTintColor"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.15f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "iconScale"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(26.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(if (selected) screen.iconIdActive else screen.iconIdInactive),
            contentDescription = stringResource(screen.titleId),
            tint = tintColor,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
    }
}
