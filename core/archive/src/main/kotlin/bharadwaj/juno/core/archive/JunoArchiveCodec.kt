package bharadwaj.juno.core.archive

import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Versioned, security-hardened codec for `.juno` Personal Archive files.
 *
 * Security invariants enforced on import:
 * - Rejects ZIP path traversal (`..`, leading `/`, backslashes, null bytes)
 * - Enforces entry count limit ([MAX_ENTRIES])
 * - Enforces per-entry ([MAX_ENTRY_BYTES]) and total ([MAX_TOTAL_BYTES]) decompressed limits
 * - Validates image asset headers (PNG, JPEG, WebP) and caps asset size ([MAX_ASSET_BYTES])
 * - Verifies SHA-256 checksums against `checksums.json` when present
 */
object JunoArchiveCodec {

    const val MAX_ENTRIES = 500
    const val MAX_ENTRY_BYTES = 16L * 1024L * 1024L // 16 MiB
    const val MAX_TOTAL_BYTES = 64L * 1024L * 1024L // 64 MiB
    const val MAX_ASSET_BYTES = 2 * 1024 * 1024 // 2 MiB

    internal val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun export(payload: JunoArchivePayload, output: OutputStream) {
        val entries = linkedMapOf<String, ByteArray>()

        entries["manifest.json"] = json.encodeToString(payload.manifest).toByteArray(StandardCharsets.UTF_8)
        entries["data/profile.json"] = json.encodeToString(payload.profile).toByteArray(StandardCharsets.UTF_8)
        entries["data/preferences.json"] = json.encodeToString(payload.preferences).toByteArray(StandardCharsets.UTF_8)
        entries["data/playlists.json"] = json.encodeToString(payload.playlists).toByteArray(StandardCharsets.UTF_8)
        entries["data/liked_tracks.json"] = json.encodeToString(payload.likedTracks).toByteArray(StandardCharsets.UTF_8)
        entries["data/library.json"] = json.encodeToString(payload.libraryTracks).toByteArray(StandardCharsets.UTF_8)
        entries["data/history.json"] = json.encodeToString(payload.history).toByteArray(StandardCharsets.UTF_8)
        entries["data/equalizer.json"] = json.encodeToString(payload.equalizer).toByteArray(StandardCharsets.UTF_8)

        payload.assets.forEach { (relativePath, bytes) ->
            val normalized = validateAssetEntryName(relativePath)
            require(bytes.size <= MAX_ASSET_BYTES) {
                "Asset '$normalized' exceeds max size ($MAX_ASSET_BYTES bytes)"
            }
            require(isValidImageBytes(bytes)) {
                "Asset '$normalized' is not a valid PNG, JPEG, or WebP image"
            }
            entries[normalized] = bytes
        }

        val checksums = JunoChecksums(
            algorithm = "SHA-256",
            entries = entries.mapValues { (_, bytes) -> sha256Hex(bytes) },
        )
        entries["checksums.json"] = json.encodeToString(checksums).toByteArray(StandardCharsets.UTF_8)

        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, bytes) ->
                val entry = ZipEntry(name)
                zip.putNextEntry(entry)
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }

    fun readAndValidate(input: InputStream): JunoArchiveReadResult {
        return try {
            val rawEntries = readZipSafely(input)
            val manifestBytes = rawEntries["manifest.json"]
                ?: return JunoArchiveReadResult.Failure("Missing manifest.json in .juno archive")

            val manifest = json.decodeFromString<JunoArchiveManifest>(
                manifestBytes.toString(StandardCharsets.UTF_8),
            )

            if (manifest.format != JUNO_ARCHIVE_FORMAT) {
                return JunoArchiveReadResult.Failure(
                    "Unsupported archive format '${manifest.format}' (expected '$JUNO_ARCHIVE_FORMAT')",
                )
            }
            if (manifest.formatVersion > JUNO_ARCHIVE_FORMAT_VERSION) {
                return JunoArchiveReadResult.Failure(
                    "Archive format v${manifest.formatVersion} is newer than supported v$JUNO_ARCHIVE_FORMAT_VERSION. Please update JUNO.",
                )
            }
            if (manifest.dataSchemaVersion > JUNO_DATA_SCHEMA_VERSION) {
                return JunoArchiveReadResult.Failure(
                    "Archive data schema v${manifest.dataSchemaVersion} is newer than supported v$JUNO_DATA_SCHEMA_VERSION. Please update JUNO.",
                )
            }

            // Verify SHA-256 checksums if present
            val warnings = mutableListOf<String>()
            val checksumBytes = rawEntries["checksums.json"]
            if (checksumBytes != null) {
                val checksums = json.decodeFromString<JunoChecksums>(
                    checksumBytes.toString(StandardCharsets.UTF_8),
                )
                for ((entryName, expectedHash) in checksums.entries) {
                    val actualBytes = rawEntries[entryName]
                        ?: return JunoArchiveReadResult.Failure("Archive integrity check failed: missing '$entryName'")
                    val actualHash = sha256Hex(actualBytes)
                    if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                        return JunoArchiveReadResult.Failure("Archive integrity check failed: checksum mismatch for '$entryName'")
                    }
                }
            } else {
                warnings += "Archive does not contain checksums.json; integrity verification skipped."
            }

            val profile = decodeOptional(rawEntries["data/profile.json"]) { JunoProfileData() }
            val preferences = decodeOptional(rawEntries["data/preferences.json"]) { JunoPreferencesData() }
            val playlists = decodeOptional<List<JunoPlaylistRecord>>(rawEntries["data/playlists.json"]) { emptyList() }
            val likedTracks = decodeOptional<List<JunoTrackRecord>>(rawEntries["data/liked_tracks.json"]) { emptyList() }
            val libraryTracks = decodeOptional<List<JunoTrackRecord>>(rawEntries["data/library.json"]) { emptyList() }
            val history = decodeOptional<List<JunoHistoryEntry>>(rawEntries["data/history.json"]) { emptyList() }
            val equalizer = decodeOptional(rawEntries["data/equalizer.json"]) { JunoEqualizerData() }

            val assets = linkedMapOf<String, ByteArray>()
            rawEntries.forEach { (name, bytes) ->
                if (name.startsWith("assets/")) {
                    if (bytes.size <= MAX_ASSET_BYTES && isValidImageBytes(bytes)) {
                        assets[name] = bytes
                    } else {
                        warnings += "Skipped invalid or oversized image asset '$name'."
                    }
                }
            }

            val rawPayload = JunoArchivePayload(
                manifest = manifest,
                profile = profile,
                preferences = preferences,
                playlists = playlists,
                likedTracks = likedTracks,
                libraryTracks = libraryTracks,
                history = history,
                equalizer = equalizer,
                assets = assets,
            )

            val migratedPayload = JunoArchiveMigration.migrateToCurrent(rawPayload)
            val localCount = (migratedPayload.likedTracks + migratedPayload.libraryTracks)
                .distinctBy { it.id }
                .count { it.isLocal }
            if (localCount > 0) {
                warnings += "$localCount local audio file references found. Local audio files must be transferred separately."
            }

            val summary = JunoArchiveSummary(
                manifest = migratedPayload.manifest,
                playlistCount = migratedPayload.playlists.size,
                likedTrackCount = migratedPayload.likedTracks.size,
                libraryTrackCount = migratedPayload.libraryTracks.size,
                historyCount = migratedPayload.history.size,
                eqPresetCount = migratedPayload.equalizer.customPresets.size,
                localTrackCount = localCount,
                warnings = warnings,
            )

            JunoArchiveReadResult.Success(migratedPayload, summary)
        } catch (e: SerializationException) {
            JunoArchiveReadResult.Failure("Malformed JSON in .juno archive: ${e.message}", e)
        } catch (e: IllegalArgumentException) {
            JunoArchiveReadResult.Failure(e.message ?: "Invalid .juno archive", e)
        } catch (e: Exception) {
            JunoArchiveReadResult.Failure("Failed to read .juno archive: ${e.message}", e)
        }
    }

    private inline fun <reified T> decodeOptional(bytes: ByteArray?, default: () -> T): T {
        if (bytes == null) return default()
        return json.decodeFromString(bytes.toString(StandardCharsets.UTF_8))
    }

    private fun readZipSafely(input: InputStream): Map<String, ByteArray> {
        val result = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L
        var entryCount = 0

        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entryCount++
                require(entryCount <= MAX_ENTRIES) {
                    "Archive exceeds maximum entry count ($MAX_ENTRIES)"
                }
                val safeName = sanitizeEntryName(entry.name)
                if (!entry.isDirectory) {
                    val buffer = ByteArray(8192)
                    val out = ByteArrayOutputStream()
                    var entryBytes = 0L
                    while (true) {
                        val read = zip.read(buffer)
                        if (read < 0) break
                        entryBytes += read
                        totalBytes += read
                        require(entryBytes <= MAX_ENTRY_BYTES) {
                            "Archive entry '$safeName' exceeds max size ($MAX_ENTRY_BYTES bytes)"
                        }
                        require(totalBytes <= MAX_TOTAL_BYTES) {
                            "Archive total decompressed size exceeds limit ($MAX_TOTAL_BYTES bytes)"
                        }
                        out.write(buffer, 0, read)
                    }
                    result[safeName] = out.toByteArray()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return result
    }

    internal fun sanitizeEntryName(name: String): String {
        require(name.isNotBlank()) { "Archive contains empty entry name" }
        require(!name.contains('\u0000')) { "Archive entry contains null byte" }
        require(!name.startsWith("/") && !name.startsWith("\\")) {
            "Unsafe absolute archive path: '$name'"
        }
        require(!name.contains('\\')) { "Unsafe backslash in archive path: '$name'" }
        val segments = name.split('/')
        require(segments.none { it == ".." || it == "." }) {
            "Unsafe path traversal in archive entry: '$name'"
        }
        return name
    }

    private fun validateAssetEntryName(name: String): String {
        val normalized = if (name.startsWith("assets/")) name else "assets/$name"
        return sanitizeEntryName(normalized)
    }

    internal fun isValidImageBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val isJpeg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        val isWebP = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        return isPng || isJpeg || isWebP
    }

    internal fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}

/**
 * Version-aware schema migration pipeline for `.juno` archives.
 * Keeps `.juno` compatibility decoupled from internal Room database versions.
 */
object JunoArchiveMigration {
    fun migrateToCurrent(payload: JunoArchivePayload): JunoArchivePayload {
        val version = payload.manifest.dataSchemaVersion
        if (version >= JUNO_DATA_SCHEMA_VERSION) return payload

        // Normalize legacy/v0 fields into v1 schema conventions
        val normalizedPlaylists = payload.playlists.map { playlist ->
            playlist.copy(
                tracks = playlist.tracks.sortedBy { it.position },
            )
        }
        return payload.copy(
            manifest = payload.manifest.copy(dataSchemaVersion = JUNO_DATA_SCHEMA_VERSION),
            playlists = normalizedPlaylists,
        )
    }
}
