

package bharadwaj.juno.music.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.view.WindowManager
import android.widget.Toast
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.expandVertically
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.produceState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import coil3.size.Size as CoilSize
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import bharadwaj.juno.music.LocalDatabase
import bharadwaj.juno.music.LocalDownloadUtil
import bharadwaj.juno.music.LocalPlayerConnection
import bharadwaj.juno.music.playback.PlayerConnection
import bharadwaj.juno.music.playback.CastConnectionHandler
import bharadwaj.juno.music.db.entities.FormatEntity
import bharadwaj.juno.music.R
import bharadwaj.juno.music.constants.AudioQuality
import bharadwaj.juno.music.constants.AudioQualityKey
import bharadwaj.juno.music.constants.CropAlbumArtKey
import bharadwaj.juno.music.constants.DarkModeKey
import bharadwaj.juno.music.constants.HidePlayerThumbnailKey
import bharadwaj.juno.music.constants.HideStatusBarOnFullscreenKey
import bharadwaj.juno.music.constants.EnableLyricsThumbnailPlayPauseKey
import bharadwaj.juno.music.constants.KeepScreenOn
import bharadwaj.juno.music.constants.PlayerBackgroundStyle
import bharadwaj.juno.music.constants.PlayerBackgroundStyleKey
import bharadwaj.juno.music.constants.PlayerButtonsStyle
import bharadwaj.juno.music.constants.PlayerButtonsStyleKey
import bharadwaj.juno.music.constants.PlayerHorizontalPadding
import bharadwaj.juno.music.constants.QueuePeekHeight
import bharadwaj.juno.music.constants.SliderStyle
import bharadwaj.juno.music.constants.SliderStyleKey
import bharadwaj.juno.music.constants.SquigglySliderKey
import bharadwaj.juno.music.constants.SwipeLyricsKey
import bharadwaj.juno.music.constants.ThumbnailCornerRadius
import bharadwaj.juno.music.db.entities.LyricsEntity
import bharadwaj.juno.music.extensions.SwipeGesture
import bharadwaj.juno.music.extensions.togglePlayPause
import bharadwaj.juno.music.extensions.toggleRepeatMode
import bharadwaj.juno.music.models.MediaMetadata
import bharadwaj.juno.music.playback.ExoDownloadService
import bharadwaj.juno.music.junomusic.getConnectedBluetoothDeviceName
import bharadwaj.juno.music.junomusic.isBuds
import bharadwaj.juno.music.junomusic.isSpeaker
import bharadwaj.juno.music.junomusic.AudioDeviceBottomSheet
import bharadwaj.juno.music.ui.component.BottomSheet
import bharadwaj.juno.music.ui.component.CastButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.TransformOrigin
import bharadwaj.juno.music.ui.component.SleepTimerDropUp
import bharadwaj.juno.music.ui.component.JTEModernSleepTimerDialog
import bharadwaj.juno.music.ui.component.BottomSheetState
import bharadwaj.juno.music.ui.component.LocalBottomSheetPageState
import bharadwaj.juno.music.ui.component.LocalMenuState
import bharadwaj.juno.music.ui.component.Lyrics
import bharadwaj.juno.music.ui.component.PlayerSliderTrack
import bharadwaj.juno.music.ui.component.ResizableIconButton
import bharadwaj.juno.music.ui.component.SquigglySlider
import bharadwaj.juno.music.ui.component.WavySlider
import bharadwaj.juno.music.ui.component.rememberBottomSheetState
import bharadwaj.juno.music.ui.menu.PlayerMenu
import bharadwaj.juno.music.ui.component.VolumeSlider
import bharadwaj.juno.music.ui.screens.settings.DarkMode
import bharadwaj.juno.music.ui.theme.PlayerColorExtractor
import androidx.compose.runtime.CompositionLocalProvider
import bharadwaj.juno.music.ui.theme.GlassLevel
import bharadwaj.juno.music.ui.theme.JunoLiquidGlass.liquidGlass
import bharadwaj.juno.music.ui.theme.LocalAppBackdrop
import bharadwaj.juno.music.ui.theme.PlayerSliderColors
import bharadwaj.juno.music.ui.theme.backdrop.backdrops.layerBackdrop
import bharadwaj.juno.music.ui.theme.backdrop.backdrops.rememberLayerBackdrop
import bharadwaj.juno.music.ui.theme.JUNOMotion
import bharadwaj.juno.music.ui.theme.JUNOSpacing
import bharadwaj.juno.music.ui.utils.ShowMediaInfo
import bharadwaj.juno.music.ui.utils.ShowOffsetDialog
import bharadwaj.juno.music.utils.makeTimeString
import bharadwaj.juno.music.utils.HapticManager
import bharadwaj.juno.music.utils.HapticType
import bharadwaj.juno.music.utils.isLocalMediaId
import bharadwaj.juno.music.utils.rememberEnumPreference
import bharadwaj.juno.music.utils.rememberPreference
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt
import bharadwaj.juno.music.ui.component.Icon as MIcon
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.DefaultLoadControl
import android.view.TextureView
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import bharadwaj.juno.music.applecanvas.AppleMusicCanvasProvider
import bharadwaj.juno.music.canvas.CanvasArtwork
import bharadwaj.juno.music.canvas.MonochromeApiCanvas
import bharadwaj.juno.music.constants.CanvasThumbnailAnimationKey
import bharadwaj.juno.music.extensions.metadata
import bharadwaj.juno.music.ui.player.CanvasArtworkPlaybackCache
import bharadwaj.juno.music.ui.player.normalizeCanvasArtistName
import bharadwaj.juno.music.ui.player.normalizeCanvasSongTitle
import bharadwaj.juno.music.junomusiccanvas.junomusicCanvasProvider
import java.util.Locale

enum class LandscapeTab {
    CONTROLS,
    LYRICS,
    QUEUE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var landscapeRightTab by rememberSaveable { mutableStateOf(LandscapeTab.CONTROLS) }
    val database = LocalDatabase.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    val lastSeekPercent = remember { mutableFloatStateOf(-1f) }
    val seekHasTriggeredStart = remember { mutableStateOf(false) }
    val seekHasTriggeredEnd = remember { mutableStateOf(false) }
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val useNewPlayerDesign = true
    val showCodecOnPlayer by rememberPreference(bharadwaj.juno.music.constants.ShowCodecOnPlayerKey, true)
    val hidePlayerSlider by rememberPreference(bharadwaj.juno.music.constants.HidePlayerSliderKey, false)
    val (hidePlayerThumbnail, onHidePlayerThumbnailChange) = rememberPreference(HidePlayerThumbnailKey, false)
    val cropAlbumArt by rememberPreference(CropAlbumArtKey, false)
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isLocalMedia = mediaMetadata?.id?.isLocalMediaId() == true

