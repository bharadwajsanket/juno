package bharadwaj.juno.music.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import bharadwaj.juno.music.R
import bharadwaj.juno.music.constants.LocalProfileNameKey
import bharadwaj.juno.music.utils.HapticManager
import bharadwaj.juno.music.utils.HapticType
import bharadwaj.juno.music.utils.rememberPreference
import java.util.Calendar

/**
 * JUNO 7.5.4 Cinematic Onboarding & First-Launch Experience.
 *
 * 4 Acts:
 * - Act 0: The Prologue (Atmospheric Living Sky & Hi-Res Audio Introduction)
 * - Act 1: Your Space (Personalized Display Name with real-time greeting preview)
 * - Act 2: Connected Experience (Intelligent, transparent & optional permissions)
 * - Act 3: MISSION COMPLETE ("Your space. Your music. Your JUNO.")
 */
@Composable
fun WelcomeDialog(
    onDismissRequest: () -> Unit,
    onComplete: () -> Unit = {}
) {
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    var currentStep by remember { mutableIntStateOf(0) }
    val (localProfileName, onLocalProfileNameChange) = rememberPreference(LocalProfileNameKey, "")
    var nameInput by remember { mutableStateOf(localProfileName) }

    val notificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.POST_NOTIFICATIONS
    } else null

    val storagePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val locationPermission = Manifest.permission.ACCESS_COARSE_LOCATION

    var isNotificationGranted by remember {
        mutableStateOf(
            notificationPermission == null ||
                ContextCompat.checkSelfPermission(context, notificationPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    var isStorageGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, storagePermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    var isLocationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, locationPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isNotificationGranted = granted
    }

    val storageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isStorageGranted = granted
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isLocationGranted = granted
    }

    var showLearnMore by remember { mutableStateOf(false) }

    if (showLearnMore) {
        AlertDialog(
            onDismissRequest = { showLearnMore = false },
            title = { Text("Living Sky & Privacy", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "• Location Purpose: Juno calculates sunset, sunrise, and twilight lighting to match your music environment.\n\n" +
                           "• On-Device Only: Your location stays entirely on your phone and is never transmitted or stored remotely.\n\n" +
                           "• Approximate: Only coarse location is used. GPS precision is never requested.\n\n" +
                           "• Optional: If skipped, Living Sky uses standard local time-based lighting.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showLearnMore = false }) {
                    Text("Understood")
                }
            }
        )
    }

    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greetingPrefix = remember(currentHour) {
        when (currentHour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
    }

    Dialog(
        onDismissRequest = {
            if (currentStep == 3) onDismissRequest()
        },
        properties = DialogProperties(
            dismissOnBackPress = (currentStep == 3),
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f)
                    )
                )
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ── Top Storyline Progress Pills (4 Steps) ──────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { stepIndex ->
                        val isActive = stepIndex == currentStep
                        val isPassed = stepIndex < currentStep
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isActive -> MaterialTheme.colorScheme.primary
                                        isPassed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                                    }
                                )
                        )
                    }
                }

                // ── Step Content Animated Carousel ───────────────────────────────────────
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(320)))
                                .togetherWith(slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(260)))
                        } else {
                            (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(320)))
                                .togetherWith(slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(260)))
                        }
                    },
                    label = "storyline_onboarding"
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (step) {
                            // ── ACT 0: THE OVERTURE / WELCOME INTRO ──────────────────────────
                            0 -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                            CircleShape
                                        )
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.music_note),
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Text(
                                    text = "Welcome to JUNO",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = "Music in its purest rhythm. Designed with Liquid Glass aesthetics, crafted for true listening.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 22.sp
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StoryHighlightItem(
                                        iconRes = R.drawable.album,
                                        title = "Living Sky & Atmosphere",
                                        desc = "A visual experience harmonized with your local sky and time of day."
                                    )
                                    StoryHighlightItem(
                                        iconRes = R.drawable.equalizer,
                                        title = "Hi-Res Studio Audio",
                                        desc = "Bit-perfect Opus & FLAC playback with customizable squiggly waveforms."
                                    )
                                    StoryHighlightItem(
                                        iconRes = R.drawable.security,
                                        title = "Private by Design",
                                        desc = "No ads, no tracking. Your listening stays strictly on-device."
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Button(
                                    onClick = {
                                        hapticManager.performHaptic(HapticType.LIGHT)
                                        currentStep = 1
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(26.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text("Begin Journey", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }

                            // ── ACT 1: YOUR SPACE / DISPLAY NAME ────────────────────────────
                            1 -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(70.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.person),
                                        contentDescription = null,
                                        modifier = Modifier.size(36.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Text(
                                    text = "Make JUNO Yours",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = "What should we call you? Your name will personalize your daily home greeting.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // Live Greeting Preview Card
                                val previewName = nameInput.trim().ifEmpty { "Listener" }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Text(
                                            text = "PREVIEW",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "$greetingPrefix, $previewName",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Ready to discover your sound",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    label = { Text("Display Name") },
                                    placeholder = { Text("e.g. Alex") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            val trimmed = nameInput.trim()
                                            onLocalProfileNameChange(trimmed)
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            currentStep = 2
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            onLocalProfileNameChange("")
                                            currentStep = 2
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(26.dp)
                                    ) {
                                        Text("Skip")
                                    }

                                    Button(
                                        onClick = {
                                            val trimmed = nameInput.trim()
                                            onLocalProfileNameChange(trimmed)
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            currentStep = 2
                                        },
                                        modifier = Modifier
                                            .weight(1.5f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(26.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text("Continue", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    }
                                }
                            }

                            // ── ACT 2: CONNECTED EXPERIENCE (PERMISSIONS & PRIVACY) ─────────
                            2 -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(70.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.security),
                                        contentDescription = null,
                                        modifier = Modifier.size(36.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Text(
                                    text = "Permissions & Privacy",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = "JUNO is private by design. Choose what features you'd like to enable:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // 1. Living Sky Atmosphere
                                    PermissionCardItem(
                                        iconRes = R.drawable.location_on,
                                        title = "Living Sky Atmosphere",
                                        desc = "Adapts Home sky to local sunrise, sunset, and twilight. Optional; time-based lighting is used if skipped.",
                                        isGranted = isLocationGranted,
                                        onGrant = {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            locationLauncher.launch(locationPermission)
                                        }
                                    )

                                    // 2. Media Notifications
                                    PermissionCardItem(
                                        iconRes = R.drawable.notification,
                                        title = "Media & Lockscreen Controls",
                                        desc = "Background playback controls, lockscreen player widget, and album art.",
                                        isGranted = isNotificationGranted,
                                        onGrant = {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            if (notificationPermission != null) {
                                                notificationLauncher.launch(notificationPermission)
                                            } else {
                                                isNotificationGranted = true
                                            }
                                        }
                                    )

                                    // 3. Local Music Library
                                    PermissionCardItem(
                                        iconRes = R.drawable.storage,
                                        title = "Local Music Library",
                                        desc = "Scan and play your high-res FLAC, MP3, and OPUS audio tracks stored on device.",
                                        isGranted = isStorageGranted,
                                        onGrant = {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            storageLauncher.launch(storagePermission)
                                        }
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            showLearnMore = true
                                        }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.info),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Privacy & Location Details",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            currentStep = 3
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(26.dp)
                                    ) {
                                        Text("Skip")
                                    }

                                    Button(
                                        onClick = {
                                            hapticManager.performHaptic(HapticType.LIGHT)
                                            currentStep = 3
                                        },
                                        modifier = Modifier
                                            .weight(1.5f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(26.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text("Continue", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    }
                                }
                            }

                            // ── ACT 3: MISSION COMPLETE (THE GRAND FINALE) ───────────────────
                            3 -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        .border(
                                            1.5.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                                            CircleShape
                                        )
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.check),
                                        contentDescription = null,
                                        modifier = Modifier.size(46.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Text(
                                    text = "MISSION COMPLETE",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.2.sp
                                    ),
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = "Your space. Your music. Your JUNO.",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.4.sp
                                    ),
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val welcomeName = localProfileName.trim()
                                        if (welcomeName.isNotEmpty()) {
                                            Text(
                                                text = "Welcome aboard, $welcomeName!",
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "Setup is complete. Ready to stream, explore, and listen in high fidelity.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = {
                                        hapticManager.performHaptic(HapticType.HEAVY)
                                        onComplete()
                                        onDismissRequest()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp),
                                    shape = RoundedCornerShape(27.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text("Enter JUNO", fontWeight = FontWeight.Bold, fontSize = 16.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryHighlightItem(
    iconRes: Int,
    title: String,
    desc: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PermissionCardItem(
    iconRes: Int,
    title: String,
    desc: String,
    isGranted: Boolean,
    onGrant: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (isGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isGranted) Color(0xFF2E7D32).copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = if (isGranted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
            if (isGranted) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF2E7D32).copy(alpha = 0.20f)
                ) {
                    Text(
                        text = "Granted",
                        color = Color(0xFF81C784),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                Button(
                    onClick = onGrant,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Allow", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
