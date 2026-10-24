/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package bharadwaj.juno.music.utils

import com.music.innertube.models.YouTubeClient
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale

/**
 * The identity a googlevideo URL says minted it, so the media fetch carries matching headers.
 * googlevideo compares the `c=`/`cver=` baked into the stream URL against the incoming HTTP
 * request headers; mismatches cause throttling or HTTP 403.
 */
data class PlayerClient(
    val clientName: String,
    val clientVersion: String,
    val userAgent: String,
    val origin: String? = null,
) {
    val referer: String?
        get() = origin?.let { "$it/" }

    fun mediaHeaders(): Map<String, String> = buildMap {
        put("User-Agent", userAgent)
        origin?.let { put("Origin", it) }
        referer?.let { put("Referer", it) }
    }

    companion object {
        private const val MUSIC_ORIGIN = "https://music.youtube.com"
        private const val YOUTUBE_ORIGIN = "https://www.youtube.com"

        val VISIONOS = PlayerClient(
            clientName = "VISIONOS",
            clientVersion = "0.1",
            userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
        )

        val IOS = PlayerClient(
            clientName = "IOS",
            clientVersion = "21.03.3",
            userAgent = "com.google.ios.youtube/21.03.3 (iPad7,6; U; CPU iPadOS 17_7_10 like Mac OS X; en-US)",
        )

        val ANDROID_VR = PlayerClient(
            clientName = "ANDROID_VR",
            clientVersion = "1.65.10",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
        )

        val ANDROID = PlayerClient(
            clientName = "ANDROID",
            clientVersion = "21.03.38",
            userAgent = "com.google.android.youtube/21.03.38 (Linux; U; Android 14) gzip",
        )

        val WEB_REMIX = PlayerClient(
            clientName = "WEB_REMIX",
            clientVersion = "1.20260213.01.00",
            userAgent = YouTubeClient.USER_AGENT_WEB,
            origin = MUSIC_ORIGIN,
        )

        val WEB = PlayerClient(
            clientName = "WEB",
            clientVersion = "2.20260213.00.00",
            userAgent = YouTubeClient.USER_AGENT_WEB,
            origin = YOUTUBE_ORIGIN,
        )

        val TVHTML5 = PlayerClient(
            clientName = "TVHTML5",
            clientVersion = "7.20260213.00.00",
            userAgent = "Mozilla/5.0(SMART-TV; Linux; Tizen 4.0.0.2) AppleWebkit/605.1.15 (KHTML, like Gecko) SamsungBrowser/9.2 TV Safari/605.1.15",
            origin = YOUTUBE_ORIGIN,
        )

        fun forClient(client: YouTubeClient): PlayerClient {
            return when (client.clientName) {
                "VISIONOS" -> VISIONOS.copy(clientVersion = client.clientVersion, userAgent = client.userAgent)
                "ANDROID_VR" -> ANDROID_VR.copy(clientVersion = client.clientVersion, userAgent = client.userAgent)
                "WEB_REMIX" -> WEB_REMIX.copy(clientVersion = client.clientVersion, userAgent = client.userAgent)
                "WEB", "WEB_CREATOR" -> WEB.copy(clientVersion = client.clientVersion, userAgent = client.userAgent)
                "TVHTML5" -> TVHTML5.copy(clientVersion = client.clientVersion, userAgent = client.userAgent)
                "IOS" -> IOS.copy(clientVersion = client.clientVersion, userAgent = client.userAgent)
                "ANDROID" -> ANDROID.copy(clientVersion = client.clientVersion, userAgent = client.userAgent)
                else -> PlayerClient(client.clientName, client.clientVersion, client.userAgent)
            }
        }

        fun forStreamUrl(url: String): PlayerClient {
            val parsed = url.toHttpUrlOrNull() ?: return VISIONOS
            val name = parsed.queryParameter("c")?.uppercase(Locale.ROOT) ?: return VISIONOS
            val version = parsed.queryParameter("cver")
            return when {
                name.startsWith("VISIONOS") -> VISIONOS.copy(clientVersion = version ?: VISIONOS.clientVersion)
                name.startsWith("IOS") -> IOS.copy(clientVersion = version ?: IOS.clientVersion)
                name == "ANDROID_VR" -> ANDROID_VR.copy(clientVersion = version ?: ANDROID_VR.clientVersion)
                name.startsWith("ANDROID") -> ANDROID.copy(clientVersion = version ?: ANDROID.clientVersion)
                name.startsWith("TVHTML5") -> TVHTML5.copy(clientVersion = version ?: TVHTML5.clientVersion)
                name == "WEB_REMIX" -> WEB_REMIX.copy(clientVersion = version ?: WEB_REMIX.clientVersion)
                name.startsWith("WEB") || name == "MWEB" -> WEB.copy(clientVersion = version ?: WEB.clientVersion)
                else -> VISIONOS
            }
        }
    }
}
