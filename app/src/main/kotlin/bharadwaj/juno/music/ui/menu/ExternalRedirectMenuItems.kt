package bharadwaj.juno.music.ui.menu

import android.widget.Toast
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import bharadwaj.juno.music.R
import bharadwaj.juno.music.constants.DefaultRedirectProviderKey
import bharadwaj.juno.music.constants.MusicRedirectProvider
import bharadwaj.juno.music.constants.SpotifyRedirectEnabledKey
import bharadwaj.juno.music.constants.YouTubeMusicRedirectEnabledKey
import bharadwaj.juno.music.ui.component.Material3MenuItemData
import bharadwaj.juno.music.utils.ExternalMusicRedirector
import bharadwaj.juno.music.utils.RedirectTrackMetadata
import bharadwaj.juno.music.utils.rememberEnumPreference
import bharadwaj.juno.music.utils.rememberPreference

/**
 * Builds external redirect menu items (YouTube Music / optional Spotify)
 * ordered with the user's preferred default provider first.
 */
@Composable
fun rememberExternalRedirectMenuItems(
    metadata: RedirectTrackMetadata,
    onDismiss: () -> Unit,
): List<Material3MenuItemData> {
    val context = LocalContext.current
    val (defaultProvider) = rememberEnumPreference(
        DefaultRedirectProviderKey,
        MusicRedirectProvider.YOUTUBE_MUSIC,
    )
    val ytEnabled by rememberPreference(YouTubeMusicRedirectEnabledKey, defaultValue = true)
    val spotifyEnabled by rememberPreference(SpotifyRedirectEnabledKey, defaultValue = false)

    val providers = buildList {
        if (defaultProvider == MusicRedirectProvider.SPOTIFY) {
            if (spotifyEnabled) add(MusicRedirectProvider.SPOTIFY)
            if (ytEnabled) add(MusicRedirectProvider.YOUTUBE_MUSIC)
        } else {
            if (ytEnabled) add(MusicRedirectProvider.YOUTUBE_MUSIC)
            if (spotifyEnabled) add(MusicRedirectProvider.SPOTIFY)
        }
    }

    return providers.map { provider ->
        val isSpotify = provider == MusicRedirectProvider.SPOTIFY
        Material3MenuItemData(
            title = {
                Text(if (isSpotify) "Open in Spotify" else "Open in YouTube Music")
            },
            description = {
                Text(
                    if (provider == defaultProvider) "Default redirect provider"
                    else if (isSpotify) "Match metadata on Spotify"
                    else "Open track or search on YouTube Music"
                )
            },
            icon = {
                Icon(
                    painter = painterResource(if (isSpotify) R.drawable.ic_spotify else R.drawable.globe_search),
                    contentDescription = null,
                )
            },
            onClick = {
                ExternalMusicRedirector.buildTarget(provider, metadata)
                    .onSuccess { target ->
                        ExternalMusicRedirector.openTarget(context, target)
                            .onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message ?: "Unable to open external music service",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                    }
                    .onFailure { err ->
                        Toast.makeText(
                            context,
                            err.message ?: "Insufficient track metadata",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                onDismiss()
            },
        )
    }
}
