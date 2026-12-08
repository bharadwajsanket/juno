package bharadwaj.juno.music.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import bharadwaj.juno.music.R
import bharadwaj.juno.music.junomusic.AudioDeviceBottomSheet
import bharadwaj.juno.music.utils.HapticManager
import bharadwaj.juno.music.utils.HapticType

import bharadwaj.juno.music.junomusic.getConnectedBluetoothDeviceName
import bharadwaj.juno.music.junomusic.isAirPods
import bharadwaj.juno.music.junomusic.isGenericTws
import bharadwaj.juno.music.junomusic.isSpeaker
import bharadwaj.juno.music.junomusic.isWiredHeadsetConnected

/**
 * Audio Output / Device Cast Button for F-Droid builds.
 * Displays accurate AirPods, TWS, Speaker, Wired or Cast icon and opens audio device sheet.
 */
@Composable
fun CastButton(
    modifier: Modifier = Modifier,
    tintColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val context = LocalContext.current
    val hapticManager = remember { HapticManager.getInstance(context) }
    var showDeviceSheet by remember { mutableStateOf(false) }

    val btDeviceName = remember(showDeviceSheet) { getConnectedBluetoothDeviceName(context) }
    val isWired = remember(showDeviceSheet) { isWiredHeadsetConnected(context) }

    val (iconRes, iconDesc) = when {
        isAirPods(btDeviceName) -> Pair(R.drawable.apple_airpods, btDeviceName ?: "AirPods")
        isGenericTws(btDeviceName) -> Pair(R.drawable.apple_headset, btDeviceName ?: "TWS")
        isSpeaker(btDeviceName) -> Pair(R.drawable.speaker_applemusic, btDeviceName ?: "Speaker")
        btDeviceName != null -> Pair(R.drawable.apple_headset, btDeviceName)
        isWired -> Pair(R.drawable.apple_headset, "Wired Headphones")
        else -> Pair(R.drawable.cast, "Audio Output")
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .clickable {
                hapticManager.performHaptic(HapticType.LIGHT)
                showDeviceSheet = true
            }
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = iconDesc,
            tint = tintColor,
            modifier = Modifier.size(22.dp)
        )
    }

    if (showDeviceSheet) {
        AudioDeviceBottomSheet(onDismiss = { showDeviceSheet = false })
    }
}