    val playerBackgroundPref by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.BLUR
    )
    val playerBackground = if (isLocalMedia) PlayerBackgroundStyle.DEFAULT else playerBackgroundPref
    val playerButtonsStyle by rememberEnumPreference(
        key = PlayerButtonsStyleKey,
        defaultValue = PlayerButtonsStyle.DEFAULT
    )

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val enableCanvas by rememberPreference(CanvasThumbnailAnimationKey, true)

    val isLightPlayerSurface = !useDarkTheme && !isLocalMedia &&
        playerBackground !in listOf(PlayerBackgroundStyle.APPLE_MUSIC, PlayerBackgroundStyle.LIVE_MESH)

    val shouldUseDarkButtonColors = remember(isLightPlayerSurface) {
        !isLightPlayerSurface
    }
    val isPlaying by playerConnection.isPlaying.collectAsState()
    
    var currentAudioFormat by remember { mutableStateOf<androidx.media3.common.Format?>(null) }
    DisposableEffect(playerConnection) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                val audioTrack = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO }
                currentAudioFormat = audioTrack?.getTrackFormat(0)
            }
        }
        playerConnection.player.addListener(listener)
        currentAudioFormat = playerConnection.player.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO }?.getTrackFormat(0)
        onDispose {
            playerConnection.player.removeListener(listener)
        }
    }
    val swipeLyrics by rememberPreference(SwipeLyricsKey, false)
    val enableLyricsThumbnailPlayPause by rememberPreference(EnableLyricsThumbnailPlayPauseKey, false)
    val isKeepScreenOn by rememberPreference(KeepScreenOn, false)
    val keepScreenOn = isPlaying && isKeepScreenOn

    DisposableEffect(playerBackground, state.isExpanded, useDarkTheme, keepScreenOn, mediaMetadata?.id) {
        val window = (context as? android.app.Activity)?.window
        if (window != null && state.isExpanded) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            
            insetsController.isAppearanceLightStatusBars = isLightPlayerSurface

            if (keepScreenOn && state.isExpanded)
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        
        onDispose {
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !useDarkTheme
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
    val onBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val useBlackBackground =
        remember(isSystemInDarkTheme, darkTheme, pureBlack) {
            val useDarkTheme =
                if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
            useDarkTheme && pureBlack
        }

    val playbackState by playerConnection.playbackState.collectAsState()
    val currentFormatEntity by database.format(mediaMetadata?.id).collectAsState(initial = null)
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val automix by playerConnection.service.automixItems.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val isMuted by playerConnection.isMuted.collectAsState()
    val playerVolume by playerConnection.service.playerVolume.collectAsState()

    val (audioQuality) = rememberEnumPreference(
        AudioQualityKey,
        defaultValue = AudioQuality.OPUS
    )
    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.WAVY)
    val squigglySlider by rememberPreference(SquigglySliderKey, defaultValue = true)
    
    
    val isListenTogetherGuest = false
    
    
    val castHandler = remember(playerConnection) {
        try {
            playerConnection.service.castConnectionHandler
        } catch (e: Exception) {
            null
        }
    }
    val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }
    val castPosition by castHandler?.castPosition?.collectAsState() ?: remember { mutableLongStateOf(0L) }
    val castDuration by castHandler?.castDuration?.collectAsState() ?: remember { mutableLongStateOf(0L) }
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val castVolume by castHandler?.castVolume?.collectAsState() ?: remember { mutableFloatStateOf(1f) }
    
    
    val effectiveIsPlaying = if (isCasting) castIsPlaying else isPlaying

    
    
    val positionState = remember { mutableLongStateOf(0L) }
    val durationState = remember { mutableLongStateOf(0L) }
    
    
    var position by positionState
    var duration by durationState
    
    val effectivePosition by remember {
        derivedStateOf {
            if (isCasting) {
                castPosition
            } else {
                position
            }
        }
    }
    
    var sliderPosition by remember {
        mutableStateOf<Long?>(null)
    }
    
    var lastManualSeekTime by remember { mutableLongStateOf(0L) }
    
    var gradientColors by remember {
        mutableStateOf<List<Color>>(emptyList())
    }
    val gradientColorsCache = remember { mutableMapOf<String, List<Color>>() }

    if (!canSkipNext && automix.isNotEmpty()) {
        playerConnection.service.addToQueueAutomix(automix[0], 0)
    }

    val bluetoothDeviceName by produceState<String?>(initialValue = getConnectedBluetoothDeviceName(context)) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                value = getConnectedBluetoothDeviceName(context)
            }
        }

        val callback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            object : android.media.AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out android.media.AudioDeviceInfo>?) {
                    value = getConnectedBluetoothDeviceName(context)
                }
                override fun onAudioDevicesRemoved(removedDevices: Array<out android.media.AudioDeviceInfo>?) {
                    value = getConnectedBluetoothDeviceName(context)
                }
            }
        } else null

        val filter = IntentFilter().apply {
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction("android.bluetooth.adapter.action.STATE_CHANGED")
            addAction("android.bluetooth.device.action.ACL_CONNECTED")
            addAction("android.bluetooth.device.action.ACL_DISCONNECTED")
            addAction("android.media.AUDIO_BECOMING_NOISY")
        }
        
        context.registerReceiver(receiver, filter)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && callback != null) {
            audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        }
        
        awaitDispose {
            context.unregisterReceiver(receiver)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && callback != null) {
                audioManager.unregisterAudioDeviceCallback(callback)
            }
        }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxSystemVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat() }
    val systemVolume by produceState(initialValue = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxSystemVolume) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == "android.media.VOLUME_CHANGED_ACTION") {
                    value = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxSystemVolume
                }
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        context.registerReceiver(receiver, filter)
        awaitDispose {
            context.unregisterReceiver(receiver)
        }
    }

    val defaultGradientColors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
    val fallbackColor = MaterialTheme.colorScheme.surface.toArgb()

    val activePalette by playerConnection.activePalette.collectAsState()

    LaunchedEffect(activePalette, playerBackground) {
        val palette = activePalette
        if (palette != null) {
            val cachedColors = gradientColorsCache[mediaMetadata?.id ?: ""]
            if (cachedColors != null) {
                gradientColors = cachedColors
            } else {
                val extractedColors = if (playerBackground == PlayerBackgroundStyle.GLOW_ANIMATED) {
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
                gradientColorsCache[mediaMetadata?.id ?: ""] = extractedColors
                gradientColors = extractedColors
            }
        } else {
            gradientColors = emptyList()
        }
    }

    val TextBackgroundColor by animateColorAsState(
        targetValue = when {
            isLocalMedia -> Color.White
            playerBackground == PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onBackground
            isLightPlayerSurface -> Color(0xFF16161A)
            else -> Color.White
        },
        label = "TextBackgroundColor"
    )

    val icBackgroundColor by animateColorAsState(
        targetValue = when {
            isLocalMedia -> Color.Black
            playerBackground == PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.surface
            isLightPlayerSurface -> Color.White
            else -> Color.Black
        },
        label = "icBackgroundColor"
    )

    var canvasArtwork by remember(mediaMetadata?.id) { mutableStateOf<CanvasArtwork?>(null) }
    var canvasFetchInFlight by remember(mediaMetadata?.id) { mutableStateOf(false) }

    LaunchedEffect(mediaMetadata?.id, playerBackground) {
        if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC || !enableCanvas) {
            canvasArtwork = null
            return@LaunchedEffect
        }
        val item = mediaMetadata ?: return@LaunchedEffect
        
        
        CanvasArtworkPlaybackCache.get(item.id)?.let { cached ->
            canvasArtwork = cached
            return@LaunchedEffect
        }

        if (canvasFetchInFlight) return@LaunchedEffect
        canvasFetchInFlight = true
        
        withContext(Dispatchers.IO) {
            val storefront = Locale.getDefault().country.lowercase(Locale.ROOT).takeIf { it.length == 2 } ?: "us"
            val requestedTitle = item.title
            val requestedArtist = item.artists.joinToString { it.name }
            val requestedAlbum = item.album?.title ?: ""
            
            val s = normalizeCanvasSongTitle(requestedTitle)
            val a = normalizeCanvasArtistName(requestedArtist)
            
            val fetched = junomusicCanvasProvider.getBySongArtist(s, a)
                ?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
                ?: MonochromeApiCanvas.getBySongArtist(s, a, requestedAlbum)
                ?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
                ?: AppleMusicCanvasProvider.getBySongArtist(s, a, requestedAlbum, storefront)
                ?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }

            val validated = fetched?.let { artwork ->
                val resultArtist = artwork.artist
                val artistMatches = if (resultArtist != null && requestedArtist.isNotBlank()) {
                    resultArtist.contains(requestedArtist, ignoreCase = true) ||
                    requestedArtist.contains(resultArtist, ignoreCase = true)
                } else true
                
                if (artistMatches) artwork else null
            }

            withContext(Dispatchers.Main) {
                canvasArtwork = validated
                if (validated != null) {
                    CanvasArtworkPlaybackCache.put(item.id, validated)
                }
                canvasFetchInFlight = false
            }
        }
    }

    val (textButtonColor, iconButtonColor) = when {
        !isLightPlayerSurface && playerBackground != PlayerBackgroundStyle.DEFAULT -> {
            when (playerButtonsStyle) {
                PlayerButtonsStyle.DEFAULT -> Pair(Color.White, Color.Black)
                PlayerButtonsStyle.PRIMARY -> Pair(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.onPrimary
                )
                PlayerButtonsStyle.TERTIARY -> Pair(
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.onTertiary
                )
            }
        }
        else -> {
            when (playerButtonsStyle) {
                PlayerButtonsStyle.DEFAULT ->
                    if (useDarkTheme) Pair(Color.White, Color.Black)
                    else Pair(Color(0xFF1A1A1E), Color.White)
                PlayerButtonsStyle.PRIMARY -> Pair(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.onPrimary
                )
                PlayerButtonsStyle.TERTIARY -> Pair(
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.onTertiary
                )
            }
        }
    }

    
    val (sideButtonContainerColor, sideButtonContentColor) = when (playerButtonsStyle) {
        PlayerButtonsStyle.DEFAULT -> Pair(
            Color.White.copy(alpha = 0.2f),
            Color.White
        )
        PlayerButtonsStyle.PRIMARY -> Pair(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        PlayerButtonsStyle.TERTIARY -> Pair(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
    }

    val download by LocalDownloadUtil.current.getDownload(mediaMetadata?.id ?: "")
        .collectAsState(initial = null)

    val sleepTimerEnabled =
        remember(
            playerConnection.service.sleepTimer.triggerTime,
            playerConnection.service.sleepTimer.pauseWhenSongEnd
        ) {
            playerConnection.service.sleepTimer.isActive
        }

    var sleepTimerTimeLeft by remember {
        mutableLongStateOf(0L)
    }

    LaunchedEffect(sleepTimerEnabled) {
        if (sleepTimerEnabled) {
            while (isActive) {
                sleepTimerTimeLeft =
                    if (playerConnection.service.sleepTimer.pauseWhenSongEnd) {
                        playerConnection.player.duration - playerConnection.player.currentPosition
                    } else {
                        playerConnection.service.sleepTimer.triggerTime - System.currentTimeMillis()
                    }
                delay(1000L)
            }
        }
    }

    var showSleepTimerDialog by remember {
        mutableStateOf(false)
    }

    var showSleepTimerDropUp by remember {
        mutableStateOf(false)
    }
    BackHandler(enabled = showSleepTimerDropUp) {
        showSleepTimerDropUp = false
    }

    var sleepTimerValue by remember {
        mutableFloatStateOf(30f)
    }
    if (showSleepTimerDialog) {
        JTEModernSleepTimerDialog(
            sleepTimer = playerConnection.service.sleepTimer,
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    var showChoosePlaylistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showInlineLyrics by rememberSaveable {
        mutableStateOf(false)
    }

    var isFullScreen by rememberSaveable {
        mutableStateOf(false)
    }
    BackHandler(enabled = isFullScreen) {
        isFullScreen = false
    }
    LaunchedEffect(showInlineLyrics) {
        if (!showInlineLyrics) {
            isFullScreen = false
        }
    }

    val hideStatusBarOnFullscreen by rememberPreference(HideStatusBarOnFullscreenKey, defaultValue = false)

    DisposableEffect(isFullScreen, hideStatusBarOnFullscreen) {
        val window = (context as? android.app.Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullScreen && hideStatusBarOnFullscreen) {
                insetsController.hide(WindowInsetsCompat.Type.statusBars())
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                insetsController.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        
        onDispose {
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.statusBars())
            }
        }
    }

    
    
    
    LaunchedEffect(isPlaying, isCasting) {
        if (!isCasting && isPlaying) {
            while (isActive) {
                delay(100) 
                if (sliderPosition == null) { 
                    position = playerConnection.player.currentPosition
                    duration = playerConnection.player.duration
                }
            }
        }
    }
    
    
    LaunchedEffect(playbackState, mediaMetadata?.id) {
        if (!isCasting) {
            position = playerConnection.player.currentPosition
            duration = playerConnection.player.duration
        }
    }
    
    
    
    LaunchedEffect(isCasting, castPosition, castDuration) {
        if (isCasting && sliderPosition == null) {
            val timeSinceManualSeek = System.currentTimeMillis() - lastManualSeekTime
            if (timeSinceManualSeek > 1500) {
                
                position = castPosition
                if (castDuration > 0) duration = castDuration
            }
        }
    }

    val queueSheetState = rememberBottomSheetState(
        dismissedBound = 0.dp,
        expandedBound = state.expandedBound,
        collapsedBound = 0.dp,
        initialAnchor = 0
    )

    val bottomSheetBackgroundColor = when {
        isLocalMedia -> Color.Black
        playerBackground in listOf(PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.GLOW_ANIMATED, PlayerBackgroundStyle.APPLE_MUSIC) ->
            MaterialTheme.colorScheme.surfaceContainer
        playerBackground == PlayerBackgroundStyle.LIVE_MESH -> Color.Black
        else ->
            if (useBlackBackground) Color.Black
            else MaterialTheme.colorScheme.surfaceContainer
    }

    val backgroundAlpha = state.progress.coerceIn(0f, 1f)
    val isBatterySaver = bharadwaj.juno.music.ui.theme.rememberBatterySaverState()
    val playerBackdrop = rememberLayerBackdrop()

    val adaptiveNavState = bharadwaj.juno.music.ui.component.LocalAdaptiveNavigationState.current
    val sheetDensity = androidx.compose.ui.platform.LocalDensity.current
    val compactProgress by animateFloatAsState(
        targetValue = if (adaptiveNavState?.isCompact == true) 1f else 0f,
        animationSpec = if (bharadwaj.juno.music.ui.theme.JunoLiquidGlass.isReducedMotionEnabled()) androidx.compose.animation.core.snap()
        else androidx.compose.animation.core.spring(dampingRatio = 0.80f, stiffness = 360f),
        label = "bottomSheetCompactProgress",
    )
    val compactSlideDownDp = bharadwaj.juno.music.constants.FloatingToolbarHeight +
        bharadwaj.juno.music.constants.FloatingToolbarBottomPadding +
        bharadwaj.juno.music.constants.MiniPlayerBottomSpacing +
        bharadwaj.juno.music.constants.MiniPlayerHeight -
        (bharadwaj.juno.music.constants.FloatingToolbarBottomPadding + 55.dp)

    BottomSheet(
        state = state,
        modifier = modifier,
        collapsedVisualOffsetY = { compactSlideDownDp * compactProgress },
        collapsedHitMarginPx = {
            with(sheetDensity) {
                androidx.compose.ui.unit.lerp(18.dp, 18.dp + 54.dp + 10.dp, compactProgress).toPx()
            }
        },
        collapsedHitHeightPx = {
            with(sheetDensity) {
                androidx.compose.ui.unit.lerp(bharadwaj.juno.music.constants.MiniPlayerHeight, 56.dp, compactProgress).toPx()
            }
        },
        background = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bottomSheetBackgroundColor)
                    .layerBackdrop(playerBackdrop)
            ) {
                when (playerBackground) {
                    PlayerBackgroundStyle.BLUR -> {
                        AnimatedContent(
                            targetState = mediaMetadata?.thumbnailUrl,
                            transitionSpec = {
                                fadeIn(animationSpec = JUNOMotion.SlowFloatSpec).togetherWith(fadeOut(animationSpec = JUNOMotion.SlowFloatSpec))
                            },
                            label = "blurBackground"
                        ) { thumbnailUrl ->
                            if (thumbnailUrl != null) {
                                Box(modifier = Modifier.alpha(backgroundAlpha)) {
                                    val request = remember(thumbnailUrl) {
                                        ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .size(20, 20)
                                            .allowHardware(false)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = request,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .blur(if (useDarkTheme) 15.dp else 10.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                if (isLightPlayerSurface) {
                                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
                                                } else {
                                                    Color.Black.copy(alpha = 0.30f)
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                    PlayerBackgroundStyle.GRADIENT -> {
                        AnimatedContent(
                            targetState = gradientColors,
                            transitionSpec = {
                                fadeIn(animationSpec = JUNOMotion.SlowFloatSpec).togetherWith(fadeOut(animationSpec = JUNOMotion.SlowFloatSpec))
                            },
                            label = "gradientBackground"
                        ) { colors ->
                            if (colors.isNotEmpty()) {
                                val gradientColorStops = if (colors.size >= 3) {
                                    arrayOf(
                                        0.0f to colors[0],
                                        0.5f to colors[1],
                                        1.0f to colors[2]
                                    )
                                } else {
                                    arrayOf(
                                        0.0f to colors[0],
                                        0.6f to colors[0].copy(alpha = 0.7f),
                                        1.0f to if (isLightPlayerSurface) MaterialTheme.colorScheme.surface else Color.Black
                                    )
                                }
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .alpha(backgroundAlpha)
                                        .background(Brush.verticalGradient(colorStops = gradientColorStops))
                                        .then(
                                            if (isLightPlayerSurface) {
                                                Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.50f))
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .background(Color.Black.copy(alpha = 0.2f))
                                )
                            }
                        }
                    }
                    PlayerBackgroundStyle.GLOW_ANIMATED -> {
                        AnimatedContent(
                            targetState = gradientColors,
                            transitionSpec = {
                                fadeIn(animationSpec = JUNOMotion.SlowFloatSpec) togetherWith fadeOut(animationSpec = JUNOMotion.SlowFloatSpec)
                            },
                            label = "GlowAnimatedContent"
                        ) { colors ->
                            if (colors.isNotEmpty()) {
                                val infiniteTransition =
                                    rememberInfiniteTransition(label = "GlowAnimation")

                                val progress by if (isBatterySaver) {
                                    remember { mutableStateOf(0f) }
                                } else {
                                    infiniteTransition.animateFloat(
                                        initialValue = 0f,
                                        targetValue = 1f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(20000, easing = LinearEasing),
                                            repeatMode = RepeatMode.Restart
                                        ),
                                        label = "glowProgress"
                                    )
                                }

                                fun rotatedColorAt(index: Int): Color {
                                    val size = colors.size
                                    val idx = index.toFloat() + progress * size
                                    val a = kotlin.math.floor(idx).toInt() % size
                                    val b = (a + 1) % size
                                    val frac = idx - kotlin.math.floor(idx)
                                    return androidx.compose.ui.graphics.lerp(
                                        colors.getOrElse(a) { Color.DarkGray },
                                        colors.getOrElse(b) { Color.DarkGray },
                                        frac
                                    )
                                }

                                fun oscillate(
                                    min: Float,
                                    max: Float,
                                    phase: Float,
                                    speed: Float = 1f
                                ): Float {
                                    val v = kotlin.math.sin(
                                        2f * kotlin.math.PI.toFloat() * (progress * speed + phase)
                                    )
                                    return min + (max - min) * ((v + 1f) * 0.5f)
                                }

                                val color1 = rotatedColorAt(0)
                                val color2 = rotatedColorAt(1)
                                val color3 = rotatedColorAt(2)
                                val color4 = rotatedColorAt(3)
                                val color5 = rotatedColorAt(4)
                                val color6 = rotatedColorAt(5)

                                val o1x = oscillate(0.0f, 1.0f, 0.00f, 1.0f)
                                val o1y = oscillate(0.0f, 0.5f, 0.07f, 1.0f)
                                val r1 = oscillate(0.8f, 1.6f, 0.12f, 1.0f)

                                val o2x = oscillate(1.0f, 0.0f, 0.2f, 1.0f)
                                val o2y = oscillate(0.5f, 1.0f, 0.25f, 1.0f)
                                val r2 = oscillate(0.7f, 1.5f, 0.18f, 1.0f)

                                val o3x = oscillate(0.2f, 0.8f, 0.33f, 1.0f)
                                val o3y = oscillate(0.8f, 0.2f, 0.36f, 1.0f)
                                val r3 = oscillate(0.6f, 1.4f, 0.29f, 1.0f)

                                val o4x = oscillate(0.3f, 0.7f, 0.44f, 1.0f)
                                val o4y = oscillate(0.2f, 0.8f, 0.41f, 1.0f)
                                val r4 = oscillate(0.9f, 1.7f, 0.47f, 1.0f)

                                val o5x = oscillate(0.4f, 0.6f, 0.55f, 1.0f)
                                val o5y = oscillate(0.0f, 1.0f, 0.51f, 1.0f)
                                val r5 = oscillate(0.7f, 1.5f, 0.58f, 1.0f)

                                val o6x = oscillate(0.0f, 1.0f, 0.66f, 1.0f)
                                val o6y = oscillate(0.5f, 0.7f, 0.62f, 1.0f)
                                val r6 = oscillate(0.8f, 1.8f, 0.69f, 1.0f)

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(backgroundAlpha)
                                        .drawWithCache {
                                            val width = size.width
                                            val height = size.height
                                            val baseColor = Color(0xFF050505)

                                            val brush1 = Brush.radialGradient(
                                                colors = listOf(
                                                    color1.copy(alpha = 0.85f),
                                                    color1.copy(alpha = 0.5f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o1x, height * o1y),
                                                radius = width * r1
                                            )
                                            val brush2 = Brush.radialGradient(
                                                colors = listOf(
                                                    color2.copy(alpha = 0.8f),
                                                    color2.copy(alpha = 0.45f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o2x, height * o2y),
                                                radius = width * r2
                                            )
                                            val brush3 = Brush.radialGradient(
                                                colors = listOf(
                                                    color3.copy(alpha = 0.75f),
                                                    color3.copy(alpha = 0.4f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o3x, height * o3y),
                                                radius = width * r3
                                            )
                                            val brush4 = Brush.radialGradient(
                                                colors = listOf(
                                                    color4.copy(alpha = 0.7f),
                                                    color4.copy(alpha = 0.35f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o4x, height * o4y),
                                                radius = width * r4
                                            )
                                            val brush5 = Brush.radialGradient(
                                                colors = listOf(
                                                    color5.copy(alpha = 0.65f),
                                                    color5.copy(alpha = 0.3f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o5x, height * o5y),
                                                radius = width * r5
                                            )
                                            val brush6 = Brush.radialGradient(
                                                colors = listOf(
                                                    color6.copy(alpha = 0.6f),
                                                    color6.copy(alpha = 0.25f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o6x, height * o6y),
                                                radius = width * r6
                                            )

                                            onDrawBehind {
                                                drawRect(color = baseColor)
                                                drawRect(brush = brush1)
                                                drawRect(brush = brush2)
                                                drawRect(brush = brush3)
                                                drawRect(brush = brush4)
                                                drawRect(brush = brush5)
                                                drawRect(brush = brush6)
                                            }
                                        }
                                )
                            }
                        }
                    }
                    PlayerBackgroundStyle.APPLE_MUSIC -> {
                        AnimatedContent(
                            targetState = mediaMetadata?.thumbnailUrl,
                            transitionSpec = {
                                fadeIn(animationSpec = JUNOMotion.SlowFloatSpec).togetherWith(fadeOut(animationSpec = JUNOMotion.SlowFloatSpec))
                            },
                            label = "appleMusicBackground"
                        ) { thumbnailUrl ->
                            if (thumbnailUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(backgroundAlpha)
                                ) {
                                    
                                    val blurRequest = remember(thumbnailUrl) {
                                        ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .size(20, 20)
                                            .allowHardware(false)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = blurRequest,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .blur(15.dp)
                                    )

                                    
                                    
                                    val clearArtworkAlpha by animateFloatAsState(
                                        targetValue = if (showInlineLyrics) 0f else 1f,
                                         animationSpec = tween(durationMillis = JUNOMotion.DurationSlow, easing = JUNOMotion.EmphasizedDecelerate),
                                        label = "clearArtworkAlpha"
                                    )
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(0.65f) 
                                            .alpha(clearArtworkAlpha)
                                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                            .drawWithContent {
                                                drawContent()
                                                
                                                drawRect(
                                                    brush = Brush.verticalGradient(
                                                        colorStops = arrayOf(
                                                            0.00f to Color.Black,
                                                            0.75f to Color.Black,
                                                            0.92f to Color.Black.copy(alpha = 0.4f),
                                                            1.00f to Color.Transparent,
                                                        )
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(thumbnailUrl)
                                                .size(CoilSize.ORIGINAL)
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )

                                         if (enableCanvas && canvasArtwork != null && backgroundAlpha > 0.01f && !isBatterySaver) {
                                             BackgroundVideoView(
                                                 videoUrl = canvasArtwork?.animated ?: canvasArtwork?.videoUrl ?: "",
                                                 isPlaying = isPlaying,
                                                 modifier = Modifier.fillMaxSize()
                                             )
                                         }
                                    }
                                    
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Black.copy(alpha = 0.05f),
                                                        Color.Black.copy(alpha = 0.4f)
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }
                    PlayerBackgroundStyle.LIVE_MESH -> {
                        val infiniteTransition = rememberInfiniteTransition(label = "liveMeshRotation")
                        
                        val anchorRotation by if (isBatterySaver) {
                            remember { mutableStateOf(0f) }
                        } else {
                            infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = -360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(80000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "anchorRotation"
                            )
                        }
                        
                        val fastRotation by if (isBatterySaver) {
                            remember { mutableStateOf(0f) }
                        } else {
                            infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(40000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "fastRotation"
                            )
                        }
                        
                        val slowRotation by if (isBatterySaver) {
                            remember { mutableStateOf(0f) }
                        } else {
                            infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(60000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "slowRotation"
                            )
                        }

                        AnimatedContent(
                            targetState = mediaMetadata?.thumbnailUrl,
                            transitionSpec = {
                                fadeIn(animationSpec = JUNOMotion.SlowFloatSpec).togetherWith(fadeOut(animationSpec = JUNOMotion.SlowFloatSpec))
                            },
                            label = "liveMeshBackground"
                        ) { thumbnailUrl ->
                            if (thumbnailUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(backgroundAlpha)
                                        .blur(if (isBatterySaver) 10.dp else 12.dp)
                                        .graphicsLayer {
                                            scaleX = 1.7f
                                            scaleY = 1.7f
                                        }
                                ) {
                                    val matrix = remember { 
                                        val m = ColorMatrix()
                                        m.setToSaturation(1.8f) 
                                        m
                                    }
                                    val colorFilter = ColorFilter.colorMatrix(matrix)

                                    val rotationRequest = remember(thumbnailUrl) {
                                        ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .size(20, 20)
                                            .allowHardware(false)
                                            .build()
                                    }

                                    if (isBatterySaver) {
                                        AsyncImage(
                                            model = rotationRequest,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = colorFilter,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        AsyncImage(
                                            model = rotationRequest,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = colorFilter,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { rotationZ = anchorRotation }
                                        )

                                        AsyncImage(
                                            model = rotationRequest,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = colorFilter,
                                            alignment = Alignment.TopStart,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { 
                                                    rotationZ = fastRotation
                                                    alpha = 0.6f
                                                }
                                        )

                                        AsyncImage(
                                            model = rotationRequest,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = colorFilter,
                                            alignment = Alignment.BottomEnd,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { 
                                                    rotationZ = slowRotation
                                                    alpha = 0.5f
                                                }
                                        )
                                    }
                                    
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.2f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.25f)
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }
                    PlayerBackgroundStyle.DEFAULT, PlayerBackgroundStyle.GLASS -> {
                        
                    }
                }
            }
        },
        onDismiss = {
            playerConnection.service.clearAutomix()
            playerConnection.player.stop()
            playerConnection.player.clearMediaItems()
        },
        collapsedContent = {
            MiniPlayer(
                positionState = positionState,
                durationState = durationState,
                onExpand = { state.expandSoft() }
            )
        },
    ) {
        val controlsContent: @Composable ColumnScope.(MediaMetadata) -> Unit = { mediaMetadata ->
            val playPauseRoundness by animateDpAsState(
                targetValue = if (isPlaying) 24.dp else 36.dp,
                animationSpec = JUNOMotion.CrispSpringDp,
                label = "playPauseRoundness",
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PlayerHorizontalPadding),
            ) {
                AnimatedContent(
                    targetState = showInlineLyrics,
                    label = "ThumbnailAnimation"
                ) { showLyrics ->
                    if (showLyrics) {
                        Row {
                            if (hidePlayerThumbnail) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_launcher_nobg),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(32.dp),
                                        tint = textButtonColor.copy(alpha = 0.7f)
                                    )
                                }
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius))
                                        .clickable(enabled = isFullScreen && enableLyricsThumbnailPlayPause) {
                                            playerConnection.togglePlayPause()
                                        }
                                ) {
                                    AsyncImage(
                                        model = mediaMetadata.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = if (cropAlbumArt) ContentScale.Crop else ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    if (isFullScreen && enableLyricsThumbnailPlayPause) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = if (isPlaying) 0f else 0.4f))
                                        )

                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = !isPlaying,
                                            enter = fadeIn(),
                                            exit = fadeOut()
                                        ) {
                                            Icon(
                                                painter = painterResource(
                                                    if (playbackState == Player.STATE_ENDED) R.drawable.replay
                                                    else R.drawable.play
                                                ),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(JUNOSpacing.sm))
                        }
                    } else {
                        Spacer(modifier = Modifier.width(0.dp))
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .SwipeGesture(
                            enabled = isFullScreen && swipeLyrics,
                            onSwipeRight = { playerConnection.seekToPrevious() },
                            onSwipeLeft = { playerConnection.seekToNext() }
                        )
                ) {
                    AnimatedContent(
                        targetState = mediaMetadata.title,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "",
                    ) { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = TextBackgroundColor,
                            modifier =
                            Modifier
                                .basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp)
                                .combinedClickable(
                                    enabled = true,
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = {
                                        if (mediaMetadata.album != null) {
                                            navController.navigate("album/${mediaMetadata.album.id}")
                                            state.collapseSoft()
                                        }
                                    },
                                    onLongClick = {
                                        val clip = ClipData.newPlainText(context.getString(R.string.copied_title), title)
                                        clipboardManager.setPrimaryClip(clip)
                                        Toast
                                            .makeText(context, context.getString(R.string.copied_title), Toast.LENGTH_SHORT)
                                            .show()
                                    }
                                )
                            ,
                        )
                    }

                    Spacer(Modifier.height(JUNOSpacing.xxs))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (mediaMetadata.explicit) MIcon.Explicit()

                        if (mediaMetadata.artists.any { it.name.isNotBlank() }) {
                            val annotatedString = buildAnnotatedString {
                                mediaMetadata.artists.forEachIndexed { index, artist ->
                                    val tag = "artist_${artist.id.orEmpty()}"
                                    pushStringAnnotation(tag = tag, annotation = artist.id.orEmpty())
                                    withStyle(SpanStyle(color = TextBackgroundColor, fontSize = 16.sp)) {
                                        append(artist.name)
                                    }
                                    pop()
                                    if (index != mediaMetadata.artists.lastIndex) append(", ")
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp)
                                    .padding(end = 12.dp)
                            ) {
                                var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
                                var clickOffset by remember { mutableStateOf<Offset?>(null) }
                                Text(
                                    text = annotatedString,
                                    style = MaterialTheme.typography.titleMedium.copy(color = TextBackgroundColor),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { layoutResult = it },
                                    modifier = Modifier
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val tapPosition = event.changes.firstOrNull()?.position
                                                    if (tapPosition != null) {
                                                        clickOffset = tapPosition
                                                    }
                                                }
                                            }
                                        }
                                        .combinedClickable(
                                            enabled = true,
                                            indication = null,
                                            interactionSource = remember { MutableInteractionSource() },
                                            onClick = {
                                                val tapPosition = clickOffset
                                                val layout = layoutResult
                                                if (tapPosition != null && layout != null) {
                                                    val offset = layout.getOffsetForPosition(tapPosition)
                                                    annotatedString
                                                        .getStringAnnotations(offset, offset)
                                                        .firstOrNull()
                                                        ?.let { ann ->
                                                            val artistId = ann.item
                                                            if (artistId.isNotBlank()) {
                                                                navController.navigate("artist/$artistId")
                                                                state.collapseSoft()
                                                            }
                                                        }
                                                }
                                            },
                                            onLongClick = {
                                                val clip =
                                                    ClipData.newPlainText(
                                                        context.getString(R.string.copied_artist),
                                                        annotatedString
                                                    )
                                                clipboardManager.setPrimaryClip(clip)
                                                Toast
                                                    .makeText(
                                                        context,
                                                        context.getString(R.string.copied_artist),
                                                        Toast.LENGTH_SHORT
                                                    )
                                                    .show()
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(JUNOSpacing.sm))

                // ── JTE Liquid Glass Action Squircles: Download & Favorite (Reference Image 2) ──
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isDownloaded = download?.state == Download.STATE_COMPLETED
                    val isDownloading = download?.state == Download.STATE_DOWNLOADING || download?.state == Download.STATE_QUEUED

                    // 1. Download Action Squircle
                    val dlInteraction = remember { MutableInteractionSource() }
                    val isDlPressed by dlInteraction.collectIsPressedAsState()
                    val dlScale by animateFloatAsState(
                        targetValue = if (isDlPressed) 0.90f else 1.0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "dlScale"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = dlScale
                                scaleY = dlScale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .liquidGlass(
                                shape = RoundedCornerShape(16.dp),
                                level = GlassLevel.Subtle,
                                isDark = !isLightPlayerSurface,
                                pressProgress = if (isDlPressed) 1f else 0f,
                            )
                            .clickable(
                                interactionSource = dlInteraction,
                                indication = null,
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    if (isDownloaded) {
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            mediaMetadata.id,
                                            false
                                        )
                                    } else {
                                        database.transaction {
                                            insert(mediaMetadata)
                                        }
                                        val downloadRequest =
                                            DownloadRequest.Builder(mediaMetadata.id, mediaMetadata.id.toUri())
                                                .setCustomCacheKey(mediaMetadata.id)
                                                .setData(mediaMetadata.title.toByteArray())
                                                .build()
                                        DownloadService.sendAddDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            downloadRequest,
                                            false
                                        )
                                    }
                                }
                            )
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = TextBackgroundColor,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                painter = painterResource(
                                    if (isDownloaded) R.drawable.offline else R.drawable.download
                                ),
                                contentDescription = "Download",
                                tint = TextBackgroundColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // 2. Favorite / Like Action Squircle
                    val isLiked = currentSong?.song?.liked == true
                    val favInteraction = remember { MutableInteractionSource() }
                    val isFavPressed by favInteraction.collectIsPressedAsState()
                    val favScale by animateFloatAsState(
                        targetValue = if (isFavPressed) 0.90f else 1.0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "favScale"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = favScale
                                scaleY = favScale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .liquidGlass(
                                shape = RoundedCornerShape(16.dp),
                                level = GlassLevel.Subtle,
                                surfaceTint = if (isLiked) Color(0xFFFF4081).copy(alpha = 0.22f) else null,
                                isDark = !isLightPlayerSurface,
                                pressProgress = if (isFavPressed) 1f else 0f,
                            )
                            .clickable(
                                interactionSource = favInteraction,
                                indication = null,
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    playerConnection.toggleLike()
                                }
                            )
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isLiked) R.drawable.favorite else R.drawable.favorite_border
                            ),
                            contentDescription = "Like",
                            tint = if (isLiked) Color(0xFFFF4081) else TextBackgroundColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // 3. More / Overflow Action Squircle
                    val moreInteraction = remember { MutableInteractionSource() }
                    val isMorePressed by moreInteraction.collectIsPressedAsState()
                    val moreScale by animateFloatAsState(
                        targetValue = if (isMorePressed) 0.90f else 1.0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "moreScale"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = moreScale
                                scaleY = moreScale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .liquidGlass(
                                shape = RoundedCornerShape(16.dp),
                                level = GlassLevel.Subtle,
                                isDark = !isLightPlayerSurface,
                                pressProgress = if (isMorePressed) 1f else 0f,
                            )
                            .clickable(
                                interactionSource = moreInteraction,
                                indication = null,
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    menuState.show {
                                        PlayerMenu(
                                            mediaMetadata = mediaMetadata,
                                            navController = navController,
                                            playerBottomSheetState = state,
                                            artworkColors = gradientColors,
                                            onShowDetailsDialog = {
                                                mediaMetadata.id.let {
                                                    bottomSheetPageState.show {
                                                        ShowMediaInfo(it)
                                                    }
                                                }
                                            },
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                }
                            )
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = stringResource(R.string.more_options),
                            tint = TextBackgroundColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(JUNOSpacing.md))

            PlaybackProgressBlock(
                effectivePositionProvider = { effectivePosition },
                duration = duration,
                sliderStyle = sliderStyle,
                squigglySlider = squigglySlider,
                effectiveIsPlaying = effectiveIsPlaying,
                isListenTogetherGuest = isListenTogetherGuest,
                textButtonColor = textButtonColor,
                playerBackground = playerBackground,
                useDarkTheme = useDarkTheme,
                useNewPlayerDesign = useNewPlayerDesign,
                hapticManager = hapticManager,
                playerConnection = playerConnection,
                isCasting = isCasting,
                castHandler = castHandler,
                TextBackgroundColor = TextBackgroundColor,
                sleepTimerEnabled = sleepTimerEnabled,
                sleepTimerTimeLeft = sleepTimerTimeLeft,
                showCodecOnPlayer = showCodecOnPlayer,
                currentAudioFormat = currentAudioFormat,
                currentFormatEntity = currentFormatEntity,
                onSleepTimerClick = { showSleepTimerDropUp = true },
                onSeekFinished = {
                    if (isCasting) {
                        lastManualSeekTime = System.currentTimeMillis()
                    }
                    position = it
                }
            )

            Spacer(Modifier.height(if (useNewPlayerDesign) JUNOSpacing.lg else JUNOSpacing.sm))

            AnimatedVisibility(
                visible = !isFullScreen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Column {
                    if (useNewPlayerDesign) {
                        // ── Primary Playback Controls: Exactly Three (Bouncy Rubber & Jelly Physics) ──
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .then(if (isLandscape) Modifier.width(340.dp) else Modifier.fillMaxWidth())
                                .padding(horizontal = if (isLandscape) 0.dp else PlayerHorizontalPadding)
                        ) {
                            // ── 1. Previous Button (Circular Glass Disc + Rubber Squash/Rebound) ──
                            val prevInteraction = remember { MutableInteractionSource() }
                            val isPrevPressed by prevInteraction.collectIsPressedAsState()
                            LaunchedEffect(isPrevPressed) {
                                if (isPrevPressed) {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                }
                            }
                            val prevScale by animateFloatAsState(
                                targetValue = if (isPrevPressed) 0.82f else 1.0f,
                                animationSpec = if (isPrevPressed) {
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
                                } else {
                                    spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMediumLow)
                                },
                                label = "prevScale"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .graphicsLayer {
                                        scaleX = prevScale
                                        scaleY = prevScale
                                    }
                                    .liquidGlass(
                                        shape = CircleShape,
                                        level = GlassLevel.Secondary,
                                        isDark = !isLightPlayerSurface,
                                        pressProgress = if (isPrevPressed) 1f else 0f,
                                    )
                                    .clickable(
                                        interactionSource = prevInteraction,
                                        indication = null,
                                        enabled = canSkipPrevious && !isListenTogetherGuest,
                                        onClick = {
                                            hapticManager.performHaptic(HapticType.MEDIUM)
                                            playerConnection.seekToPrevious()
                                        }
                                    )
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.skip_previous),
                                    contentDescription = stringResource(R.string.skip_previous),
                                    tint = if (canSkipPrevious && !isListenTogetherGuest) textButtonColor else textButtonColor.copy(alpha = 0.35f),
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            // ── 2. Center Play / Pause Wide Capsule Pill (Jelly Squash & Stretch Physics) ──
                            val playPauseInteraction = remember { MutableInteractionSource() }
                            val isPlayPressed by playPauseInteraction.collectIsPressedAsState()
                            LaunchedEffect(isPlayPressed) {
                                if (isPlayPressed) {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                }
                            }
                            val playScaleX by animateFloatAsState(
                                targetValue = if (isPlayPressed) 0.90f else 1.0f,
                                animationSpec = if (isPlayPressed) {
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
                                } else {
                                    spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMediumLow)
                                },
                                label = "playScaleX"
                            )
                            val playScaleY by animateFloatAsState(
                                targetValue = if (isPlayPressed) 0.82f else 1.0f,
                                animationSpec = if (isPlayPressed) {
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
                                } else {
                                    spring(dampingRatio = 0.32f, stiffness = Spring.StiffnessMediumLow)
                                },
                                label = "playScaleY"
                            )
                            val playPauseCapsuleShape = RoundedCornerShape(percent = 50)

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(156.dp)
                                    .height(66.dp)
                                    .graphicsLayer {
                                        scaleX = playScaleX
                                        scaleY = playScaleY
                                    }
                                    .liquidGlass(
                                        shape = playPauseCapsuleShape,
                                        level = GlassLevel.Primary,
                                        surfaceTint = if (isLightPlayerSurface) {
                                            Color.White.copy(alpha = 0.56f)
                                        } else {
                                            Color.White.copy(alpha = 0.24f)
                                        },
                                        isDark = !isLightPlayerSurface,
                                        pressProgress = if (isPlayPressed) 1f else 0f,
                                        enableMagnify = true,
                                    )
                                    .clickable(
                                        interactionSource = playPauseInteraction,
                                        indication = null,
                                        onClick = {
                                            hapticManager.performHaptic(HapticType.MEDIUM)
                                            if (isListenTogetherGuest) {
                                                playerConnection.toggleMute()
                                            } else if (isCasting) {
                                                if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                                            } else if (playbackState == STATE_ENDED) {
                                                playerConnection.player.seekTo(0, 0)
                                                playerConnection.player.playWhenReady = true
                                            } else {
                                                playerConnection.togglePlayPause()
                                            }
                                        }
                                    )
                            ) {
                                val iconRes = if (isListenTogetherGuest) {
                                    if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                                } else {
                                    if (effectiveIsPlaying) R.drawable.pause else R.drawable.play
                                }
                                AnimatedContent(
                                    targetState = iconRes,
                                    transitionSpec = {
                                        fadeIn(animationSpec = JUNOMotion.FastFloatSpec) togetherWith fadeOut(animationSpec = JUNOMotion.FastFloatSpec)
                                    },
                                    label = "PlayPauseIconTransition"
                                ) { targetIcon ->
                                    Icon(
                                        painter = painterResource(targetIcon),
                                        contentDescription = null,
                                        tint = if (isLightPlayerSurface) Color(0xFF16161A) else Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            // ── 3. Next Button (Circular Glass Disc + Rubber Squash/Rebound) ──
                            val nextInteraction = remember { MutableInteractionSource() }
                            val isNextPressed by nextInteraction.collectIsPressedAsState()
                            LaunchedEffect(isNextPressed) {
                                if (isNextPressed) {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                }
                            }
                            val nextScale by animateFloatAsState(
                                targetValue = if (isNextPressed) 0.82f else 1.0f,
                                animationSpec = if (isNextPressed) {
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
                                } else {
                                    spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMediumLow)
                                },
                                label = "nextScale"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .graphicsLayer {
                                        scaleX = nextScale
                                        scaleY = nextScale
                                    }
                                    .liquidGlass(
                                        shape = CircleShape,
                                        level = GlassLevel.Secondary,
                                        isDark = !isLightPlayerSurface,
                                        pressProgress = if (isNextPressed) 1f else 0f,
                                    )
                                    .clickable(
                                        interactionSource = nextInteraction,
                                        indication = null,
                                        enabled = canSkipNext && !isListenTogetherGuest,
                                        onClick = {
                                            hapticManager.performHaptic(HapticType.MEDIUM)
                                            playerConnection.seekToNext()
                                        }
                                    )
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.skip_next),
                                    contentDescription = stringResource(R.string.skip_next),
                                    tint = if (canSkipNext && !isListenTogetherGuest) textButtonColor else textButtonColor.copy(alpha = 0.35f),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        // ── Bottom Controls: 6 Individual Buttons + 3-Dots Circle ──
                        Spacer(modifier = Modifier.height(18.dp))
                        val artworkAccent = remember(gradientColors) { gradientColors.firstOrNull() ?: textButtonColor }

                        @Composable
                        fun SecondaryIconButton(
                            icon: Int,
                            contentDesc: String,
                            isActive: Boolean = false,
                            activeColor: Color = artworkAccent,
                            onClick: () -> Unit
                        ) {
                            val interaction = remember { MutableInteractionSource() }
                            val isPressed by interaction.collectIsPressedAsState()
                            val scale by animateFloatAsState(
                                targetValue = if (isPressed) 0.82f else 1.0f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                                label = "btnScale_$contentDesc"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .graphicsLayer { scaleX = scale; scaleY = scale }
                                    .liquidGlass(
                                        shape = CircleShape,
                                        level = GlassLevel.Subtle,
                                        surfaceTint = if (isActive) activeColor.copy(alpha = 0.24f) else null,
                                        isDark = !isLightPlayerSurface,
                                        pressProgress = if (isPressed) 1f else 0f,
                                    )
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = onClick
                                    )
                            ) {
                                Icon(
                                    painter = painterResource(icon),
                                    contentDescription = contentDesc,
                                    tint = if (isActive) activeColor else textButtonColor.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // ── Exactly 6 Individual Secondary Buttons in a SINGLE Row ──
                        Row(
                            modifier = Modifier
                                .then(if (isLandscape) Modifier.width(440.dp) else Modifier.fillMaxWidth())
                                .padding(horizontal = if (isLandscape) 0.dp else 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Queue
                            SecondaryIconButton(
                                icon = R.drawable.queue_music,
                                contentDesc = "Queue",
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    coroutineScope.launch { queueSheetState.expandSoft() }
                                }
                            )

                            // 2. Sleep Timer
                            SecondaryIconButton(
                                icon = R.drawable.sleep_timer,
                                contentDesc = "Sleep Timer",
                                isActive = sleepTimerEnabled,
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    showSleepTimerDropUp = !showSleepTimerDropUp
                                }
                            )

                            // 3. Equalizer
                            SecondaryIconButton(
                                icon = R.drawable.equalizer,
                                contentDesc = "Equalizer",
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    navController.navigate("settings/equalizer")
                                }
                            )

                            // 4. Shuffle
                            val isShuffleActive = shuffleModeEnabled
                            SecondaryIconButton(
                                icon = if (isShuffleActive) R.drawable.shuffle_on else R.drawable.shuffle,
                                contentDesc = "Shuffle",
                                isActive = isShuffleActive,
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled
                                }
                            )

                            // 5. Repeat
                            val isRepeatActive = repeatMode != Player.REPEAT_MODE_OFF
                            SecondaryIconButton(
                                icon = when (repeatMode) {
                                    Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                    else -> R.drawable.repeat
                                },
                                contentDesc = "Repeat",
                                isActive = isRepeatActive,
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    playerConnection.player.toggleRepeatMode()
                                }
                            )

                            // 6. Lyrics
                            SecondaryIconButton(
                                icon = R.drawable.lyrics,
                                contentDesc = "Lyrics",
                                isActive = showInlineLyrics,
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    showInlineLyrics = !showInlineLyrics
                                }
                            )
                        }


                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .then(if (isLandscape) Modifier.width(320.dp) else Modifier.fillMaxWidth())
                                .padding(horizontal = if (isLandscape) 0.dp else PlayerHorizontalPadding),
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ResizableIconButton(
                                    icon = R.drawable.apple_skip_previous,
                                    enabled = canSkipPrevious && !isListenTogetherGuest,
                                    color = TextBackgroundColor,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .align(Alignment.Center)
                                        .alpha(if (isListenTogetherGuest) 0.5f else 1f),
                                    onClick = {
                                        hapticManager.performHaptic(HapticType.LIGHT)
                                        playerConnection.seekToPrevious()
                                    },
                                )
                            }

                            Spacer(Modifier.width(JUNOSpacing.xs))

                            Box(
                                modifier =
                                Modifier
                                    .size(100.dp) 
                                    .clip(RoundedCornerShape(playPauseRoundness))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        hapticManager.performHaptic(HapticType.LIGHT)
                                        if (isListenTogetherGuest) {
                                            playerConnection.toggleMute()
                                            return@clickable
                                        }
                                        if (isCasting) {
                                            if (castIsPlaying) {
                                                castHandler?.pause()
                                            } else {
                                                castHandler?.play()
                                            }
                                        } else if (playbackState == STATE_ENDED) {
                                            playerConnection.player.seekTo(0, 0)
                                            playerConnection.player.playWhenReady = true
                                        } else {
                                            playerConnection.player.togglePlayPause()
                                        }
                                    },
                            ) {
                                Image(
                                    painter =
                                    painterResource(
                                        if (isListenTogetherGuest) {
                                            if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                                        } else if (playbackState ==
                                            STATE_ENDED
                                        ) {
                                            R.drawable.replay
                                        } else if (effectiveIsPlaying) {
                                            R.drawable.pause_applemusic
                                        } else {
                                            R.drawable.play_applemusic
                                        },
                                    ),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(TextBackgroundColor),
                                    modifier =
                                    Modifier
                                        .align(Alignment.Center)
                                        .size(72.dp),
                                )
                            }

                            Spacer(Modifier.width(JUNOSpacing.xs))

                            Box(modifier = Modifier.weight(1f)) {
                                ResizableIconButton(
                                    icon = R.drawable.apple_skip_next,
                                    enabled = canSkipNext && !isListenTogetherGuest,
                                    color = TextBackgroundColor,
                                    modifier =
                                Modifier
                                    .size(48.dp)
                                    .align(Alignment.Center)
                                    .alpha(if (isListenTogetherGuest) 0.5f else 1f),
                                    onClick = {
                                        hapticManager.performHaptic(HapticType.LIGHT)
                                        playerConnection.seekToNext()
                                    },
                                )
                            }

                        }

                        if (!hidePlayerSlider) {
                            Spacer(modifier = Modifier.height(JUNOSpacing.xs)) 

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayerHorizontalPadding)
                            ) {
                                val volumeInteractionSource = remember { MutableInteractionSource() }
                                val lastVolumePercent = remember { mutableFloatStateOf(-1f) }
                                val volumeHasTriggeredStart = remember { mutableStateOf(false) }
                                val volumeHasTriggeredEnd = remember { mutableStateOf(false) }
                                val isVolumeDragged by volumeInteractionSource.collectIsDraggedAsState()
                                val isVolumePressed by volumeInteractionSource.collectIsPressedAsState()
                                val isVolumeActive = isVolumeDragged || isVolumePressed

                                
                                var dragVolume by remember { mutableFloatStateOf(systemVolume) }
                                
                                
                                val scope = rememberCoroutineScope()
                                
                                LaunchedEffect(systemVolume) {
                                    if (!isVolumeActive) dragVolume = systemVolume
                                }

                                
                                val animatedSystemVolume by animateFloatAsState(
                                    targetValue = systemVolume,
                                     animationSpec = tween(durationMillis = JUNOMotion.DurationFast, easing = JUNOMotion.EmphasizedDecelerate),
                                    label = "animatedSystemVolume"
                                )
                                
                                val volume = if (isCasting) castVolume else {
                                    if (isVolumeActive) dragVolume else animatedSystemVolume
                                }
                                
                                val volumeTrackHeight by animateDpAsState(
                                    targetValue = if (isVolumeActive) 16.dp else 10.dp,
                                    animationSpec = JUNOMotion.CrispSpringDp,
                                    label = "volumeTrackHeight"
                                )

                                val volumeIconScale by animateFloatAsState(
                                    targetValue = if (isVolumeActive) 1.15f else 1f,
                                    animationSpec = JUNOMotion.CrispSpring,
                                    label = "volumeIconScale"
                                )

                                Icon(
                                    painter = painterResource(R.drawable.volume_mute),
                                    contentDescription = null,
                                    tint = textButtonColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer(scaleX = volumeIconScale, scaleY = volumeIconScale)
                                )

                                Spacer(Modifier.width(JUNOSpacing.sm))

                                Slider(
                                    value = volume,
                                    onValueChange = { newVolume ->
                                        dragVolume = newVolume
                                        if (isCasting) {
                                            castHandler?.setVolume(newVolume)
                                        } else {
                                            
                                            scope.launch(Dispatchers.Default) {
                                                val newStep = (newVolume * maxSystemVolume).roundToInt()
                                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newStep, 0)
                                            }
                                        }
                                        val percent = newVolume
                                        if (kotlin.math.abs(percent - lastVolumePercent.floatValue) >= 0.02f) {
                                            hapticManager.performMicroTick()
                                            lastVolumePercent.floatValue = percent
                                        }
                                        if (percent <= 0.005f) {
                                            if (!volumeHasTriggeredStart.value) {
                                                hapticManager.performBoundaryFeedback()
                                                volumeHasTriggeredStart.value = true
                                            }
                                        } else {
                                            volumeHasTriggeredStart.value = false
                                        }
                                        if (percent >= 0.995f) {
                                            if (!volumeHasTriggeredEnd.value) {
                                                hapticManager.performBoundaryFeedback()
                                                volumeHasTriggeredEnd.value = true
                                            }
                                        } else {
                                            volumeHasTriggeredEnd.value = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    interactionSource = volumeInteractionSource,
                                    thumb = {},
                                    track = { sliderState ->
                                        PlayerSliderTrack(
                                            sliderState = sliderState,
                                            colors = SliderDefaults.colors(
                                                activeTrackColor = textButtonColor.copy(alpha = 0.7f),
                                                inactiveTrackColor = textButtonColor.copy(alpha = 0.15f)
                                            ),
                                            trackHeight = volumeTrackHeight
                                        )
                                    }
                                )

                                Spacer(Modifier.width(JUNOSpacing.sm))

                                Icon(
                                    painter = painterResource(R.drawable.volume_up),
                                    contentDescription = null,
                                    tint = textButtonColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer(scaleX = volumeIconScale, scaleY = volumeIconScale)
                                )
                            }
                        }

                        var lastNonNullName by remember { mutableStateOf<String?>(null) }
                        LaunchedEffect(bluetoothDeviceName) {
                            if (bluetoothDeviceName != null) lastNonNullName = bluetoothDeviceName
                        }

                        AnimatedVisibility(
                            visible = !useNewPlayerDesign && bluetoothDeviceName != null,
                            enter = fadeIn(tween(durationMillis = JUNOMotion.DurationSlow, easing = JUNOMotion.EmphasizedDecelerate)) + expandVertically(tween(durationMillis = JUNOMotion.DurationSlow, easing = JUNOMotion.EmphasizedDecelerate)),
                            exit = fadeOut(tween(durationMillis = JUNOMotion.DurationSlow, easing = JUNOMotion.EmphasizedDecelerate)) + shrinkVertically(tween(durationMillis = JUNOMotion.DurationSlow, easing = JUNOMotion.EmphasizedDecelerate)),
                            label = "BluetoothInfoVisibility"
                        ) {
                            val nameToShow = bluetoothDeviceName ?: lastNonNullName
                            Column {
                                Spacer(Modifier.height(JUNOSpacing.xs))
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            when {
                                                isSpeaker(nameToShow) -> R.drawable.speaker_applemusic
                                                isBuds(nameToShow) -> R.drawable.apple_airpods
                                                else -> R.drawable.apple_headset
                                            }
                                        ),
                                        contentDescription = null,
                                        tint = textButtonColor.copy(alpha = 0.7f),
                                        modifier = Modifier.size(
                                            when {
                                                isSpeaker(nameToShow) -> 18.dp
                                                isBuds(nameToShow) -> 20.dp
                                                else -> 16.dp
                                            }
                                        )
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = nameToShow ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textButtonColor.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val bottomPadding by animateDpAsState(
            targetValue = if (isFullScreen) 0.dp else WindowInsets.systemBars.asPaddingValues().calculateBottomPadding(),
            label = "bottomPadding"
        )

        when (LocalConfiguration.current.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> {
                val density = LocalDensity.current
                val verticalPadding = max(
                    WindowInsets.systemBars.getTop(density),
                    WindowInsets.systemBars.getBottom(density)
                )
                val verticalPaddingDp = with(density) { verticalPadding.toDp() }
                val verticalWindowInsets = WindowInsets(left = 0.dp, top = verticalPaddingDp, right = 0.dp, bottom = verticalPaddingDp)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                if (dragAmount > 40f) {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    state.collapseSoft()
                                }
                            }
                        }
                ) {
                    // ── Top Pull-Down Pill Handle ──
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                            .width(42.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(TextBackgroundColor.copy(alpha = 0.35f))
                            .clickable {
                                hapticManager.performHaptic(HapticType.LIGHT)
                                state.collapseSoft()
                            }
                    )

                    Row(
                        modifier = Modifier
                            .windowInsetsPadding(
                                WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).add(verticalWindowInsets)
                            )
                            .padding(top = 18.dp, bottom = bottomPadding)
                            .fillMaxSize(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        // ═══════════════════════════════════════════════════════
                        // LEFT PANEL — Album Art with Atmospheric Glow & Gestures
                        // ═══════════════════════════════════════════════════════
                        var lsArtworkDragOffset by remember { mutableFloatStateOf(0f) }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f)
                                .padding(start = 24.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { lsArtworkDragOffset = 0f },
                                        onDragEnd = {
                                            if (lsArtworkDragOffset < -60f && canSkipNext) {
                                                hapticManager.performHaptic(HapticType.LIGHT)
                                                playerConnection.seekToNext()
                                            } else if (lsArtworkDragOffset > 60f && canSkipPrevious) {
                                                hapticManager.performHaptic(HapticType.LIGHT)
                                                playerConnection.seekToPrevious()
                                            }
                                            lsArtworkDragOffset = 0f
                                        },
                                        onDragCancel = { lsArtworkDragOffset = 0f },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            lsArtworkDragOffset += dragAmount
                                        }
                                    )
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = { offset ->
                                            val isLeftSide = offset.x < size.width / 2
                                            val curPos = playerConnection.player.currentPosition
                                            val dur = playerConnection.player.duration
                                            if (isLeftSide) {
                                                playerConnection.player.seekTo((curPos - 5000).coerceAtLeast(0))
                                            } else {
                                                playerConnection.player.seekTo((curPos + 5000).coerceAtMost(dur))
                                            }
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                        }
                                    )
                                }
                        ) {
                            // Atmospheric ambient glow behind art
                            AsyncImage(
                                model = mediaMetadata?.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize(0.92f)
                                    .clip(RoundedCornerShape(28.dp))
                                    .blur(45.dp)
                                    .graphicsLayer { alpha = 0.55f }
                            )

                            // Main Art Card
                            Card(
                                shape = RoundedCornerShape(28.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                modifier = Modifier
                                    .fillMaxSize(0.92f)
                                    .border(
                                        width = 1.dp,
                                        color = TextBackgroundColor.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(28.dp)
                                    )
                            ) {
                                AsyncImage(
                                    model = mediaMetadata?.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Subtle floating skip hints on left and right edges
                            if (canSkipPrevious) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 2.dp)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                        .clickable {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            playerConnection.seekToPrevious()
                                        }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.chevron_leftpx),
                                        contentDescription = "Previous Track",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            if (canSkipNext) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 2.dp)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                        .clickable {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            playerConnection.seekToNext()
                                        }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.chevron_right_px),
                                        contentDescription = "Next Track",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // ═══════════════════════════════════════════════════════
                        // RIGHT PANEL — Animated Tab Content (Controls, Lyrics, Queue)
                        // ═══════════════════════════════════════════════════════
                        AnimatedContent(
                            targetState = landscapeRightTab,
                            transitionSpec = {
                                fadeIn(animationSpec = JUNOMotion.SlowFloatSpec).togetherWith(
                                    fadeOut(animationSpec = JUNOMotion.SlowFloatSpec)
                                )
                            },
                            label = "LandscapeRightTab",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) { tab ->
                            when (tab) {

                                // ─── CONTROLS TAB (Matching Reference Image 2) ───
                                LandscapeTab.CONTROLS -> {
                                    Column(
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 24.dp, end = 28.dp, top = 6.dp, bottom = 10.dp)
                                            .pointerInput(Unit) {
                                                detectHorizontalDragGestures { change, dragAmount ->
                                                    change.consume()
                                                    if (dragAmount < -50) {
                                                        hapticManager.performHaptic(HapticType.LIGHT)
                                                        landscapeRightTab = LandscapeTab.QUEUE
                                                    }
                                                }
                                            }
                                    ) {
                                        // ── 1. Header: Song Title + Artist + Actions (Like + More) ──
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = mediaMetadata?.title.orEmpty(),
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = TextBackgroundColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.basicMarquee(
                                                        iterations = Int.MAX_VALUE,
                                                        initialDelayMillis = 2000,
                                                        velocity = 30.dp
                                                    )
                                                )
                                                Text(
                                                    text = mediaMetadata?.artists?.joinToString { it.name }.orEmpty(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = TextBackgroundColor.copy(alpha = 0.70f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.basicMarquee(
                                                        iterations = Int.MAX_VALUE,
                                                        initialDelayMillis = 2000,
                                                        velocity = 30.dp
                                                    )
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(12.dp))

                                            // Favorite / Like button
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(CircleShape)
                                                    .background(TextBackgroundColor.copy(alpha = 0.10f))
                                                    .clickable {
                                                        hapticManager.performHaptic(HapticType.LIGHT)
                                                        playerConnection.toggleLike()
                                                    }
                                            ) {
                                                Icon(
                                                    painter = painterResource(
                                                        if (currentSong?.song?.liked == true) R.drawable.favorite
                                                        else R.drawable.favorite_border
                                                    ),
                                                    contentDescription = "Like",
                                                    tint = if (currentSong?.song?.liked == true)
                                                        TextBackgroundColor
                                                    else
                                                        TextBackgroundColor.copy(alpha = 0.70f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            // More options button
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(CircleShape)
                                                    .background(TextBackgroundColor.copy(alpha = 0.10f))
                                                    .clickable {
                                                        hapticManager.performHaptic(HapticType.LIGHT)
                                                        menuState.show {
                                                            PlayerMenu(
                                                                mediaMetadata = mediaMetadata,
                                                                navController = navController,
                                                                playerBottomSheetState = state,
                                                                artworkColors = gradientColors,
                                                                onShowDetailsDialog = {
                                                                    mediaMetadata?.id?.let {
                                                                        bottomSheetPageState.show {
                                                                            ShowMediaInfo(it)
                                                                        }
                                                                    }
                                                                },
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.more_horiz),
                                                    contentDescription = "More",
                                                    tint = TextBackgroundColor.copy(alpha = 0.70f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }

                                        // ── 2. Progress Slider & Audio Format Badge ──
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            val lsPos = sliderPosition ?: effectivePosition
                                            val lsDur = duration.toFloat().coerceAtLeast(1f)

                                            val lsInteractionSource = remember { MutableInteractionSource() }
                                            val isSliderDragged by lsInteractionSource.collectIsDraggedAsState()
                                            val isSliderPressed by lsInteractionSource.collectIsPressedAsState()
                                            val isSliderActive = isSliderDragged || isSliderPressed

                                            val sliderTrackHeight by animateDpAsState(
                                                targetValue = if (isSliderActive) 6.dp else 4.dp,
                                                animationSpec = JUNOMotion.CrispSpringDp,
                                                label = "lsTrackHeight"
                                            )

                                            Slider(
                                                value = lsPos.toFloat().coerceIn(0f, lsDur),
                                                valueRange = 0f..lsDur,
                                                onValueChange = { sliderPosition = it.toLong() },
                                                onValueChangeFinished = {
                                                    sliderPosition?.let { playerConnection.player.seekTo(it) }
                                                    sliderPosition = null
                                                },
                                                interactionSource = lsInteractionSource,
                                                thumb = {},
                                                track = { sliderState ->
                                                    PlayerSliderTrack(
                                                        sliderState = sliderState,
                                                        colors = SliderDefaults.colors(
                                                            activeTrackColor = TextBackgroundColor,
                                                            inactiveTrackColor = TextBackgroundColor.copy(alpha = 0.20f)
                                                        ),
                                                        trackHeight = sliderTrackHeight
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )

                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 2.dp)
                                            ) {
                                                Text(
                                                    text = remember(lsPos) { makeTimeString(lsPos) },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextBackgroundColor.copy(alpha = 0.65f)
                                                )

                                                // Elegant Audio Format Capsule (Dolby / Lossless / Codec)
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(TextBackgroundColor.copy(alpha = 0.08f))
                                                        .border(
                                                            width = 0.5.dp,
                                                            color = TextBackgroundColor.copy(alpha = 0.22f),
                                                            shape = CircleShape
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 2.5.dp)
                                                ) {
                                                    val formatText = remember(currentAudioFormat, currentFormatEntity) {
                                                        val localAudioFormat = currentAudioFormat
                                                        val localFormatEntity = currentFormatEntity
                                                        val codecStr = localAudioFormat?.sampleMimeType?.substringAfter("audio/")?.uppercase()
                                                            ?: localFormatEntity?.codecs?.uppercase()
                                                            ?: ""
                                                        var bitrateStr = ""
                                                        if (localFormatEntity?.bitrate != null && localFormatEntity.bitrate > 0) {
                                                            bitrateStr = "${localFormatEntity.bitrate / 1000} kbps"
                                                        } else if (localAudioFormat?.bitrate != null && localAudioFormat.bitrate > 0) {
                                                            bitrateStr = "${localAudioFormat.bitrate / 1000} kbps"
                                                        }
                                                        val isLossless = codecStr.contains("FLAC") || codecStr.contains("ALAC") || codecStr.contains("WAV")
                                                        val label = if (isLossless) "LOSSLESS" else if (codecStr.isNotEmpty()) codecStr else "JUNO PURE AUDIO"
                                                        if (bitrateStr.isNotEmpty() && !isLossless) "$label • $bitrateStr" else label
                                                    }
                                                    Text(
                                                        text = formatText,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 1.2.sp,
                                                            fontSize = 10.sp
                                                        ),
                                                        color = TextBackgroundColor.copy(alpha = 0.85f),
                                                        maxLines = 1,
                                                    )
                                                }

                                                Text(
                                                    text = remember(duration, lsPos) {
                                                        if (duration != C.TIME_UNSET) "-" + makeTimeString((duration - lsPos).coerceAtLeast(0)) else ""
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextBackgroundColor.copy(alpha = 0.65f)
                                                )
                                            }
                                        }

                                        // ── 3. Transport Controls (Previous, Play/Pause, Next) ──
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            // Previous
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        enabled = canSkipPrevious,
                                                        onClick = {
                                                            hapticManager.performHaptic(HapticType.LIGHT)
                                                            playerConnection.seekToPrevious()
                                                        }
                                                    )
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.skip_previous),
                                                    contentDescription = "Previous",
                                                    tint = if (canSkipPrevious) TextBackgroundColor else TextBackgroundColor.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(36.dp)
                                                )
                                            }

                                            // Play / Pause — Prominent horizontal capsule pill control
                                            val playPauseCapsuleShape = RoundedCornerShape(percent = 50)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .width(136.dp)
                                                    .height(58.dp)
                                                    .shadow(elevation = 8.dp, shape = playPauseCapsuleShape)
                                                    .clip(playPauseCapsuleShape)
                                                    .background(textButtonColor)
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = {
                                                            hapticManager.performHaptic(HapticType.MEDIUM)
                                                            if (isCasting) {
                                                                if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                                                            } else if (playbackState == STATE_ENDED) {
                                                                playerConnection.player.seekTo(0, 0)
                                                                playerConnection.player.playWhenReady = true
                                                            } else {
                                                                playerConnection.togglePlayPause()
                                                            }
                                                        }
                                                    )
                                            ) {
                                                AnimatedContent(
                                                    targetState = effectiveIsPlaying,
                                                    transitionSpec = {
                                                        fadeIn(animationSpec = JUNOMotion.FastFloatSpec) togetherWith
                                                            fadeOut(animationSpec = JUNOMotion.FastFloatSpec)
                                                    },
                                                    label = "lsPlayPauseIcon"
                                                ) { playing ->
                                                    Icon(
                                                        painter = painterResource(
                                                            if (playing) R.drawable.pause else R.drawable.play
                                                        ),
                                                        contentDescription = if (playing) "Pause" else "Play",
                                                        tint = iconButtonColor,
                                                        modifier = Modifier.size(34.dp)
                                                    )
                                                }
                                            }

                                            // Next
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        enabled = canSkipNext,
                                                        onClick = {
                                                            hapticManager.performHaptic(HapticType.LIGHT)
                                                            playerConnection.seekToNext()
                                                        }
                                                    )
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.skip_next),
                                                    contentDescription = "Next",
                                                    tint = if (canSkipNext) TextBackgroundColor else TextBackgroundColor.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(36.dp)
                                                )
                                            }
                                        }

                                        // ── 4. System Media Volume Slider (Direct from Reference Image 2) ──
                                        val lsVolumeInteractionSource = remember { MutableInteractionSource() }
                                        val isLsVolumeDragged by lsVolumeInteractionSource.collectIsDraggedAsState()
                                        val isLsVolumePressed by lsVolumeInteractionSource.collectIsPressedAsState()
                                        val isLsVolumeActive = isLsVolumeDragged || isLsVolumePressed
                                        var lsDragVolume by remember { mutableFloatStateOf(systemVolume) }
                                        LaunchedEffect(systemVolume) {
                                            if (!isLsVolumeActive) lsDragVolume = systemVolume
                                        }
                                        val animatedLsVolume by animateFloatAsState(
                                            targetValue = systemVolume,
                                            animationSpec = tween(durationMillis = JUNOMotion.DurationFast, easing = JUNOMotion.EmphasizedDecelerate),
                                            label = "animatedLsVolume"
                                        )
                                        val lsCurrentVolume = if (isCasting) castVolume else {
                                            if (isLsVolumeActive) lsDragVolume else animatedLsVolume
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.volume_mute),
                                                contentDescription = "Volume Mute",
                                                tint = TextBackgroundColor.copy(alpha = 0.60f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Slider(
                                                value = lsCurrentVolume.coerceIn(0f, 1f),
                                                onValueChange = { newVolume ->
                                                    lsDragVolume = newVolume
                                                    if (isCasting) {
                                                        castHandler?.setVolume(newVolume)
                                                    } else {
                                                        coroutineScope.launch(Dispatchers.Default) {
                                                            val newStep = (newVolume * maxSystemVolume).roundToInt()
                                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newStep, 0)
                                                        }
                                                    }
                                                },
                                                interactionSource = lsVolumeInteractionSource,
                                                thumb = {},
                                                track = { sliderState ->
                                                    PlayerSliderTrack(
                                                        sliderState = sliderState,
                                                        colors = SliderDefaults.colors(
                                                            activeTrackColor = TextBackgroundColor.copy(alpha = 0.90f),
                                                            inactiveTrackColor = TextBackgroundColor.copy(alpha = 0.20f)
                                                        ),
                                                        trackHeight = if (isLsVolumeActive) 8.dp else 5.dp
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Icon(
                                                painter = painterResource(R.drawable.volume_up),
                                                contentDescription = "Volume Up",
                                                tint = TextBackgroundColor.copy(alpha = 0.60f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        // ── 5. Bottom Utility Dock: 6 Individual Glass Buttons ──
                                        val lsArtworkAccent = remember(gradientColors) { gradientColors.firstOrNull() ?: TextBackgroundColor }

                                        @Composable
                                        fun LsSecondaryButton(
                                            icon: Int,
                                            contentDesc: String,
                                            isActive: Boolean = false,
                                            activeColor: Color = lsArtworkAccent,
                                            onClick: () -> Unit
                                        ) {
                                            val interaction = remember { MutableInteractionSource() }
                                            val isPressed by interaction.collectIsPressedAsState()
                                            val scale by animateFloatAsState(
                                                targetValue = if (isPressed) 0.85f else 1.0f,
                                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                                                label = "lsBtnScale_$contentDesc"
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .graphicsLayer { scaleX = scale; scaleY = scale }
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isActive) activeColor.copy(alpha = 0.22f)
                                                        else Color.White.copy(alpha = 0.08f),
                                                        CircleShape
                                                    )
                                                    .border(
                                                        width = 0.8.dp,
                                                        color = if (isActive) activeColor.copy(alpha = 0.5f)
                                                               else Color.White.copy(alpha = 0.12f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable(
                                                        interactionSource = interaction,
                                                        indication = null,
                                                        onClick = onClick
                                                    )
                                            ) {
                                                Icon(
                                                    painter = painterResource(icon),
                                                    contentDescription = contentDesc,
                                                    tint = if (isActive) activeColor else TextBackgroundColor.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp)
                                        ) {
                                            // 1. Synced Lyrics
                                            LsSecondaryButton(
                                                icon = R.drawable.lyrics,
                                                contentDesc = "Lyrics",
                                                isActive = landscapeRightTab == LandscapeTab.LYRICS,
                                                onClick = {
                                                    hapticManager.performHaptic(HapticType.LIGHT)
                                                    landscapeRightTab = LandscapeTab.LYRICS
                                                }
                                            )

                                            // 2. Equalizer
                                            LsSecondaryButton(
                                                icon = R.drawable.equalizer,
                                                contentDesc = "Equalizer",
                                                onClick = {
                                                    hapticManager.performHaptic(HapticType.LIGHT)
                                                    navController.navigate("settings/equalizer")
                                                }
                                            )

                                            // 3. Queue
                                            LsSecondaryButton(
                                                icon = R.drawable.queue_music,
                                                contentDesc = "Queue",
                                                isActive = landscapeRightTab == LandscapeTab.QUEUE,
                                                onClick = {
                                                    hapticManager.performHaptic(HapticType.LIGHT)
                                                    landscapeRightTab = LandscapeTab.QUEUE
                                                }
                                            )

                                            // 4. Shuffle
                                            LsSecondaryButton(
                                                icon = if (shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle,
                                                contentDesc = "Shuffle",
                                                isActive = shuffleModeEnabled,
                                                onClick = {
                                                    hapticManager.performHaptic(HapticType.LIGHT)
                                                    playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled
                                                }
                                            )

                                            // 5. Repeat
                                            val lsRepeatActive = repeatMode != Player.REPEAT_MODE_OFF
                                            LsSecondaryButton(
                                                icon = when (repeatMode) {
                                                    Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                                    else -> R.drawable.repeat
                                                },
                                                contentDesc = "Repeat",
                                                isActive = lsRepeatActive,
                                                onClick = {
                                                    hapticManager.performHaptic(HapticType.LIGHT)
                                                    playerConnection.player.toggleRepeatMode()
                                                }
                                            )

                                            // 6. Sleep Timer
                                            LsSecondaryButton(
                                                icon = R.drawable.sleep_timer,
                                                contentDesc = "Sleep Timer",
                                                isActive = sleepTimerEnabled,
                                                onClick = {
                                                    hapticManager.performHaptic(HapticType.LIGHT)
                                                    showSleepTimerDropUp = !showSleepTimerDropUp
                                                }
                                            )
                                        }
                                    }
                                }

                                // ─── LYRICS TAB ─────────────────────────────────
                                LandscapeTab.LYRICS -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = mediaMetadata?.title.orEmpty(),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = TextBackgroundColor
                                                )
                                                Text(
                                                    text = mediaMetadata?.artists?.joinToString { it.name }.orEmpty(),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = TextBackgroundColor.copy(alpha = 0.65f)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    hapticManager.performHaptic(HapticType.LIGHT)
                                                    landscapeRightTab = LandscapeTab.CONTROLS
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.close),
                                                    contentDescription = "Close Lyrics",
                                                    tint = TextBackgroundColor
                                                )
                                            }
                                        }

                                        Box(modifier = Modifier.weight(1f)) {
                                            InlineLyricsView(
                                                mediaMetadata = mediaMetadata,
                                                showLyrics = true,
                                                positionProvider = { effectivePosition },
                                                isFullscreen = isFullScreen,
                                                onToggleFullscreen = { isFullScreen = !isFullScreen }
                                            )
                                        }
                                    }
                                }

                                // ─── QUEUE TAB ──────────────────────────────────
                                LandscapeTab.QUEUE -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 8.dp)
                                            .pointerInput(Unit) {
                                                detectHorizontalDragGestures { change, dragAmount ->
                                                    change.consume()
                                                    if (dragAmount > 50) {
                                                        hapticManager.performHaptic(HapticType.LIGHT)
                                                        landscapeRightTab = LandscapeTab.CONTROLS
                                                    }
                                                }
                                            }
                                    ) {
                                        QueueContent(
                                            navController = navController,
                                            background = Color.Transparent,
                                            onBackgroundColor = onBackgroundColor,
                                            TextBackgroundColor = TextBackgroundColor,
                                            textButtonColor = textButtonColor,
                                            iconButtonColor = iconButtonColor,
                                            pureBlack = pureBlack,
                                            playerBottomSheetState = state,
                                            isPanel = true,
                                            onCloseClick = {
                                                hapticManager.performHaptic(HapticType.LIGHT)
                                                landscapeRightTab = LandscapeTab.CONTROLS
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                    Modifier
                        .nestedScroll(state.preUpPostDownNestedScrollConnection)
                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                        .padding(bottom = bottomPadding)
                        .animateContentSize(),
                ) {
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .weight(1f),
                    ) {
                        
                        val currentSliderPosition by rememberUpdatedState(sliderPosition)
                        val sliderPositionProvider = remember { { currentSliderPosition } }
                        val isExpandedProvider = remember(state) { { state.isExpanded } }
                        AnimatedContent(
                            targetState = showInlineLyrics,
                            label = "LyricsTransition",
                            transitionSpec = {
                                if (targetState) {
                                    (fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                                        scaleIn(initialScale = 0.94f, animationSpec = tween(320, easing = FastOutSlowInEasing)))
                                        .togetherWith(
                                            fadeOut(animationSpec = tween(200, easing = FastOutLinearInEasing)) +
                                                scaleOut(targetScale = 0.96f, animationSpec = tween(200, easing = FastOutLinearInEasing))
                                        )
                                } else {
                                    (fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                                        scaleIn(initialScale = 0.96f, animationSpec = tween(320, easing = FastOutSlowInEasing)))
                                        .togetherWith(
                                            fadeOut(animationSpec = tween(200, easing = FastOutLinearInEasing)) +
                                                scaleOut(targetScale = 0.94f, animationSpec = tween(200, easing = FastOutLinearInEasing))
                                        )
                                }
                            }
                        ) { showLyrics ->
                            if (showLyrics) {
                                InlineLyricsView(
                                    mediaMetadata = mediaMetadata,
                                    showLyrics = showLyrics,
                                    positionProvider = { effectivePosition },
                                    isFullscreen = isFullScreen,
                                    onToggleFullscreen = { isFullScreen = !isFullScreen }
                                )
                            } else {
                                Thumbnail(
                                    sliderPositionProvider = sliderPositionProvider,
                                    modifier = Modifier.nestedScroll(state.preUpPostDownNestedScrollConnection),
                                    isPlayerExpanded = isExpandedProvider,
                                )
                            }
                        }
                    }

                    mediaMetadata?.let {
                        CompositionLocalProvider(LocalAppBackdrop provides playerBackdrop) {
                            controlsContent(it)
                        }
                    }

                    Spacer(Modifier.height(if (useNewPlayerDesign) 30.dp else JUNOSpacing.xs))
                }
            }
        }

        AnimatedVisibility(
            visible = !isFullScreen && !isLandscape,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Queue(
                state = queueSheetState,
                playerBottomSheetState = state,
            navController = navController,
            background =
            if (useBlackBackground) {
                Color.Black
            } else {
                MaterialTheme.colorScheme.surface 
            },
            onBackgroundColor = onBackgroundColor,
            TextBackgroundColor = TextBackgroundColor,
            textButtonColor = textButtonColor,
            iconButtonColor = iconButtonColor,
            pureBlack = pureBlack,
            showInlineLyrics = showInlineLyrics,
            playerBackground = playerBackground,
            onToggleLyrics = {
                showInlineLyrics = !showInlineLyrics
            },
            )
        }

        val smoothCurve = remember { CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f) }
        val smoothOutCurve = remember { CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f) }

        // ── Sleep Timer Smooth Minimal Glass Drop-Up Overlay (Smooth, Slow, Non-Bouncy) ──
        AnimatedVisibility(
            visible = showSleepTimerDropUp,
            enter = fadeIn(animationSpec = tween(durationMillis = 320, easing = LinearOutSlowInEasing)) +
                    slideInVertically(
                        initialOffsetY = { (it * 0.22f).toInt() },
                        animationSpec = tween(durationMillis = 380, easing = smoothCurve)
                    ) +
                    scaleIn(
                        initialScale = 0.94f,
                        transformOrigin = TransformOrigin(0.5f, 1.0f),
                        animationSpec = tween(durationMillis = 380, easing = smoothCurve)
                    ),
            exit = fadeOut(animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing)) +
                   slideOutVertically(
                       targetOffsetY = { (it * 0.18f).toInt() },
                       animationSpec = tween(durationMillis = 260, easing = smoothOutCurve)
                   ) +
                   scaleOut(
                       targetScale = 0.96f,
                       transformOrigin = TransformOrigin(0.5f, 1.0f),
                       animationSpec = tween(durationMillis = 260, easing = smoothOutCurve)
                   ),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        showSleepTimerDropUp = false
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (isLandscape) Modifier.widthIn(max = 620.dp).padding(horizontal = 24.dp, vertical = 12.dp)
                            else Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 78.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* prevent dismiss click inside card */ }
                ) {
                    SleepTimerDropUp(
                        sleepTimer = playerConnection.service.sleepTimer,
                        onDismiss = { showSleepTimerDropUp = false },
                        artworkColors = if (gradientColors.isNotEmpty()) gradientColors
                                       else listOfNotNull(
                                           activePalette?.getVibrantColor(fallbackColor)?.let { Color(it) },
                                           activePalette?.getDominantColor(fallbackColor)?.let { Color(it) }
                                       )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InlineLyricsView(
    mediaMetadata: MediaMetadata?,
    showLyrics: Boolean,
    positionProvider: () -> Long,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
    val lyrics = remember(currentLyrics, mediaMetadata) {
        if (currentLyrics?.id == mediaMetadata?.id) {
            currentLyrics?.lyrics?.trim()
        } else {
            null
        }
    }
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(mediaMetadata?.id, currentLyrics) {
        if (mediaMetadata != null && currentLyrics == null) {
            delay(500)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val entryPoint = EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        bharadwaj.juno.music.di.LyricsHelperEntryPoint::class.java
                    )
                    val lyricsHelper = entryPoint.lyricsHelper()
                    val fetchedLyricsWithProvider = lyricsHelper.getLyrics(mediaMetadata)
                    database.query {
                        upsert(LyricsEntity(mediaMetadata.id, fetchedLyricsWithProvider.lyrics, fetchedLyricsWithProvider.provider))
                    }
                } catch (e: Exception) {
                    
                }
            }
        }
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (!isLandscape || isFullscreen) Modifier.statusBarsPadding() else Modifier)
            .clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        when {
            lyrics == null -> {
                ContainedLoadingIndicator()
            }
            lyrics == LyricsEntity.LYRICS_NOT_FOUND -> {
                Text(
                    text = stringResource(R.string.lyrics_not_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
            else -> {
                val lyricsContent: @Composable () -> Unit = {
                    Lyrics(
                        sliderPositionProvider = positionProvider,
                        modifier = Modifier.padding(horizontal = 24.dp),
                        showLyrics = showLyrics
                    )
                }
                ProvideTextStyle(
                    value = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                ) {
                    lyricsContent()
                }
            }
        }

        // Fullscreen Lyrics Toggle Button (Liquid Glass Pill)
        if (onToggleFullscreen != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp, top = 12.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable {
                        hapticManager.performHaptic(HapticType.LIGHT)
                        onToggleFullscreen()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        if (isFullscreen) R.drawable.fullscreen_exit else R.drawable.fullscreen
                    ),
                    contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen Lyrics",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}


@Composable
fun MoreActionsButton(
    mediaMetadata: MediaMetadata,
    navController: NavController,
    state: BottomSheetState,
    textButtonColor: Color,
    iconButtonColor: Color
) {
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(textButtonColor)
            .clickable {
                menuState.show {
                    PlayerMenu(
                        mediaMetadata = mediaMetadata,
                        navController = navController,
                        playerBottomSheetState = state,
                        onShowDetailsDialog = {
                            mediaMetadata.id.let {
                                bottomSheetPageState.show {
                                    ShowMediaInfo(it)
                                }
                            }
                        },
                        onDismiss = menuState::dismiss
                    )
                }
            }
    ) {
        Image(
            painter = painterResource(R.drawable.more_vert),
            contentDescription = null,
            colorFilter = ColorFilter.tint(iconButtonColor)
        )
    }
}

@Composable
private fun PlayerMoreMenuButton(
    mediaMetadata: MediaMetadata,
    navController: NavController,
    state: BottomSheetState,
    textButtonColor: Color,
    iconButtonColor: Color,
) {
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current

    Box(
        contentAlignment = Alignment.Center,
        modifier =
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(textButtonColor)
            .clickable {
                menuState.show {
                    PlayerMenu(
                        mediaMetadata = mediaMetadata,
                        navController = navController,
                        playerBottomSheetState = state,
                        onShowDetailsDialog = {
                            mediaMetadata.id.let {
                                bottomSheetPageState.show {
                                    ShowMediaInfo(it)
                                }
                            }
                        },
                        onDismiss = menuState::dismiss,
                    )
                }
            },
    ) {
        Image(
            painter = painterResource(R.drawable.more_horiz),
            contentDescription = null,
            colorFilter = ColorFilter.tint(iconButtonColor),
        )
    }
}

@Composable
private fun BackgroundVideoView(
    videoUrl: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isVideoReady by remember(videoUrl) { mutableStateOf(false) }
    
    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setMaxVideoSize(4096, 4096)
                .setForceHighestSupportedBitrate(true)
                .build()
        }
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setTargetBufferBytes(20 * 1024 * 1024) 
                    .build()
            )
            .build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                playWhenReady = isPlaying
            }
    }

    val aspectRatioFrameLayout = remember {
        AspectRatioFrameLayout(context).apply {
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspectRatioFrameLayout.setAspectRatio(videoSize.width.toFloat() / videoSize.height)
                }
            }
            override fun onRenderedFirstFrame() {
                isVideoReady = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(videoUrl) {
        isVideoReady = false
        val mediaItem = MediaItem.Builder()
            .setUri(videoUrl)
            .setMimeType(if (videoUrl.contains("m3u8")) MimeTypes.APPLICATION_M3U8 else MimeTypes.VIDEO_MP4)
            .build()
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
    }

    LaunchedEffect(isPlaying) {
        exoPlayer.playWhenReady = isPlaying
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (isVideoReady) 1f else 0f,
        animationSpec = tween(800, easing = JUNOMotion.EmphasizedDecelerate),
        label = "videoAlpha"
    )

    AndroidView(
        factory = { _ ->
            aspectRatioFrameLayout.apply {
                
                isEnabled = false
                isClickable = false
                isFocusable = false

                
                if (childCount == 0) {
                    val textureView = TextureView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    }
                    addView(textureView)
                    exoPlayer.setVideoTextureView(textureView)
                }
            }
        },
        modifier = modifier.alpha(alpha)
    )
}

