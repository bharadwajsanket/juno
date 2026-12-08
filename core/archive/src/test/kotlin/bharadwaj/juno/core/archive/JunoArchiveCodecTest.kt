package bharadwaj.juno.core.archive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class JunoArchiveCodecTest {

    private fun samplePngBytes(): ByteArray = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x00, 0x00, 0x00, 0x0D,
    )

    private fun samplePayload(): JunoArchivePayload = JunoArchivePayload(
        manifest = JunoArchiveManifest(
            exportedAt = "2026-12-09T00:00:00Z",
            sourceApp = JunoSourceAppInfo(versionName = "7.5.4", versionCode = 754),
        ),
        profile = JunoProfileData(displayName = "Listener", onboardingCompleted = true),
        preferences = JunoPreferencesData(
            darkMode = "DARK",
            dynamicTheme = true,
            pureBlack = false,
            liquidGlassEnabled = true,
            audioQuality = "HIGH",
        ),
        playlists = listOf(
            JunoPlaylistRecord(
                id = "pl-1",
                name = "Night Drive",
                description = "Late night synth",
                artworkAssetPath = "assets/pl-1.png",
                tracks = listOf(
                    JunoPlaylistTrackRef(trackId = "yt-1", position = 0),
                    JunoPlaylistTrackRef(trackId = "local-1", position = 1),
                ),
            ),
        ),
        likedTracks = listOf(
            JunoTrackRecord(id = "yt-1", title = "Midnight", artists = listOf("Artist A"), liked = true),
        ),
        libraryTracks = listOf(
            JunoTrackRecord(id = "yt-1", title = "Midnight", artists = listOf("Artist A"), liked = true),
            JunoTrackRecord(id = "local-1", title = "Local Track", isLocal = true, localPathHint = "/Music/local.flac", source = "local"),
        ),
        history = listOf(JunoHistoryEntry(trackId = "yt-1", playedAtEpochMs = 1_700_000_000_000L, playDurationMs = 180_000L)),
        equalizer = JunoEqualizerData(
            enabled = true,
            activePresetName = "Warm Bass",
            customPresets = listOf(
                JunoEqPresetRecord(name = "Warm Bass", bandGainsDb = listOf(3f, 2f, 0f, -1f, 1f)),
            ),
        ),
        assets = mapOf("assets/pl-1.png" to samplePngBytes()),
    )

    @Test
    fun `round trip export and import preserves all categories and verifies checksums`() {
        val out = ByteArrayOutputStream()
        JunoArchiveCodec.export(samplePayload(), out)

        val result = JunoArchiveCodec.readAndValidate(ByteArrayInputStream(out.toByteArray()))
        assertTrue(result is JunoArchiveReadResult.Success)
        val success = result as JunoArchiveReadResult.Success

        assertEquals("Listener", success.payload.profile.displayName)
        assertEquals(1, success.summary.playlistCount)
        assertEquals("Night Drive", success.payload.playlists.single().name)
        assertEquals(2, success.payload.playlists.single().tracks.size)
        assertEquals(1, success.summary.likedTrackCount)
        assertEquals(1, success.summary.localTrackCount)
        assertEquals("Warm Bass", success.payload.equalizer.activePresetName)
        assertTrue(success.payload.assets.containsKey("assets/pl-1.png"))
        assertTrue(success.summary.warnings.any { it.contains("Local audio files must be transferred separately") })
    }

    @Test
    fun `rejects zip path traversal entry`() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("../../etc/passwd"))
            zip.write("evil".toByteArray())
            zip.closeEntry()
        }

        val result = JunoArchiveCodec.readAndValidate(ByteArrayInputStream(out.toByteArray()))
        assertTrue(result is JunoArchiveReadResult.Failure)
        val failure = result as JunoArchiveReadResult.Failure
        assertTrue(failure.reason.contains("traversal", ignoreCase = true))
    }

    @Test
    fun `rejects tampered entry with checksum mismatch`() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            val manifest = JunoArchiveManifest(
                exportedAt = "2026-12-09T00:00:00Z",
                sourceApp = JunoSourceAppInfo(versionName = "7.5.4", versionCode = 754),
            )
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(JunoArchiveCodec.json.encodeToString(JunoArchiveManifest.serializer(), manifest).toByteArray())
            zip.closeEntry()

            val checksums = JunoChecksums(entries = mapOf("manifest.json" to "0000deadbeef"))
            zip.putNextEntry(ZipEntry("checksums.json"))
            zip.write(JunoArchiveCodec.json.encodeToString(JunoChecksums.serializer(), checksums).toByteArray())
            zip.closeEntry()
        }

        val result = JunoArchiveCodec.readAndValidate(ByteArrayInputStream(out.toByteArray()))
        assertTrue(result is JunoArchiveReadResult.Failure)
        assertTrue((result as JunoArchiveReadResult.Failure).reason.contains("checksum mismatch", ignoreCase = true))
    }

    @Test
    fun `rejects unsupported future schema version`() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            val manifest = JunoArchiveManifest(
                dataSchemaVersion = 999,
                exportedAt = "2026-12-09T00:00:00Z",
                sourceApp = JunoSourceAppInfo(versionName = "99.0.0", versionCode = 9900),
            )
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(JunoArchiveCodec.json.encodeToString(JunoArchiveManifest.serializer(), manifest).toByteArray())
            zip.closeEntry()
        }

        val result = JunoArchiveCodec.readAndValidate(ByteArrayInputStream(out.toByteArray()))
        assertTrue(result is JunoArchiveReadResult.Failure)
        assertTrue((result as JunoArchiveReadResult.Failure).reason.contains("newer than supported"))
    }

    @Test
    fun `tolerates unknown fields and migrates older v0 archive`() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            val legacyManifest = """
                {
                  "format": "juno-personal-archive",
                  "formatVersion": 1,
                  "dataSchemaVersion": 0,
                  "exportedAt": "2025-01-01T00:00:00Z",
                  "sourceApp": {"name": "JUNO", "versionName": "6.0.0", "versionCode": 600},
                  "futureUnknownFlag": true
                }
            """.trimIndent()
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(legacyManifest.toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()
        }

        val result = JunoArchiveCodec.readAndValidate(ByteArrayInputStream(out.toByteArray()))
        assertTrue(result is JunoArchiveReadResult.Success)
        val success = result as JunoArchiveReadResult.Success
        assertEquals(JUNO_DATA_SCHEMA_VERSION, success.payload.manifest.dataSchemaVersion)
    }

    @Test
    fun `rejects malformed json safely`() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write("{not-valid-json".toByteArray())
            zip.closeEntry()
        }

        val result = JunoArchiveCodec.readAndValidate(ByteArrayInputStream(out.toByteArray()))
        assertTrue(result is JunoArchiveReadResult.Failure)
        assertTrue((result as JunoArchiveReadResult.Failure).reason.contains("Malformed JSON"))
    }
}
