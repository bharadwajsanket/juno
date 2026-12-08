package bharadwaj.juno.music.ui.screens.equalizer.axion

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import bharadwaj.juno.music.R
import bharadwaj.juno.music.eq.data.SavedEQProfile
import bharadwaj.juno.music.ui.component.JunoSwitch
import bharadwaj.juno.music.utils.HapticManager
import bharadwaj.juno.music.utils.HapticType
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Modern JUNO 7.5.4 Studio Equalizer
 * Premium glassmorphic interface, tactile acoustic tuning cards (Bass, Mid, Treble),
 * curated studio presets, and 10-band precision console.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AxionEqScreen(
    onBackClick: () -> Unit,
    viewModel: AxionEqViewModel = hiltViewModel()
) {
    val enabled by viewModel.enabled.collectAsState()
    val bandGains by viewModel.bandGains.collectAsState()
    val mode by viewModel.mode.collectAsState()
    val isDirty by viewModel.isDirty.collectAsState()
    val customProfiles by viewModel.customProfiles.collectAsState()

    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    var showSaveDialog by remember { mutableStateOf(false) }

    if (showSaveDialog) {
        SavePresetDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                viewModel.saveCustomProfile(name)
                showSaveDialog = false
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            // Modern Edge-to-Edge Glass Top Bar
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable {
                                hapticManager.performHaptic(HapticType.LIGHT)
                                onBackClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Equalizer",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "32-BIT DSP STUDIO ENGINE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                fontSize = 10.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // ── 1. Master Audio Processing Card ──
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(
                    1.dp,
                    if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
                    else Color.White.copy(alpha = 0.08f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            hapticManager.performHaptic(HapticType.LIGHT)
                            viewModel.setEnabled(!enabled)
                        }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            )
                            .border(
                                1.dp,
                                if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                                else Color.Transparent,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.equalizer),
                            contentDescription = null,
                            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Audio Processing",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (enabled) "Active • Custom frequency curves" else "Bypassed • Raw bit-perfect output",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    JunoSwitch(
                        checked = enabled,
                        onCheckedChange = {
                            hapticManager.performHaptic(HapticType.LIGHT)
                            viewModel.setEnabled(it)
                        }
                    )
                }
            }

            // ── 2. Mode Selector Pill Tabs ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(percent = 50))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Tab 0: Acoustic Tuning
                val isSimple = mode == 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            if (isSimple) MaterialTheme.colorScheme.primary
                            else Color.Transparent
                        )
                        .clickable {
                            hapticManager.performHaptic(HapticType.LIGHT)
                            viewModel.setMode(0)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Acoustic Tuning",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSimple) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.5.sp
                        ),
                        color = if (isSimple) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }

                // Tab 1: 10-Band Console
                val isAdvanced = mode == 1
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            if (isAdvanced) MaterialTheme.colorScheme.primary
                            else Color.Transparent
                        )
                        .clickable {
                            hapticManager.performHaptic(HapticType.LIGHT)
                            viewModel.setMode(1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "10-Band Console",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isAdvanced) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.5.sp
                        ),
                        color = if (isAdvanced) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // ── 3. Content Mode Animated Switch ──
            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(180))) },
                label = "eqContentMode"
            ) { targetMode ->
                when (targetMode) {
                    0 -> ModernAcousticTuningMode(
                        bandGains = bandGains,
                        enabled = enabled,
                        viewModel = viewModel,
                        isDirty = isDirty,
                        onSaveClick = { showSaveDialog = true }
                    )
                    else -> Modern10BandConsoleMode(
                        bandGains = bandGains,
                        enabled = enabled,
                        onBandChange = { band, value ->
                            viewModel.setBandGain(band, value)
                        },
                        onReset = {
                            viewModel.reset()
                        },
                        onSaveClick = { showSaveDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

/**
 * Modern Acoustic Tuning Mode (replaces old wireframe canvas)
 * Clean sliders for Bass, Mid, and Treble with real-time dB readouts and categorized studio presets.
 */
@Composable
private fun ModernAcousticTuningMode(
    bandGains: FloatArray,
    enabled: Boolean,
    viewModel: AxionEqViewModel,
    isDirty: Boolean,
    onSaveClick: () -> Unit
) {
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }

    var bass by remember { mutableFloatStateOf(0f) }
    var mid by remember { mutableFloatStateOf(0f) }
    var treble by remember { mutableFloatStateOf(0f) }

    fun syncFromBands() {
        bass = bandGains[1] / 50f
        mid = (bandGains[4] + bandGains[5]) / 2f / 50f
        treble = bandGains[8] / 50f
    }

    fun applyTriangle() {
        val bv = (bass * 50f).coerceIn(-600f, 600f)
        val mv = (mid * 50f).coerceIn(-600f, 600f)
        val tv = (treble * 50f).coerceIn(-600f, 600f)
        val newGains = FloatArray(10)
        newGains[0] = bv * 1.1f
        newGains[1] = bv * 1.0f
        newGains[2] = bv * 0.7f + mv * 0.3f
        newGains[3] = bv * 0.2f + mv * 0.8f
        newGains[4] = mv * 1.0f
        newGains[5] = mv * 1.0f
        newGains[6] = mv * 0.8f + tv * 0.2f
        newGains[7] = mv * 0.3f + tv * 0.7f
        newGains[8] = tv * 1.0f
        newGains[9] = tv * 1.15f
        viewModel.setBandsGains(newGains, fromUser = true)
    }

    LaunchedEffect(bandGains) {
        syncFromBands()
    }

    val junoSignatures = listOf(
        R.string.eq_preset_flat to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        R.string.eq_preset_juno_signature to floatArrayOf(150f, 100f, 50f, 0f, -20f, 0f, 80f, 150f, 200f, 150f),
        R.string.eq_preset_acoustic to floatArrayOf(150f, 150f, 50f, 75f, 100f, 75f, 125f, 175f, 150f, 75f),
        R.string.eq_preset_bass_boost to floatArrayOf(500f, 400f, 250f, 100f, 0f, -50f, 0f, 100f, 200f, 300f),
        R.string.eq_preset_pure_clarity to floatArrayOf(-100f, -50f, 0f, 50f, 150f, 250f, 300f, 250f, 150f, 100f),
        R.string.eq_preset_soft_bass to floatArrayOf(200f, 180f, 140f, 80f, 30f, 20f, 60f, 90f, 110f, 130f),
    )

    val genrePresets = listOf(
        R.string.eq_preset_electronic to floatArrayOf(350f, 280f, 120f, -50f, -150f, 50f, 180f, 300f, 400f, 500f),
        R.string.eq_preset_rock to floatArrayOf(300f, 220f, 150f, 50f, -100f, 120f, 200f, 250f, 320f, 380f),
        R.string.eq_preset_pop to floatArrayOf(-150f, 0f, 100f, 180f, 250f, 220f, 150f, 80f, -50f, -120f),
        R.string.eq_preset_jazz to floatArrayOf(150f, 100f, 60f, 140f, 200f, 180f, 120f, 180f, 220f, 200f),
        R.string.eq_preset_voice to floatArrayOf(-250f, -150f, 0f, 200f, 400f, 380f, 200f, 120f, 0f, -120f),
    )

    val spatialPresets = listOf(
        R.string.eq_preset_dolby_open to floatArrayOf(150f, 180f, 220f, 180f, 160f, 210f, 250f, 280f, 180f, 80f),
        R.string.eq_preset_dolby_rich to floatArrayOf(100f, 160f, 200f, 220f, 280f, 260f, 240f, 200f, 150f, 50f),
        R.string.eq_preset_dirac_music to floatArrayOf(200f, 140f, 80f, 0f, 30f, 80f, 140f, 200f, 280f, 350f),
        R.string.eq_preset_dirac_movie to floatArrayOf(300f, 250f, 150f, 0f, 70f, 120f, 180f, 250f, 320f, 400f),
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // ── 3 Tactile Frequency Slider Cards (Bass, Mid, Treble) ──
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Bass Slider
                AcousticBandSlider(
                    title = "Bass",
                    subtitle = "31Hz – 250Hz • Punch & Depth",
                    value = bass,
                    onValueChange = {
                        bass = it
                        applyTriangle()
                    },
                    enabled = enabled
                )

                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                // Mid Slider
                AcousticBandSlider(
                    title = "Mids",
                    subtitle = "500Hz – 2kHz • Vocals & Clarity",
                    value = mid,
                    onValueChange = {
                        mid = it
                        applyTriangle()
                    },
                    enabled = enabled
                )

                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                // Treble Slider
                AcousticBandSlider(
                    title = "Treble",
                    subtitle = "4kHz – 16kHz • Sparkle & Air",
                    value = treble,
                    onValueChange = {
                        treble = it
                        applyTriangle()
                    },
                    enabled = enabled
                )
            }
        }

        // Save Custom Preset Indicator
        AnimatedVisibility(
            visible = isDirty && enabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Button(
                onClick = {
                    hapticManager.performHaptic(HapticType.MEDIUM)
                    onSaveClick()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.done),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Current Profile as Preset", fontWeight = FontWeight.Bold)
            }
        }

        // ── Presets: JUNO Signatures ──
        PresetCategorySection(
            title = "JUNO Signatures",
            presets = junoSignatures,
            currentBands = bandGains,
            enabled = enabled,
            onSelect = { gains ->
                viewModel.setBandsGains(gains, fromUser = false)
            }
        )

        // ── Presets: Music Genres ──
        PresetCategorySection(
            title = "Genre Tunings",
            presets = genrePresets,
            currentBands = bandGains,
            enabled = enabled,
            onSelect = { gains ->
                viewModel.setBandsGains(gains, fromUser = false)
            }
        )

        // ── Presets: Spatial & Cinema ──
        PresetCategorySection(
            title = "Spatial & Surround Profiles",
            presets = spatialPresets,
            currentBands = bandGains,
            enabled = enabled,
            onSelect = { gains ->
                viewModel.setBandsGains(gains, fromUser = false)
            }
        )
    }
}

/**
 * Modern 10-Band Precision Graphic Console
 */
@Composable
private fun Modern10BandConsoleMode(
    bandGains: FloatArray,
    enabled: Boolean,
    onBandChange: (Int, Float) -> Unit,
    onReset: () -> Unit,
    onSaveClick: () -> Unit
) {
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    val bandLabels = arrayOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp, horizontal = 8.dp)
            ) {
                Text(
                    text = "10-BAND GRAPHIC CONSOLE (±12 dB)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 12.dp, bottom = 12.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (band in 0..9) {
                        ModernVerticalBandFader(
                            label = bandLabels[band],
                            gain = bandGains[band],
                            enabled = enabled,
                            onGainChange = { onBandChange(band, it) }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    hapticManager.performHaptic(HapticType.MEDIUM)
                    onReset()
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(percent = 50),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
            ) {
                Icon(
                    painter = painterResource(R.drawable.replay),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset to Flat")
            }

            Button(
                onClick = {
                    hapticManager.performHaptic(HapticType.LIGHT)
                    onSaveClick()
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.done),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Preset")
            }
        }
    }
}