@Composable
private fun PlaybackProgressBlock(
    effectivePositionProvider: () -> Long,
    duration: Long,
    sliderStyle: SliderStyle,
    squigglySlider: Boolean,
    effectiveIsPlaying: Boolean,
    isListenTogetherGuest: Boolean,
    textButtonColor: Color,
    playerBackground: PlayerBackgroundStyle,
    useDarkTheme: Boolean,
    useNewPlayerDesign: Boolean,
    hapticManager: HapticManager,
    playerConnection: PlayerConnection,
    isCasting: Boolean,
    castHandler: CastConnectionHandler?,
    TextBackgroundColor: Color,
    sleepTimerEnabled: Boolean,
    sleepTimerTimeLeft: Long,
    showCodecOnPlayer: Boolean,
    currentAudioFormat: androidx.media3.common.Format?,
    currentFormatEntity: FormatEntity?,
    onSleepTimerClick: () -> Unit,
    onSeekFinished: (Long) -> Unit
) {
    var sliderPosition by remember { mutableStateOf<Long?>(null) }
    val lastSeekPercent = remember { mutableFloatStateOf(-1f) }
    val seekHasTriggeredStart = remember { mutableStateOf(false) }
    val seekHasTriggeredEnd = remember { mutableStateOf(false) }
    val effectivePosition = effectivePositionProvider()

    when (sliderStyle) {
        SliderStyle.DEFAULT -> {
            Slider(
                value = (sliderPosition ?: effectivePosition).toFloat(),
                valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                onValueChange = {
                    if (!isListenTogetherGuest) {
                        sliderPosition = it.toLong()
                        val percent = if (duration > 0) it / duration.toFloat() else 0f
                        if (kotlin.math.abs(percent - lastSeekPercent.floatValue) >= 0.02f) {
                            hapticManager.performMicroTick()
                            lastSeekPercent.floatValue = percent
                        }
                        if (percent <= 0.005f) {
                            if (!seekHasTriggeredStart.value) {
                                hapticManager.performBoundaryFeedback()
                                seekHasTriggeredStart.value = true
                            }
                        } else {
                            seekHasTriggeredStart.value = false
                        }
                        if (percent >= 0.995f) {
                            if (!seekHasTriggeredEnd.value) {
                                hapticManager.performBoundaryFeedback()
                                seekHasTriggeredEnd.value = true
                            }
                        } else {
                            seekHasTriggeredEnd.value = false
                        }
                    }
                },
                onValueChangeFinished = {
                    if (!isListenTogetherGuest) {
                        sliderPosition?.let {
                            if (isCasting) {
                                castHandler?.seekTo(it)
                            } else {
                                playerConnection.player.seekTo(it)
                            }
                            onSeekFinished(it)
                        }
                        sliderPosition = null
                    }
                },
                enabled = !isListenTogetherGuest,
                colors = PlayerSliderColors.getSliderColors(
                    activeColor = if (useNewPlayerDesign) textButtonColor else textButtonColor.copy(alpha = 0.7f),
                    playerBackground = playerBackground,
                    useDarkTheme = useDarkTheme
                ),
                modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
            )
        }

        SliderStyle.WAVY -> {
            if (squigglySlider) {
                SquigglySlider(
                    value = (sliderPosition ?: effectivePosition).toFloat(),
                    valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                    onValueChange = {
                        sliderPosition = it.toLong()
                        val percent = if (duration > 0) it / duration.toFloat() else 0f
                        if (kotlin.math.abs(percent - lastSeekPercent.floatValue) >= 0.02f) {
                            hapticManager.performMicroTick()
                            lastSeekPercent.floatValue = percent
                        }
                        if (percent <= 0.005f) {
                            if (!seekHasTriggeredStart.value) {
                                hapticManager.performBoundaryFeedback()
                                seekHasTriggeredStart.value = true
                            }
                        } else {
                            seekHasTriggeredStart.value = false
                        }
                        if (percent >= 0.995f) {
                            if (!seekHasTriggeredEnd.value) {
                                hapticManager.performBoundaryFeedback()
                                seekHasTriggeredEnd.value = true
                            }
                        } else {
                            seekHasTriggeredEnd.value = false
                        }
                    },
                    onValueChangeFinished = {
                        sliderPosition?.let {
                            if (isCasting) {
                                castHandler?.seekTo(it)
                            } else {
                                playerConnection.player.seekTo(it)
                            }
                            onSeekFinished(it)
                        }
                        sliderPosition = null
                    },
                    modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
                    colors = PlayerSliderColors.getSliderColors(
                        activeColor = if (useNewPlayerDesign) textButtonColor else textButtonColor.copy(alpha = 0.7f),
                        playerBackground = playerBackground,
                        useDarkTheme = useDarkTheme
                    ),
                    isPlaying = effectiveIsPlaying,
                )
            } else {
                WavySlider(
                    value = (sliderPosition ?: effectivePosition).toFloat(),
                    valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                    onValueChange = {
                        sliderPosition = it.toLong()
                        val percent = if (duration > 0) it / duration.toFloat() else 0f
                        if (kotlin.math.abs(percent - lastSeekPercent.floatValue) >= 0.02f) {
                            hapticManager.performMicroTick()
                            lastSeekPercent.floatValue = percent
                        }
                        if (percent <= 0.005f) {
                            if (!seekHasTriggeredStart.value) {
                                hapticManager.performBoundaryFeedback()
                                seekHasTriggeredStart.value = true
                            }
                        } else {
                            seekHasTriggeredStart.value = false
                        }
                        if (percent >= 0.995f) {
                            if (!seekHasTriggeredEnd.value) {
                                hapticManager.performBoundaryFeedback()
                                seekHasTriggeredEnd.value = true
                            }
                        } else {
                            seekHasTriggeredEnd.value = false
                        }
                    },
                    onValueChangeFinished = {
                        sliderPosition?.let {
                            if (isCasting) {
                                castHandler?.seekTo(it)
                            } else {
                                playerConnection.player.seekTo(it)
                            }
                            onSeekFinished(it)
                        }
                        sliderPosition = null
                    },
                    colors = PlayerSliderColors.getSliderColors(
                        activeColor = if (useNewPlayerDesign) textButtonColor else textButtonColor.copy(alpha = 0.7f),
                        playerBackground = playerBackground,
                        useDarkTheme = useDarkTheme
                    ),
                    modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
                    isPlaying = effectiveIsPlaying
                )
            }
        }

        SliderStyle.SLIM -> {
            val trackInteractionSource = remember { MutableInteractionSource() }
            val isTrackDragged by trackInteractionSource.collectIsDraggedAsState()
            val isTrackPressed by trackInteractionSource.collectIsPressedAsState()
            val isTrackActive = (isTrackDragged || isTrackPressed) && !useNewPlayerDesign

            val trackHeight by animateDpAsState(
                targetValue = if (isTrackActive) 16.dp else 10.dp,
                animationSpec = JUNOMotion.CrispSpringDp,
                label = "trackHeight"
            )

            Slider(
                value = (sliderPosition ?: effectivePosition).toFloat(),
                valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                onValueChange = {
                    if (!isListenTogetherGuest) {
                        sliderPosition = it.toLong()
                        val percent = if (duration > 0) it / duration.toFloat() else 0f
                        if (kotlin.math.abs(percent - lastSeekPercent.floatValue) >= 0.02f) {
                            hapticManager.performMicroTick()
                            lastSeekPercent.floatValue = percent
                        }
                        if (percent <= 0.005f) {
                            if (!seekHasTriggeredStart.value) {
                                hapticManager.performBoundaryFeedback()
                                seekHasTriggeredStart.value = true
                            }
                        } else {
                            seekHasTriggeredStart.value = false
                        }
                        if (percent >= 0.995f) {
                            if (!seekHasTriggeredEnd.value) {
                                hapticManager.performBoundaryFeedback()
                                seekHasTriggeredEnd.value = true
                            }
                        } else {
                            seekHasTriggeredEnd.value = false
                        }
                    }
                },
                onValueChangeFinished = {
                    if (!isListenTogetherGuest) {
                        sliderPosition?.let {
                            if (isCasting) {
                                castHandler?.seekTo(it)
                            } else {
                                playerConnection.player.seekTo(it)
                            }
                            onSeekFinished(it)
                        }
                        sliderPosition = null
                    }
                },
                enabled = !isListenTogetherGuest,
                interactionSource = trackInteractionSource,
                thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                track = { sliderState ->
                    PlayerSliderTrack(
                        sliderState = sliderState,
                        trackHeight = trackHeight,
                        colors = PlayerSliderColors.getSliderColors(
                            activeColor = if (useNewPlayerDesign) textButtonColor else textButtonColor.copy(alpha = 0.7f),
                            playerBackground = playerBackground,
                            useDarkTheme = useDarkTheme
                        )
                    )
                },
                modifier = Modifier.padding(horizontal = PlayerHorizontalPadding)
            )
        }
    }
    Spacer(Modifier.height(JUNOSpacing.xxs))

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayerHorizontalPadding + 4.dp),
    ) {
        Text(
            text = makeTimeString(sliderPosition ?: effectivePosition),
            style = MaterialTheme.typography.labelMedium,
            color = TextBackgroundColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier.weight(1f)
        ) {
            if (!useNewPlayerDesign && sleepTimerEnabled) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(TextBackgroundColor.copy(alpha = 0.08f))
                        .border(
                            width = 0.5.dp,
                            color = TextBackgroundColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable {
                            onSleepTimerClick()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    AnimatedContent(
                        targetState = sleepTimerEnabled,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(durationMillis = JUNOMotion.DurationNormal, easing = JUNOMotion.EmphasizedDecelerate)) togetherWith
                                    fadeOut(animationSpec = tween(durationMillis = JUNOMotion.DurationNormal, easing = JUNOMotion.EmphasizedDecelerate))
                        },
                        label = "QualityTimerSwitcher"
                    ) { isTimerActive ->
                        if (isTimerActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.sleep_timer),
                                    contentDescription = null,
                                    tint = TextBackgroundColor.copy(alpha = 0.8f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = makeTimeString(sleepTimerTimeLeft.coerceAtLeast(0)),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.5.sp
                                    ),
                                    color = TextBackgroundColor.copy(alpha = 0.8f),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            if (showCodecOnPlayer) {
                val formatText = remember(currentAudioFormat, currentFormatEntity) {
                    val localAudioFormat = currentAudioFormat
                    val localFormatEntity = currentFormatEntity
                    val codecStr = localAudioFormat?.sampleMimeType?.substringAfter("audio/")?.uppercase() ?: localFormatEntity?.codecs?.uppercase() ?: ""
                    var bitrateStr = ""
                    if (localFormatEntity?.bitrate != null && localFormatEntity.bitrate > 0) {
                        bitrateStr = "${localFormatEntity.bitrate / 1000} kbps"
                    } else if (localAudioFormat?.bitrate != null && localAudioFormat.bitrate > 0) {
                        bitrateStr = "${localAudioFormat.bitrate / 1000} kbps"
                    }
                    val isLossless = codecStr.contains("FLAC") || codecStr.contains("ALAC") || codecStr.contains("WAV")
                    val losslessStr = if (isLossless) "Lossless" else ""
                    listOf(codecStr, bitrateStr, losslessStr).filter { it.isNotEmpty() }.joinToString(" • ")
                }
                if (formatText.isNotEmpty()) {
                    Text(
                        text = formatText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontSize = 10.sp
                        ),
                        color = TextBackgroundColor.copy(alpha = 0.7f),
                    )
                }
            }
        }

        Text(
            text = if (duration != C.TIME_UNSET) makeTimeString(duration) else "",
            style = MaterialTheme.typography.labelMedium,
            color = TextBackgroundColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

