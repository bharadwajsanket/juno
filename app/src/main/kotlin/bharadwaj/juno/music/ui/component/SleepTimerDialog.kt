package bharadwaj.juno.music.ui.component

import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.luminance
import bharadwaj.juno.music.R
import bharadwaj.juno.music.playback.SleepTimer
import bharadwaj.juno.music.utils.HapticManager
import bharadwaj.juno.music.utils.HapticType
import bharadwaj.juno.music.utils.makeTimeString
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Minimal glassmorphic drop-up popover for Sleep Timer.
 * Adapts seamlessly to the current song's album artwork colors with subtle glassmorphism
 * and smooth, non-intrusive native styling.
 */
@Composable
fun SleepTimerDropUp(
    sleepTimer: SleepTimer,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    artworkColors: List<Color> = emptyList(),
) {
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }

    // Adaptive accent extracted from album artwork
    val adaptiveAccent = remember(artworkColors) {
        artworkColors.firstOrNull()?.copy(alpha = 1f) ?: Color(0xFFE0A96D)
    }

    var selectedMinutes by remember { mutableFloatStateOf(30f) }
    var stopAtEndOfSong by remember { mutableStateOf(sleepTimer.pauseWhenSongEnd) }

    val isActive = sleepTimer.isActive
    var remainingMillis by remember {
        mutableLongStateOf(
            if (sleepTimer.triggerTime != -1L) maxOf(0L, sleepTimer.triggerTime - System.currentTimeMillis())
            else -1L
        )
    }

    LaunchedEffect(isActive, sleepTimer.triggerTime) {
        while (sleepTimer.triggerTime != -1L) {
            val rem = maxOf(0L, sleepTimer.triggerTime - System.currentTimeMillis())
            remainingMillis = rem
            if (rem <= 0L) break
            delay(1000L)
        }
    }

    val shape = RoundedCornerShape(28.dp)
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Subtle native glassmorphic surface
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 20.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.60f)
            )
            .clip(shape),
        shape = shape,
        color = Color(0xEB111216), // Dark sleek glass
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.16f),
                    adaptiveAccent.copy(alpha = 0.12f),
                    Color.White.copy(alpha = 0.04f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (isLandscape) 12.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Row: Minimal Disc Badge + Title + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(adaptiveAccent.copy(alpha = 0.14f))
                            .border(1.dp, adaptiveAccent.copy(alpha = 0.28f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.sleep_timer),
                            contentDescription = null,
                            tint = adaptiveAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.sleep_timer),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = if (isActive) "Timer active" else "Pauses audio automatically",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        hapticManager.performHaptic(HapticType.LIGHT)
                        onDismiss()
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.50f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 14.dp))

            if (isLandscape) {
                // ═══════════════════════════════════════════════════════
                // LANDSCAPE MODE: 2-COLUMN RESPONSIVE LAYOUT
                // ═══════════════════════════════════════════════════════
                if (isActive) {
                    val statusText = when {
                        sleepTimer.pauseWhenSongEnd -> stringResource(R.string.end_of_song)
                        remainingMillis > 0L -> makeTimeString(remainingMillis)
                        else -> "Stopping playback..."
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Column: Countdown Display
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                                .padding(vertical = 12.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "AUDIO STOPS IN",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        fontSize = 10.sp
                                    ),
                                    color = adaptiveAccent
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        // Right Column: Quick Extends + Stop Button
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!sleepTimer.pauseWhenSongEnd && remainingMillis > 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(5, 15, 30).forEach { addMins ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White.copy(alpha = 0.07f))
                                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                                .clickable {
                                                    hapticManager.performHaptic(HapticType.LIGHT)
                                                    val curRem = maxOf(0L, sleepTimer.triggerTime - System.currentTimeMillis())
                                                    val curMins = (curRem / 60000L).toInt()
                                                    sleepTimer.start(curMins + addMins)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "+$addMins m",
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(Color(0x28FF5252))
                                    .border(1.dp, Color(0x66FF5252), RoundedCornerShape(percent = 50))
                                    .clickable {
                                        hapticManager.performHaptic(HapticType.MEDIUM)
                                        sleepTimer.clear()
                                        onDismiss()
                                    }
                            ) {
                                Text(
                                    text = "Stop Sleep Timer",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = Color(0xFFFF8A80)
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Column: Readout + End of song pill
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (stopAtEndOfSong) stringResource(R.string.end_of_song)
                                       else "${selectedMinutes.roundToInt()} minutes",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 20.sp
                                )
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (stopAtEndOfSong) adaptiveAccent.copy(alpha = 0.20f)
                                        else Color.White.copy(alpha = 0.05f)
                                    )
                                    .border(
                                        1.dp,
                                        if (stopAtEndOfSong) adaptiveAccent.copy(alpha = 0.60f)
                                        else Color.White.copy(alpha = 0.09f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        hapticManager.performHaptic(HapticType.LIGHT)
                                        stopAtEndOfSong = !stopAtEndOfSong
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.music_note),
                                        contentDescription = null,
                                        tint = if (stopAtEndOfSong) Color.White else Color.White.copy(alpha = 0.55f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Stop at end of song",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (stopAtEndOfSong) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = 12.sp
                                        ),
                                        color = if (stopAtEndOfSong) Color.White else Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        // Right Column: Presets + Slider + Start button
                        Column(
                            modifier = Modifier.weight(1.2f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(15f, 30f, 45f, 60f).forEach { mins ->
                                    val isSelected = !stopAtEndOfSong && selectedMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) adaptiveAccent.copy(alpha = 0.25f)
                                                else Color.White.copy(alpha = 0.06f)
                                            )
                                            .border(
                                                1.dp,
                                                if (isSelected) adaptiveAccent.copy(alpha = 0.70f)
                                                else Color.White.copy(alpha = 0.10f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                hapticManager.performHaptic(HapticType.LIGHT)
                                                stopAtEndOfSong = false
                                                selectedMinutes = mins
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${mins.toInt()}m",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.75f),
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }

                            Slider(
                                value = selectedMinutes,
                                onValueChange = {
                                    if (stopAtEndOfSong) stopAtEndOfSong = false
                                    selectedMinutes = it
                                },
                                valueRange = 5f..120f,
                                colors = SliderDefaults.colors(
                                    thumbColor = adaptiveAccent,
                                    activeTrackColor = adaptiveAccent,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier.fillMaxWidth().height(26.dp)
                            )

                            val isLightAccent = adaptiveAccent.luminance() > 0.55f
                            val buttonTextColor = if (isLightAccent) Color(0xFF101014) else Color.White

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(adaptiveAccent)
                                    .clickable {
                                        hapticManager.performHaptic(HapticType.MEDIUM)
                                        if (stopAtEndOfSong) {
                                            sleepTimer.start(-1)
                                        } else {
                                            sleepTimer.start(selectedMinutes.roundToInt())
                                        }
                                        onDismiss()
                                    }
                            ) {
                                Text(
                                    text = "Start Timer",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = buttonTextColor
                                )
                            }
                        }
                    }
                }
            } else {
                // ═══════════════════════════════════════════════════════
                // PORTRAIT MODE: ORIGINAL COLUMN LAYOUT
                // ═══════════════════════════════════════════════════════
                if (isActive) {
                    // ── Active Timer View ──
                    val statusText = when {
                        sleepTimer.pauseWhenSongEnd -> stringResource(R.string.end_of_song)
                        remainingMillis > 0L -> makeTimeString(remainingMillis)
                        else -> "Stopping playback..."
                    }

                    // Minimal Glass Countdown Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(18.dp))
                            .padding(vertical = 16.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "AUDIO STOPS IN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 10.5.sp
                                ),
                                color = adaptiveAccent
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 32.sp
                                ),
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Quick Extend Chips (+5m, +15m, +30m)
                    if (!sleepTimer.pauseWhenSongEnd && remainingMillis > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 15, 30).forEach { addMins ->
                                val extInteraction = remember { MutableInteractionSource() }
                                val isExtPressed by extInteraction.collectIsPressedAsState()
                                val extScale by animateFloatAsState(
                                    targetValue = if (isExtPressed) 0.94f else 1.0f,
                                    animationSpec = tween(durationMillis = 150),
                                    label = "extScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .graphicsLayer { scaleX = extScale; scaleY = extScale }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.07f))
                                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                        .clickable(
                                            interactionSource = extInteraction,
                                            indication = null,
                                            onClick = {
                                                hapticManager.performHaptic(HapticType.LIGHT)
                                                val curRem = maxOf(0L, sleepTimer.triggerTime - System.currentTimeMillis())
                                                val curMins = (curRem / 60000L).toInt()
                                                sleepTimer.start(curMins + addMins)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+$addMins min",
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Stop Timer Button (Subtle frosted coral outline)
                    val stopInteraction = remember { MutableInteractionSource() }
                    val isStopPressed by stopInteraction.collectIsPressedAsState()
                    val stopScale by animateFloatAsState(
                        targetValue = if (isStopPressed) 0.95f else 1.0f,
                        animationSpec = tween(durationMillis = 150),
                        label = "stopScale"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .graphicsLayer { scaleX = stopScale; scaleY = stopScale }
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color(0x28FF5252))
                            .border(1.dp, Color(0x66FF5252), RoundedCornerShape(percent = 50))
                            .clickable(
                                interactionSource = stopInteraction,
                                indication = null,
                                onClick = {
                                    hapticManager.performHaptic(HapticType.MEDIUM)
                                    sleepTimer.clear()
                                    onDismiss()
                                }
                            )
                    ) {
                        Text(
                            text = "Stop Sleep Timer",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color(0xFFFF8A80)
                        )
                    }
                } else {
                    // ── Setting New Timer ──
                    Text(
                        text = if (stopAtEndOfSong) stringResource(R.string.end_of_song)
                               else "${selectedMinutes.roundToInt()} minutes",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 26.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Minimal Preset Chips (15m, 30m, 45m, 60m)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(15f, 30f, 45f, 60f)
                        presets.forEach { mins ->
                            val isSelected = !stopAtEndOfSong && selectedMinutes == mins
                            val chipInteraction = remember { MutableInteractionSource() }
                            val isChipPressed by chipInteraction.collectIsPressedAsState()
                            val chipScale by animateFloatAsState(
                                targetValue = if (isChipPressed) 0.94f else 1.0f,
                                animationSpec = tween(durationMillis = 150),
                                label = "chipScale"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .graphicsLayer { scaleX = chipScale; scaleY = chipScale }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) adaptiveAccent.copy(alpha = 0.22f)
                                        else Color.White.copy(alpha = 0.05f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) adaptiveAccent.copy(alpha = 0.70f)
                                        else Color.White.copy(alpha = 0.08f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(
                                        interactionSource = chipInteraction,
                                        indication = null,
                                        onClick = {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            stopAtEndOfSong = false
                                            selectedMinutes = mins
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${mins.toInt()}m",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) adaptiveAccent else Color.White.copy(alpha = 0.75f)
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Smooth Continuous Slider (Artwork-adaptive track)
                    Slider(
                        value = selectedMinutes,
                        onValueChange = {
                            if (stopAtEndOfSong) stopAtEndOfSong = false
                            selectedMinutes = it
                        },
                        valueRange = 5f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = adaptiveAccent,
                            activeTrackColor = adaptiveAccent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // End of Song Option (Subtle glass pill)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (stopAtEndOfSong) adaptiveAccent.copy(alpha = 0.20f)
                                else Color.White.copy(alpha = 0.04f)
                            )
                            .border(
                                1.dp,
                                if (stopAtEndOfSong) adaptiveAccent.copy(alpha = 0.70f)
                                else Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                hapticManager.performHaptic(HapticType.LIGHT)
                                stopAtEndOfSong = !stopAtEndOfSong
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.music_note),
                                contentDescription = null,
                                tint = if (stopAtEndOfSong) adaptiveAccent else Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Stop at end of current song",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (stopAtEndOfSong) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 13.5.sp
                                ),
                                color = if (stopAtEndOfSong) adaptiveAccent else Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action CTA Button: Minimal Native Glass Capsule tinted by artwork
                    val isLightAccent = adaptiveAccent.luminance() > 0.55f
                    val buttonTextColor = if (isLightAccent) Color(0xFF101014) else Color.White

                    val startInteraction = remember { MutableInteractionSource() }
                    val isStartPressed by startInteraction.collectIsPressedAsState()
                    val startScale by animateFloatAsState(
                        targetValue = if (isStartPressed) 0.95f else 1.0f,
                        animationSpec = tween(durationMillis = 150),
                        label = "startScale"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .graphicsLayer { scaleX = startScale; scaleY = startScale }
                            .shadow(
                                elevation = 6.dp,
                                shape = RoundedCornerShape(percent = 50),
                                ambientColor = adaptiveAccent.copy(alpha = 0.35f),
                                spotColor = adaptiveAccent.copy(alpha = 0.45f)
                            )
                            .clip(RoundedCornerShape(percent = 50))
                            .background(adaptiveAccent)
                            .clickable(
                                interactionSource = startInteraction,
                                indication = null,
                                onClick = {
                                    hapticManager.performHaptic(HapticType.MEDIUM)
                                    if (stopAtEndOfSong) {
                                        sleepTimer.start(-1)
                                    } else {
                                        sleepTimer.start(selectedMinutes.roundToInt())
                                    }
                                    onDismiss()
                                }
                            )
                    ) {
                        Text(
                            text = "Start Timer",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = buttonTextColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Modern JUNO Sleep Timer Dialog with minimal glassmorphism, used when invoked in modal contexts (e.g. Queue).
 */
@Composable
fun JTEModernSleepTimerDialog(
    sleepTimer: SleepTimer,
    onDismiss: () -> Unit,
    artworkColors: List<Color> = emptyList(),
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SleepTimerDropUp(
            sleepTimer = sleepTimer,
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp),
            artworkColors = artworkColors
        )
    }
}
