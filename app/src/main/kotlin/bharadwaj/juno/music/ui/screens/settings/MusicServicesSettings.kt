package bharadwaj.juno.music.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import bharadwaj.juno.music.LocalPlayerAwareWindowInsets
import bharadwaj.juno.music.R
import bharadwaj.juno.music.constants.DefaultRedirectProviderKey
import bharadwaj.juno.music.constants.MusicRedirectProvider
import bharadwaj.juno.music.constants.SpotifyRedirectEnabledKey
import bharadwaj.juno.music.constants.YouTubeMusicRedirectEnabledKey
import bharadwaj.juno.music.ui.component.IconButton
import bharadwaj.juno.music.ui.component.Material3SettingsGroup
import bharadwaj.juno.music.ui.component.Material3SettingsItem
import bharadwaj.juno.music.ui.utils.backToMain
import bharadwaj.juno.music.utils.rememberEnumPreference
import bharadwaj.juno.music.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicServicesSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (defaultProvider, onDefaultProviderChange) = rememberEnumPreference(
        DefaultRedirectProviderKey,
        MusicRedirectProvider.YOUTUBE_MUSIC,
    )
    val (ytEnabled, onYtEnabledChange) = rememberPreference(
        YouTubeMusicRedirectEnabledKey,
        defaultValue = true,
    )
    val (spotifyEnabled, onSpotifyEnabledChange) = rememberPreference(
        SpotifyRedirectEnabledKey,
        defaultValue = false,
    )

    Column(
        modifier = Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
            ),
        )

        Material3SettingsGroup(
            title = "Default Redirect Provider",
            items = listOf(
                Material3SettingsItem(
                    title = { Text("YouTube Music") },
                    description = { Text("Open track link or search in YouTube Music") },
                    icon = painterResource(R.drawable.globe_search),
                    trailingContent = {
                        RadioButton(
                            selected = defaultProvider == MusicRedirectProvider.YOUTUBE_MUSIC,
                            onClick = { onDefaultProviderChange(MusicRedirectProvider.YOUTUBE_MUSIC) },
                        )
                    },
                    onClick = { onDefaultProviderChange(MusicRedirectProvider.YOUTUBE_MUSIC) },
                ),
                Material3SettingsItem(
                    title = { Text("Spotify") },
                    description = { Text("Match track metadata and open in Spotify or web") },
                    icon = painterResource(R.drawable.ic_spotify),
                    trailingContent = {
                        RadioButton(
                            selected = defaultProvider == MusicRedirectProvider.SPOTIFY,
                            onClick = {
                                if (!spotifyEnabled) onSpotifyEnabledChange(true)
                                onDefaultProviderChange(MusicRedirectProvider.SPOTIFY)
                            },
                        )
                    },
                    onClick = {
                        if (!spotifyEnabled) onSpotifyEnabledChange(true)
                        onDefaultProviderChange(MusicRedirectProvider.SPOTIFY)
                    },
                ),
            ),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Material3SettingsGroup(
            title = "Music Services",
            items = listOf(
                Material3SettingsItem(
                    title = { Text("YouTube Music") },
                    description = { Text("Show YouTube Music redirect in track menus") },
                    icon = painterResource(R.drawable.globe_search),
                    trailingContent = {
                        Switch(
                            checked = ytEnabled,
                            onCheckedChange = { onYtEnabledChange(it) },
                        )
                    },
                    onClick = { onYtEnabledChange(!ytEnabled) },
                ),
                Material3SettingsItem(
                    title = { Text("Spotify (Optional)") },
                    description = { Text("Redirect using track title, artist, and album metadata") },
                    icon = painterResource(R.drawable.ic_spotify),
                    trailingContent = {
                        Switch(
                            checked = spotifyEnabled,
                            onCheckedChange = { enabled ->
                                onSpotifyEnabledChange(enabled)
                                if (!enabled && defaultProvider == MusicRedirectProvider.SPOTIFY) {
                                    onDefaultProviderChange(MusicRedirectProvider.YOUTUBE_MUSIC)
                                }
                            },
                        )
                    },
                    onClick = {
                        val next = !spotifyEnabled
                        onSpotifyEnabledChange(next)
                        if (!next && defaultProvider == MusicRedirectProvider.SPOTIFY) {
                            onDefaultProviderChange(MusicRedirectProvider.YOUTUBE_MUSIC)
                        }
                    },
                ),
            ),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "External redirects open the selected service app or web page without Spotify login, streaming, or library sync.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
            ),
        )
        Spacer(modifier = Modifier.height(32.dp))
    }

    TopAppBar(
        title = { Text("Music Services") },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        },
        scrollBehavior = scrollBehavior,
    )
}
