

package bharadwaj.juno.music.ui.player

import bharadwaj.juno.music.ui.theme.JUNOMotion

import android.content.res.Configuration
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import bharadwaj.juno.music.LocalDatabase
import bharadwaj.juno.music.LocalPlayerConnection
import bharadwaj.juno.music.R
import bharadwaj.juno.music.constants.CropAlbumArtKey
import bharadwaj.juno.music.constants.DarkModeKey
import bharadwaj.juno.music.constants.MiniPlayerBackgroundStyleKey
import bharadwaj.juno.music.constants.MiniPlayerDoubleTapActionKey
import bharadwaj.juno.music.constants.MiniPlayerGestureAction
import bharadwaj.juno.music.constants.MiniPlayerLongPressActionKey
import bharadwaj.juno.music.constants.MiniPlayerSwipeLeftActionKey
import bharadwaj.juno.music.constants.MiniPlayerSwipeRightActionKey
import bharadwaj.juno.music.constants.MiniPlayerTapActionKey
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import bharadwaj.juno.music.constants.FloatingToolbarBottomPadding
import bharadwaj.juno.music.constants.FloatingToolbarHeight
import bharadwaj.juno.music.constants.MiniPlayerBottomSpacing
import bharadwaj.juno.music.constants.MiniPlayerHeight
import bharadwaj.juno.music.ui.component.LocalAdaptiveNavigationState
import bharadwaj.juno.music.constants.PlayerBackgroundStyle
import bharadwaj.juno.music.constants.PureBlackMiniPlayerKey
import bharadwaj.juno.music.constants.SwipeSensitivityKey
import bharadwaj.juno.music.constants.SwipeThumbnailKey
import bharadwaj.juno.music.constants.ThumbnailCornerRadius
import bharadwaj.juno.music.constants.UseNewMiniPlayerDesignKey
import bharadwaj.juno.music.db.entities.ArtistEntity
import bharadwaj.juno.music.models.MediaMetadata
import bharadwaj.juno.music.playback.CastConnectionHandler
import bharadwaj.juno.music.playback.PlayerConnection
import bharadwaj.juno.music.ui.screens.settings.DarkMode
import bharadwaj.juno.music.ui.theme.GlassLevel
import bharadwaj.juno.music.ui.theme.JunoLiquidGlass
import bharadwaj.juno.music.ui.theme.JunoLiquidGlass.liquidGlass
import bharadwaj.juno.music.ui.theme.LocalAppBackdrop
import bharadwaj.juno.music.ui.theme.PlayerColorExtractor
import bharadwaj.juno.music.utils.rememberEnumPreference
import bharadwaj.juno.music.utils.rememberPreference
import bharadwaj.juno.music.utils.HapticManager
import bharadwaj.juno.music.utils.HapticType
import bharadwaj.juno.music.junomusic.AudioDeviceBottomSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import bharadwaj.juno.music.junomusic.isBluetoothHeadphoneConnected
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import bharadwaj.juno.music.ui.component.Icon as MIcon


@Stable
class ProgressState(
    private val positionState: MutableLongState,
    private val durationState: MutableLongState
) {
    val progress: Float
        get() {
            val duration = durationState.longValue
            return if (duration > 0) (positionState.longValue.toFloat() / duration).coerceIn(0f, 1f) else 0f
        }
}

@Suppress("DEPRECATION")
@Composable
fun Modifier.physicalClickable(
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    hapticType: HapticType? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.965f else 1.0f,
        animationSpec = if (isPressed) {
            JUNOMotion.FastFloatSpec
        } else {
            JUNOMotion.EmphasizedSpring
        },
        label = "click_scale"
    )
    val opacity by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1.0f,
        animationSpec = if (isPressed) {
            JUNOMotion.FastFloatSpec
        } else {
            JUNOMotion.EmphasizedSpring
        },
        label = "click_opacity"
    )
    val context = androidx.compose.ui.platform.LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }

    val rippleIndication = androidx.compose.material3.ripple(
        bounded = true,
        radius = 24.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    )

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = opacity
        }
        .clickable(
            interactionSource = interactionSource,
            indication = rippleIndication,
            enabled = enabled,
            onClick = {
                if (hapticType != null) {
                    hapticManager.performHaptic(hapticType)
                }
                onClick()
            }
        )
}

