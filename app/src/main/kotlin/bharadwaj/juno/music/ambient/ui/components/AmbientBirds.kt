package bharadwaj.juno.music.ambient.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.sin

/**
 * Renders small groups of birds flying along a curved path in the daytime.
 */
@Composable
fun AmbientBirds(
    seed: Long,
    modifier: Modifier = Modifier,
    silhouetteColor: Color = Color(0x28000000),
) {
    if (bharadwaj.juno.music.ui.theme.JunoLiquidGlass.isReducedMotionEnabled()) return

    var progress by remember(seed) { mutableStateOf(0f) }

    // Slow, natural distant flight (14 seconds)
    LaunchedEffect(seed) {
        progress = 0f
        val anim = androidx.compose.animation.core.Animatable(0f)
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 14_000, easing = LinearEasing)
        ) {
            progress = value
        }
    }

    val rand = remember(seed) { java.util.Random(seed) }

    // Small distant flock (2 to 3 birds)
    val groupSize = remember(seed) { rand.nextInt(2) + 2 }

    // Determine flight direction
    val flyLeftToRight = remember(seed) { rand.nextBoolean() }

    // Deterministic starting offsets for each distant bird
    val birdOffsets = remember(seed) {
        List(groupSize) {
            Offset(
                x = rand.nextFloat() * 34f - 17f,
                y = rand.nextFloat() * 22f - 11f
            )
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val startX = if (flyLeftToRight) -40f else w + 40f
        val endX = if (flyLeftToRight) w + 40f else -40f

        // Gentle arc in the upper sky
        val cx = startX + (endX - startX) * progress
        val cy = h * 0.24f + sin(progress * kotlin.math.PI.toFloat()) * -h * 0.09f

        birdOffsets.forEachIndexed { index, offset ->
            val bx = cx + offset.x
            val by = cy + offset.y

            // Slow, gentle gliding wing motion
            val wingSway = sin(progress * 18f + index * 1.4f) * 2.1f

            val path = Path().apply {
                moveTo(bx - 4.5f, by + wingSway)
                quadraticTo(bx - 2.2f, by - 1.4f, bx, by + 0.6f)
                quadraticTo(bx + 2.2f, by - 1.4f, bx + 4.5f, by + wingSway)
            }
            drawPath(
                path = path,
                color = silhouetteColor,
                style = Stroke(width = 1.15f)
            )
        }
    }
}