/**
 * Individual modern frequency slider with real-time dB readout and center detent tick
 */
@Composable
private fun AcousticBandSlider(
    title: String,
    subtitle: String,
    value: Float, // -10f to +10f
    onValueChange: (Float) -> Unit,
    enabled: Boolean
) {
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    val lastVal = remember { mutableFloatStateOf(value) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Real-time dB pill badge
            val dbText = remember(value) {
                val db = value * 0.6f
                if (abs(db) < 0.1f) "0.0 dB"
                else if (db > 0) "+%.1f dB".format(db)
                else "%.1f dB".format(db)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (abs(value) > 0.2f && enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = dbText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = if (abs(value) > 0.2f && enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Slider(
            value = value,
            onValueChange = { newVal ->
                if (abs(newVal - lastVal.floatValue) >= 1.0f) {
                    hapticManager.performMicroTick()
                    lastVal.floatValue = newVal
                }
                onValueChange(newVal)
            },
            valueRange = -10f..10f,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.12f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Category preset pill chips with matching detection
 */
@Composable
private fun PresetCategorySection(
    title: String,
    presets: List<Pair<Int, FloatArray>>,
    currentBands: FloatArray,
    enabled: Boolean,
    onSelect: (FloatArray) -> Unit
) {
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            modifier = Modifier.padding(start = 2.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (nameRes, gains) ->
                val isSelected = remember(currentBands, gains) {
                    gains.indices.all { i -> abs(currentBands[i] - gains[i]) < 25f }
                }

                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected && enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        )
                        .border(
                            1.dp,
                            if (isSelected && enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = enabled) {
                            hapticManager.performHaptic(HapticType.LIGHT)
                            onSelect(gains)
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(nameRes),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.5.sp
                        ),
                        color = if (isSelected && enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * Vertical Fader for 10-Band Console
 */
@Composable
private fun ModernVerticalBandFader(
    label: String,
    gain: Float, // -600f to +600f
    enabled: Boolean,
    onGainChange: (Float) -> Unit
) {
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    val lastFader = remember { mutableFloatStateOf(gain) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(52.dp)
            .padding(vertical = 4.dp)
    ) {
        val db = gain / 50f
        Text(
            text = if (abs(db) < 0.2f) "0" else "%+.0f".format(db),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp
            ),
            color = if (abs(db) > 0.5f && enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Vertical Slider container
        Box(
            modifier = Modifier
                .height(180.dp)
                .width(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Slider(
                value = gain,
                onValueChange = { newG ->
                    if (abs(newG - lastFader.floatValue) >= 50f) {
                        hapticManager.performMicroTick()
                        lastFader.floatValue = newG
                    }
                    onGainChange(newG)
                },
                valueRange = -600f..600f,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                ),
                modifier = Modifier
                    .graphicsLayer {
                        rotationZ = 270f
                    }
                    .width(180.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavePresetDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Save Equalizer Preset",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Preset name (e.g. My Bass Tuning)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(percent = 50)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