@Composable
fun MiniPlayer(
    positionState: MutableLongState,
    durationState: MutableLongState,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val useNewMiniPlayerDesign by rememberPreference(UseNewMiniPlayerDesignKey, true)
    
    
    val progressState = remember { ProgressState(positionState, durationState) }

    if (useNewMiniPlayerDesign) {
        NewMiniPlayer(
            progressState = progressState,
            onExpand = onExpand,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            LegacyMiniPlayer(
                progressState = progressState,
                onExpand = onExpand,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}





@Composable
private fun NewMiniPlayer(
    progressState: ProgressState,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    
    val pureBlack by rememberPreference(PureBlackMiniPlayerKey, defaultValue = false)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }
    
    val miniPlayerBackground by rememberEnumPreference(MiniPlayerBackgroundStyleKey, defaultValue = PlayerBackgroundStyle.DEFAULT)
    
    val playbackState by playerConnection.playbackState.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    
    val castHandler = remember(playerConnection) {
        try {
            playerConnection.service.castConnectionHandler
        } catch (e: Exception) {
            null
        }
    }
    val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }

    var showAudioDeviceBottomSheet by remember { mutableStateOf(false) }

    val swipeSensitivity by rememberPreference(SwipeSensitivityKey, 0.50f)
    val swipeThumbnailPref by rememberPreference(SwipeThumbnailKey, true)
    val tapAction by rememberEnumPreference(MiniPlayerTapActionKey, MiniPlayerGestureAction.OPEN_PLAYER)
    val doubleTapAction by rememberEnumPreference(MiniPlayerDoubleTapActionKey, MiniPlayerGestureAction.DISABLED)
    val swipeLeftAction by rememberEnumPreference(MiniPlayerSwipeLeftActionKey, MiniPlayerGestureAction.NEXT_TRACK)
    val swipeRightAction by rememberEnumPreference(MiniPlayerSwipeRightActionKey, MiniPlayerGestureAction.PREVIOUS_TRACK)
    val longPressAction by rememberEnumPreference(MiniPlayerLongPressActionKey, MiniPlayerGestureAction.AUDIO_DEVICE)

    val hapticManager = remember { HapticManager.getInstance(context) }
    val executeMiniPlayerGesture: (MiniPlayerGestureAction) -> Unit = { action ->
        when (action) {
            MiniPlayerGestureAction.OPEN_PLAYER -> {
                hapticManager.performHaptic(HapticType.LIGHT)
                onExpand()
            }
            MiniPlayerGestureAction.PLAY_PAUSE -> {
                hapticManager.performHaptic(HapticType.MEDIUM)
                playerConnection.togglePlayPause()
            }
            MiniPlayerGestureAction.NEXT_TRACK -> {
                if (canSkipNext) {
                    hapticManager.performHaptic(HapticType.MEDIUM)
                    playerConnection.seekToNext()
                }
            }
            MiniPlayerGestureAction.PREVIOUS_TRACK -> {
                if (canSkipPrevious) {
                    hapticManager.performHaptic(HapticType.MEDIUM)
                    playerConnection.seekToPrevious()
                }
            }
            MiniPlayerGestureAction.TOGGLE_LIKE -> {
                hapticManager.performHaptic(HapticType.LIGHT)
                playerConnection.toggleLike()
            }
            MiniPlayerGestureAction.AUDIO_DEVICE -> {
                hapticManager.performHaptic(HapticType.MEDIUM)
                showAudioDeviceBottomSheet = true
            }
            MiniPlayerGestureAction.DISABLED -> Unit
        }
    }
    
    val isListenTogetherGuest = false
    val swipeThumbnail = swipeThumbnailPref
    
    val layoutDirection = LocalLayoutDirection.current
    val coroutineScope = rememberCoroutineScope()
    
    val configuration = LocalConfiguration.current
    val isTabletLandscape = remember(configuration.screenWidthDp, configuration.orientation) {
        configuration.screenWidthDp >= 600 && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    val offsetXAnimatable = remember { Animatable(0f) }
    var dragStartTime by remember { mutableLongStateOf(0L) }
    var totalDragDistance by remember { mutableFloatStateOf(0f) }

    val animationSpec = remember {
        spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    }

    val autoSwipeThreshold = remember(swipeSensitivity) {
        (600 / (1f + kotlin.math.exp(-(-11.44748 * swipeSensitivity + 9.04945)))).roundToInt()
    }

    val (gradientColors, onGradientColorsChange) = remember { mutableStateOf<List<Color>>(emptyList()) }

    MiniPlayerColorExtractor(
        mediaMetadata = mediaMetadata,
        miniPlayerBackground = miniPlayerBackground,
        onGradientColorsChange = onGradientColorsChange
    )
    
    val isDynamicBackground = miniPlayerBackground != PlayerBackgroundStyle.DEFAULT &&
        miniPlayerBackground != PlayerBackgroundStyle.GLASS
    val useBackdropGlass = miniPlayerBackground == PlayerBackgroundStyle.GLASS &&
        JunoLiquidGlass.isRealTimeBlurSupported() &&
        LocalAppBackdrop.current != null
    val useDynamicSurfaceColors = isDynamicBackground && !useBackdropGlass
    val opacity = if (useDarkTheme) 0.97f else 1.0f
    val backgroundColor = (if (pureBlack && useDarkTheme) Color.Black else MaterialTheme.colorScheme.surfaceContainer).copy(alpha = opacity)
    
    val primaryColor = if (useDynamicSurfaceColors) Color.White else MaterialTheme.colorScheme.primary
    val outlineColor = if (useDynamicSurfaceColors) Color.White.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
    val onSurfaceColor = if (useDynamicSurfaceColors) Color.White else MaterialTheme.colorScheme.onSurface
    val errorColor = MaterialTheme.colorScheme.error

    val miniPillShape = remember { RoundedCornerShape(percent = 50) }
    val adaptiveNavState = LocalAdaptiveNavigationState.current
    val reducedMotion = JunoLiquidGlass.isReducedMotionEnabled()
    val compactProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (adaptiveNavState?.isCompact == true) 1f else 0f,
        animationSpec = if (reducedMotion) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(
            dampingRatio = 0.80f,
            stiffness = 360f,
        ),
        label = "miniPlayerAdaptiveCompact",
    )
    val currentMiniHeight = lerp(MiniPlayerHeight, 56.dp, compactProgress)
    val currentHorizontalMargin = lerp(18.dp, 18.dp + 54.dp + 10.dp, compactProgress)
    val compactSlideDownDp = FloatingToolbarHeight + FloatingToolbarBottomPadding + MiniPlayerBottomSpacing + MiniPlayerHeight - (FloatingToolbarBottomPadding + 55.dp)
    val currentArtSize = lerp(48.dp, 40.dp, compactProgress)
    val currentRowPadH = lerp(12.dp, 8.dp, compactProgress)
    val currentRowPadV = lerp(8.dp, 6.dp, compactProgress)

    // Outer container is layout-only (no pointerInput/clickable) so former bounds never intercept touches
    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 420.dp)
            .height(MiniPlayerHeight)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = currentHorizontalMargin)
                .then(if (isTabletLandscape) Modifier.width(480.dp).align(Alignment.Center) else Modifier.fillMaxWidth())
                .height(currentMiniHeight)
                .align(Alignment.TopCenter)
                .offset {
                    IntOffset(
                        x = offsetXAnimatable.value.roundToInt(),
                        y = (compactSlideDownDp.toPx() * compactProgress).roundToInt(),
                    )
                }
                .let { baseModifier ->
                    if (swipeThumbnail) {
                        baseModifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragStartTime = System.currentTimeMillis()
                                    totalDragDistance = 0f
                                },
                                onDragCancel = {
                                    coroutineScope.launch {
                                        offsetXAnimatable.animateTo(0f, animationSpec)
                                    }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    val adjustedDragAmount =
                                        if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
                                    val canSkipPrevious = playerConnection.canSkipPrevious.value || playerConnection.player.hasPreviousMediaItem()
                                    val canSkipNext = playerConnection.canSkipNext.value || playerConnection.player.hasNextMediaItem()
                                    val tryingToSwipeRight = adjustedDragAmount > 0
                                    val tryingToSwipeLeft = adjustedDragAmount < 0
                                    val allowLeft = tryingToSwipeLeft && canSkipNext
                                    val allowRight = tryingToSwipeRight && canSkipPrevious

                                    val canReturnToCenter =
                                        (tryingToSwipeRight && !canSkipPrevious && offsetXAnimatable.value < 0) ||
                                                (tryingToSwipeLeft && !canSkipNext && offsetXAnimatable.value > 0)

                                    if (allowLeft || allowRight || canReturnToCenter) {
                                        totalDragDistance += kotlin.math.abs(adjustedDragAmount)
                                        coroutineScope.launch {
                                            offsetXAnimatable.snapTo(offsetXAnimatable.value + adjustedDragAmount)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    val dragDuration = System.currentTimeMillis() - dragStartTime
                                    val velocity = if (dragDuration > 0) totalDragDistance / dragDuration else 0f
                                    val currentOffset = offsetXAnimatable.value
                                    val minDistanceThreshold = 180f // ~60dp minimum threshold to prevent accidental skips
                                    val velocityThreshold = (swipeSensitivity * -8.25f) + 8.5f

                                    val shouldChangeSong = (kotlin.math.abs(currentOffset) > minDistanceThreshold && velocity > velocityThreshold) ||
                                        (kotlin.math.abs(currentOffset) > autoSwipeThreshold)

                                    if (shouldChangeSong) {
                                        if (currentOffset > 0) {
                                            executeMiniPlayerGesture(swipeRightAction)
                                        } else {
                                            executeMiniPlayerGesture(swipeLeftAction)
                                        }
                                    }
                                    coroutineScope.launch {
                                        offsetXAnimatable.animateTo(0f, animationSpec)
                                    }
                                }
                            )
                        }
                    } else baseModifier
                }
                .then(
                    if (useBackdropGlass) {
                        val glassTint = if (isDynamicBackground && gradientColors.isNotEmpty()) {
                            gradientColors.first().copy(alpha = 0.22f)
                        } else {
                            null
                        }
                        Modifier.liquidGlass(
                            shape = miniPillShape,
                            surfaceTint = glassTint,
                            isDark = useDarkTheme || pureBlack,
                            level = GlassLevel.Secondary,
                        )
                    } else {
                        Modifier
                            .shadow(
                                elevation = 14.dp,
                                shape = miniPillShape,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.25f),
                                spotColor = Color.Black.copy(alpha = 0.40f)
                            )
                            .clip(miniPillShape)
                            .background(color = backgroundColor)
                            .border(
                                width = 1.dp,
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(
                                        if (pureBlack) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.55f),
                                        outlineColor.copy(alpha = 0.25f)
                                    )
                                ),
                                shape = miniPillShape
                            )
                    }
                )
                .pointerInput(tapAction, doubleTapAction, longPressAction) {
                    detectTapGestures(
                        onTap = if (tapAction != MiniPlayerGestureAction.DISABLED) {
                            { executeMiniPlayerGesture(tapAction) }
                        } else null,
                        onDoubleTap = if (doubleTapAction != MiniPlayerGestureAction.DISABLED) {
                            { executeMiniPlayerGesture(doubleTapAction) }
                        } else null,
                        onLongPress = if (longPressAction != MiniPlayerGestureAction.DISABLED) {
                            { executeMiniPlayerGesture(longPressAction) }
                        } else null,
                    )
                }
        ) {
            if (!useBackdropGlass) {
                MiniPlayerBackgroundLayer(
                    style = miniPlayerBackground,
                    mediaMetadata = mediaMetadata,
                    gradientColors = gradientColors
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = currentRowPadH, vertical = currentRowPadV),
            ) {
                NewMiniPlayerThumbnail(
                    mediaMetadata = mediaMetadata,
                    outlineColor = outlineColor,
                    onSurfaceColor = onSurfaceColor,
                    artSize = currentArtSize,
                )

                Spacer(modifier = Modifier.width(12.dp))

                NewMiniPlayerSongInfo(
                    mediaMetadata = mediaMetadata,
                    onSurfaceColor = onSurfaceColor,
                    errorColor = errorColor,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))
                
                if (isCasting) {
                    Icon(
                        painter = painterResource(R.drawable.cast_connected),
                        contentDescription = "Casting",
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }

                val isPlaying by playerConnection.isPlaying.collectAsState()
                val castIsPlaying by castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
                val effectiveIsPlaying = if (isCasting) castIsPlaying else isPlaying
                val isMuted by playerConnection.isMuted.collectAsState()

                // Elevated Play/Pause Glass Pill Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (pureBlack) Color.White.copy(alpha = 0.20f)
                            else primaryColor.copy(alpha = 0.90f)
                        )
                        .border(
                            width = 1.dp,
                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                            ),
                            shape = CircleShape
                        )
                        .physicalClickable(
                            hapticType = HapticType.MEDIUM,
                            onClick = {
                                if (isListenTogetherGuest) {
                                    playerConnection.toggleMute()
                                } else if (isCasting) {
                                    if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                                } else if (playbackState == Player.STATE_ENDED) {
                                    playerConnection.player.seekTo(0, 0)
                                    playerConnection.player.playWhenReady = true
                                } else {
                                    playerConnection.togglePlayPause()
                                }
                            }
                        )
                ) {
                    Icon(
                        painter = painterResource(
                            when {
                                isListenTogetherGuest -> if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                                playbackState == Player.STATE_ENDED -> R.drawable.replay
                                effectiveIsPlaying -> R.drawable.pause
                                else -> R.drawable.play
                            }
                        ),
                        contentDescription = if (effectiveIsPlaying) stringResource(R.string.pause) else stringResource(R.string.play),
                        tint = if (pureBlack) Color.White else if (useDynamicSurfaceColors) Color.Black else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                val skipAlpha = (1f - compactProgress * 1.6f).coerceIn(0f, 1f)
                if (skipAlpha > 0.01f) {
                    Spacer(modifier = Modifier.width(lerp(6.dp, 0.dp, compactProgress)))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = lerp(36.dp, 0.dp, compactProgress), height = 36.dp)
                            .graphicsLayer { alpha = skipAlpha }
                            .clip(CircleShape)
                            .physicalClickable(
                                enabled = canSkipNext && !isListenTogetherGuest && compactProgress < 0.5f,
                                hapticType = HapticType.LIGHT,
                                onClick = { playerConnection.player.seekToNext() }
                            )
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_next),
                            contentDescription = stringResource(R.string.skip_next),
                            tint = if (canSkipNext && !isListenTogetherGuest) onSurfaceColor else onSurfaceColor.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Continuous Linear Progress Bar
            val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                targetValue = progressState.progress,
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                    stiffness = androidx.compose.animation.core.Spring.StiffnessLow
                ),
                label = "progress"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                    .background(onSurfaceColor.copy(alpha = 0.08f))
            ) {
                val progressColor = gradientColors.firstOrNull() ?: primaryColor
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress)
                        .background(progressColor)
                )
            }
        }
    }

    if (showAudioDeviceBottomSheet) {
        AudioDeviceBottomSheet(onDismiss = { showAudioDeviceBottomSheet = false })
    }
}


