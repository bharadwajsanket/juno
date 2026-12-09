package bharadwaj.juno.music.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Coordinates the expanded <-> compact Liquid Glass navigation & mini-player state
 * across all scrollable JUNO screens without hardcoding per-screen scroll states.
 */
@Stable
class AdaptiveNavigationState(
    private val collapseThresholdPx: Float,
    private val expandThresholdPx: Float,
) {
    var isCompact by mutableStateOf(false)
        private set

    private var accumulatedDeltaY = 0f

    fun expand() {
        isCompact = false
        accumulatedDeltaY = 0f
    }

    fun collapse() {
        isCompact = true
        accumulatedDeltaY = 0f
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            val dy = consumed.y
            // Ignore tiny jitter so stationary touches never flicker state
            if (abs(dy) < 1.5f) return Offset.Zero

            if (dy < 0f) {
                // Scrolling down (content moving up)
                if (accumulatedDeltaY > 0f) accumulatedDeltaY = 0f
                accumulatedDeltaY += dy
                if (!isCompact && -accumulatedDeltaY >= collapseThresholdPx) {
                    isCompact = true
                    accumulatedDeltaY = 0f
                }
            } else {
                // Scrolling up (content moving down)
                if (accumulatedDeltaY < 0f) accumulatedDeltaY = 0f
                accumulatedDeltaY += dy
                if (isCompact && accumulatedDeltaY >= expandThresholdPx) {
                    isCompact = false
                    accumulatedDeltaY = 0f
                }
            }
            return Offset.Zero
        }
    }
}

val LocalAdaptiveNavigationState = compositionLocalOf<AdaptiveNavigationState?> { null }

@Composable
fun rememberAdaptiveNavigationState(): AdaptiveNavigationState {
    val density = LocalDensity.current
    val collapsePx = with(density) { 48.dp.toPx() }
    val expandPx = with(density) { 28.dp.toPx() }
    return remember(collapsePx, expandPx) {
        AdaptiveNavigationState(
            collapseThresholdPx = collapsePx,
            expandThresholdPx = expandPx,
        )
    }
}