@Composable
private fun NewMiniPlayerThumbnail(
    mediaMetadata: MediaMetadata?,
    outlineColor: Color,
    onSurfaceColor: Color,
    artSize: Dp = 48.dp,
) {
    AnimatedContent(
        targetState = mediaMetadata?.thumbnailUrl,
        transitionSpec = {
            fadeIn(animationSpec = JUNOMotion.NormalFloatSpec) togetherWith fadeOut(animationSpec = JUNOMotion.NormalFloatSpec)
        },
        label = "thumbnail_transition"
    ) { url ->
        Box(
            modifier = Modifier
                .size(artSize)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = 1.dp,
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.35f), outlineColor.copy(alpha = 0.15f))
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            if (!url.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(url)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_nobg),
                    contentDescription = null,
                    tint = onSurfaceColor.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp).align(Alignment.Center)
                )
            }
        }
    }
}


@Composable
private fun NewMiniPlayerSongInfo(
    mediaMetadata: MediaMetadata?,
    onSurfaceColor: Color,
    errorColor: Color,
    modifier: Modifier = Modifier
) {
    val error by LocalPlayerConnection.current?.error?.collectAsState() ?: remember { mutableStateOf(null) }
    val density = LocalDensity.current
    val slideDistancePx = remember(density) { with(density) { 6.dp.roundToPx() } }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedContent(
            targetState = mediaMetadata,
            transitionSpec = {
                (slideInVertically(animationSpec = tween(durationMillis = JUNOMotion.DurationNormal, easing = JUNOMotion.EmphasizedDecelerate)) { slideDistancePx } + fadeIn(animationSpec = tween(durationMillis = JUNOMotion.DurationNormal)))
                    .togetherWith(slideOutVertically(animationSpec = tween(durationMillis = JUNOMotion.DurationNormal, easing = JUNOMotion.EmphasizedAccelerate)) { -slideDistancePx } + fadeOut(animationSpec = tween(durationMillis = JUNOMotion.DurationNormal)))
            },
            label = "song_info_transition"
        ) { metadata ->
            if (metadata != null) {
                Column {
                    Text(
                        text = metadata.title,
                        color = onSurfaceColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (metadata.explicit) {
                            MIcon.Explicit(
                                modifier = Modifier
                                    .size(12.dp)
                                    .padding(end = 2.dp)
                            )
                        }
                        if (metadata.artists.any { it.name.isNotBlank() }) {
                            Text(
                                text = metadata.artists.joinToString { it.name },
                                color = onSurfaceColor.copy(alpha = 0.70f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
            Text(
                text = stringResource(R.string.error_playing),
                color = errorColor,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}





@Composable
private fun LegacyMiniPlayer(
    progressState: ProgressState,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    val pureBlack by rememberPreference(PureBlackMiniPlayerKey, defaultValue = false)
    
    val playbackState by playerConnection.playbackState.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    
    val castHandler = remember(playerConnection) {
        try {
            playerConnection.service.castConnectionHandler
        } catch (e: Exception) {
            null
        }
    }
    val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }

    val swipeSensitivity by rememberPreference(SwipeSensitivityKey, 0.50f)
    val swipeThumbnailPref by rememberPreference(SwipeThumbnailKey, true)
    
    
    val isListenTogetherGuest = false
    val swipeThumbnail = swipeThumbnailPref

    val layoutDirection = LocalLayoutDirection.current
    val coroutineScope = rememberCoroutineScope()
    
    val configuration = LocalConfiguration.current
    val isTabletLandscape = remember(configuration.screenWidthDp, configuration.orientation) {
        configuration.screenWidthDp >= 600 && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    val offsetXAnimatable = remember { Animatable(0f) }
    var dragStartTime by remember { mutableLongStateOf(0L) }
    var totalDragDistance by remember { mutableFloatStateOf(0f) }

    val animationSpec = remember {
        spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    }

    val autoSwipeThreshold = remember(swipeSensitivity) {
        (600 / (1f + kotlin.math.exp(-(-11.44748 * swipeSensitivity + 9.04945)))).roundToInt()
    }
    
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 340.dp)
            .height(MiniPlayerHeight)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(
                if (pureBlack && isSystemInDarkTheme()) Color.Black
                else MaterialTheme.colorScheme.surfaceContainer
            )
            .physicalClickable(
                hapticType = HapticType.LIGHT,
                onClick = onExpand
            )
            .let { baseModifier ->
                if (swipeThumbnail) {
                    baseModifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragStartTime = System.currentTimeMillis()
                                totalDragDistance = 0f
                            },
                            onDragCancel = {
                                coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                val adjustedDragAmount =
                                    if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
                                val canSkipPrevious = playerConnection.player.previousMediaItemIndex != -1
                                val canSkipNext = playerConnection.player.nextMediaItemIndex != -1
                                val tryingToSwipeRight = adjustedDragAmount > 0
                                val tryingToSwipeLeft = adjustedDragAmount < 0
                                val allowLeft = tryingToSwipeLeft && canSkipNext
                                val allowRight = tryingToSwipeRight && canSkipPrevious

                                val canReturnToCenter =
                                    (tryingToSwipeRight && !canSkipPrevious && offsetXAnimatable.value < 0) ||
                                            (tryingToSwipeLeft && !canSkipNext && offsetXAnimatable.value > 0)

                                if (allowLeft || allowRight || canReturnToCenter) {
                                    totalDragDistance += kotlin.math.abs(adjustedDragAmount)
                                    coroutineScope.launch {
                                        offsetXAnimatable.snapTo(offsetXAnimatable.value + adjustedDragAmount)
                                    }
                                }
                            },
                            onDragEnd = {
                                val dragDuration = System.currentTimeMillis() - dragStartTime
                                val velocity = if (dragDuration > 0) totalDragDistance / dragDuration else 0f
                                val currentOffset = offsetXAnimatable.value
                                val minDistanceThreshold = 50f
                                val velocityThreshold = (swipeSensitivity * -8.25f) + 8.5f

                                val shouldChangeSong = (kotlin.math.abs(currentOffset) > minDistanceThreshold && velocity > velocityThreshold) ||
                                    (kotlin.math.abs(currentOffset) > autoSwipeThreshold)

                                if (shouldChangeSong) {
                                    if (currentOffset > 0 && canSkipPrevious) {
                                        playerConnection.player.seekToPreviousMediaItem()
                                    } else if (currentOffset <= 0 && canSkipNext) {
                                        playerConnection.player.seekToNext()
                                    }
                                }
                                coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                            }
                        )
                    }
                } else baseModifier
            }
    ) {
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.BottomCenter)
                .drawWithContent {
                    val progress = progressState.progress
                    drawRect(trackColor)
                    drawRect(primaryColor, size = Size(size.width * progress, size.height))
                }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(offsetXAnimatable.value.roundToInt(), 0) }
                .padding(end = 12.dp),
        ) {
            Box(Modifier.weight(1f)) {
                mediaMetadata?.let {
                    LegacyMiniMediaInfo(
                        mediaMetadata = it,
                        pureBlack = pureBlack,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }

            LegacyPlayPauseButton(
                playbackState = playbackState,
                isCasting = isCasting,
                castHandler = castHandler,
                playerConnection = playerConnection
            )

            IconButton(
                    enabled = canSkipNext && !isListenTogetherGuest,
                    onClick = if (isListenTogetherGuest) ({}) else ({
                        hapticManager.performHaptic(HapticType.LIGHT)
                        playerConnection.seekToNext()
                    }),
            ) {
                Icon(painter = painterResource(R.drawable.skip_next), contentDescription = null)
            }
        }

        
        if (offsetXAnimatable.value.absoluteValue > 50f) {
            Box(
                modifier = Modifier
                    .align(if (offsetXAnimatable.value > 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 16.dp)
            ) {
                Icon(
                    painter = painterResource(
                        if (offsetXAnimatable.value > 0) R.drawable.skip_previous else R.drawable.skip_next
                    ),
                    contentDescription = null,
                    tint = primaryColor.copy(
                        alpha = (offsetXAnimatable.value.absoluteValue / autoSwipeThreshold).coerceIn(0f, 1f)
                    ),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun LegacyPlayPauseButton(
    playbackState: Int,
    isCasting: Boolean,
    castHandler: CastConnectionHandler?,
    playerConnection: PlayerConnection,
    tint: Color = androidx.compose.material3.LocalContentColor.current,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier
) {
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val effectiveIsPlaying = if (isCasting) castIsPlaying else isPlaying
    val isListenTogetherGuest = false
    val isMuted by playerConnection.isMuted.collectAsState()
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }

    IconButton(
        onClick = {
            hapticManager.performHaptic(HapticType.LIGHT)
            if (isListenTogetherGuest) {
                playerConnection.toggleMute()
                return@IconButton
            }
            if (isCasting) {
                if (castIsPlaying) castHandler?.pause() else castHandler?.play()
            } else if (playbackState == Player.STATE_ENDED) {
                playerConnection.player.seekTo(0, 0)
                playerConnection.player.playWhenReady = true
            } else {
                playerConnection.togglePlayPause()
            }
        },
        modifier = modifier
    ) {
        Icon(
            painter = painterResource(
                when {
                    isListenTogetherGuest -> if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                    playbackState == Player.STATE_ENDED -> R.drawable.replay
                    effectiveIsPlaying -> R.drawable.pause
                    else -> R.drawable.play
                }
            ),
            contentDescription = null,
            tint = tint,
            modifier = iconModifier
        )
    }
}

@Composable
private fun LegacyMiniMediaInfo(
    mediaMetadata: MediaMetadata,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
) {
    val error by LocalPlayerConnection.current?.error?.collectAsState() ?: remember { mutableStateOf(null) }
    val cropAlbumArt by rememberPreference(CropAlbumArtKey, false)
    
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .padding(vertical = 4.dp, horizontal = 6.dp)
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )

            AsyncImage(
                model = mediaMetadata.thumbnailUrl,
                contentDescription = null,
                contentScale = if (cropAlbumArt) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp)),
            )

            androidx.compose.animation.AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            color = if (pureBlack) Color.Black else Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                        ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.info),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
        ) {
            Text(
                text = mediaMetadata.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(),
            )

            if (mediaMetadata.artists.any { it.name.isNotBlank() }) {
                Text(
                    text = mediaMetadata.artists.joinToString { it.name },
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}






@Composable
private fun FavoriteButton(
    songId: String,
    onSurfaceColor: Color,
    errorColor: Color,
    outlineColor: Color
) {
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val librarySong by database.song(songId).collectAsState(initial = null)
    val isLiked = librarySong?.song?.liked == true
    
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(
                width = 1.dp,
                color = if (isLiked) errorColor.copy(alpha = 0.5f) else outlineColor.copy(alpha = 0.3f),
                shape = CircleShape
            )
            .background(
                color = if (isLiked) errorColor.copy(alpha = 0.1f) else Color.Transparent,
                shape = CircleShape
            )
            .clickable { playerConnection.service.toggleLike() }
    ) {
        Icon(
            painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
            contentDescription = null,
            tint = if (isLiked) errorColor else onSurfaceColor.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}
@Composable
private fun MiniPlayerColorExtractor(
    mediaMetadata: MediaMetadata?,
    miniPlayerBackground: PlayerBackgroundStyle,
    onGradientColorsChange: (List<Color>) -> Unit
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val fallbackColor = MaterialTheme.colorScheme.surfaceContainer.toArgb()
    val activePalette by playerConnection.activePalette.collectAsState()

    LaunchedEffect(activePalette, miniPlayerBackground) {
        val palette = activePalette
        if (palette != null && (miniPlayerBackground == PlayerBackgroundStyle.GRADIENT || miniPlayerBackground == PlayerBackgroundStyle.GLOW_ANIMATED)) {
            val extractedColors = if (miniPlayerBackground == PlayerBackgroundStyle.GLOW_ANIMATED) {
                listOfNotNull(
                    palette.getVibrantColor(fallbackColor).let { Color(it) },
                    palette.getLightVibrantColor(fallbackColor).let { Color(it) },
                    palette.getDarkVibrantColor(fallbackColor).let { Color(it) },
                    palette.getMutedColor(fallbackColor).let { Color(it) },
                    palette.getLightMutedColor(fallbackColor).let { Color(it) },
                    palette.getDarkMutedColor(fallbackColor).let { Color(it) }
                ).distinct()
            } else {
                PlayerColorExtractor.extractGradientColors(
                    palette = palette,
                    fallbackColor = fallbackColor
                )
            }
            onGradientColorsChange(extractedColors)
        } else {
            onGradientColorsChange(emptyList())
        }
    }
}

@Composable
private fun MiniPlayerBackgroundLayer(
    style: PlayerBackgroundStyle,
    mediaMetadata: MediaMetadata?,
    gradientColors: List<Color>
) {
    val context = LocalContext.current
    
    when (style) {
        PlayerBackgroundStyle.BLUR -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(mediaMetadata?.thumbnailUrl)
                        .size(128, 128)
                        .allowHardware(false)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(30.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                )
            }
        }
        PlayerBackgroundStyle.GRADIENT -> {
            if (gradientColors.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(gradientColors))
                        .background(Color.Black.copy(alpha = 0.2f))
                )
            }
        }
        PlayerBackgroundStyle.GLOW_ANIMATED -> {
            if (gradientColors.isNotEmpty()) {
                val infiniteTransition = rememberInfiniteTransition(label = "GlowAnimation")
                val progress = infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(20000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "glowProgress"
                )

                val colors = gradientColors
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val p = progress.value
                            val width = size.width
                            val height = size.height
                            
                            fun rotatedColorAt(index: Int): Color {
                                val size = colors.size
                                val idx = index.toFloat() + p * size
                                val a = kotlin.math.floor(idx).toInt() % size
                                val b = (a + 1) % size
                                val frac = idx - kotlin.math.floor(idx)
                                return lerp(colors[a], colors[b], frac)
                            }

                            fun oscillate(min: Float, max: Float, phase: Float): Float {
                                val v = kotlin.math.sin(2f * kotlin.math.PI.toFloat() * (p + phase))
                                return min + (max - min) * ((v + 1f) * 0.5f)
                            }

                            val c1 = rotatedColorAt(0)
                            val c2 = rotatedColorAt(1)

                            val o1x = oscillate(0.0f, 1.0f, 0.0f)
                            val o1y = oscillate(0.0f, 0.5f, 0.1f)
                            val o2x = oscillate(1.0f, 0.0f, 0.2f)
                            val o2y = oscillate(0.5f, 1.0f, 0.3f)

                            val b1 = Brush.radialGradient(
                                colors = listOf(c1.copy(alpha = 0.8f), Color.Transparent),
                                center = Offset(width * o1x, height * o1y),
                                radius = width * 1.2f
                            )
                            val b2 = Brush.radialGradient(
                                colors = listOf(c2.copy(alpha = 0.7f), Color.Transparent),
                                center = Offset(width * o2x, height * o2y),
                                radius = width * 1.0f
                            )
                            
                            drawRect(Color(0xFF050505))
                            drawRect(b1)
                            drawRect(b2)
                        }
                )
            }
        }
        PlayerBackgroundStyle.LIVE_MESH -> {
            val infiniteTransition = rememberInfiniteTransition(label = "liveMesh")
            val rotation = infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(60000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "rotation"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.5f
                        scaleY = 1.5f
                    }
            ) {
                val matrix = remember { ColorMatrix().apply { setToSaturation(1.6f) } }
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(mediaMetadata?.thumbnailUrl)
                        .size(128, 128)
                        .allowHardware(false)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(matrix),
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(40.dp)
                        .graphicsLayer { rotationZ = rotation.value }
                )
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
            }
        }
        else -> {}
    }
}
