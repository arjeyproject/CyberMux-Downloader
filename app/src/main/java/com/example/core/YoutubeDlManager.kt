package com.example.core

import android.content.Context
import android.util.Log
import com.example.data.local.PreferencesRepository
import com.example.domain.model.AudioFormat
import com.example.domain.model.DownloadPreset
import com.example.domain.model.DownloadRequestConfig
import com.example.domain.model.EngineUpdateStatus
import com.example.domain.model.MediaFormatOption
import com.example.domain.model.MediaInfo
import com.example.domain.model.PlaylistEntry
import com.example.domain.model.UpdateChannel
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.URI
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

data class DownloadProgressUpdate(
    val progressPercent: Float,
    val speedBytesPerSec: Long,
    val etaSeconds: Long,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val isMerging: Boolean,
    val rawLine: String
)

sealed class MediaExtractionException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class InvalidUrl(message: String = "Invalid media URL") : MediaExtractionException(message)
    class DrmProtected(message: String = "DRM-protected streams are not supported") : MediaExtractionException(message)
    class AuthRequired(message: String = "Login or cookies required for this link") : MediaExtractionException(message)
    class ExtractionFailed(message: String, cause: Throwable? = null) : MediaExtractionException(message, cause)
}

@Singleton
class YoutubeDlManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val cookieManager: CyberMuxCookieManager,
    private val mediaStoreExporter: MediaStoreExporter,
    private val okHttpClient: OkHttpClient
) {
    private val initMutex = Mutex()
    @Volatile
    private var isInitialized = false
    @Volatile
    private var isFfmpegAvailable = false
    @Volatile
    private var isAria2cAvailable = false

    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun ensureInitialized(): Boolean = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext true
        initMutex.withLock {
            if (isInitialized) return@withLock true
            try {
                YoutubeDL.getInstance().init(context)
                isFfmpegAvailable = runCatching {
                    FFmpeg.getInstance().init(context)
                    true
                }.getOrDefault(false)
                isAria2cAvailable = runCatching {
                    Aria2c.getInstance().init(context)
                    true
                }.getOrDefault(false)
                isInitialized = true

                val ytVersion = runCatching { YoutubeDL.getInstance().version(context).orEmpty() }.getOrDefault("")
                val ffVersion = if (isFfmpegAvailable) "FFmpeg Bundled" else "Unavailable"
                preferencesRepository.setEngineVersions(ytVersion, ffVersion)
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize youtubedl-android runtime", e)
                false
            }
        }
    }

    suspend fun getYtDlpVersion(): String = withContext(Dispatchers.IO) {
        ensureInitialized()
        runCatching { YoutubeDL.getInstance().version(context) }.getOrNull().orEmpty().ifBlank { "Unknown" }
    }

    fun isFfmpegReady(): Boolean = isFfmpegAvailable
    fun isAria2cReady(): Boolean = isAria2cAvailable

    suspend fun updateYtDlp(channel: UpdateChannel): EngineUpdateStatus = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) {
            return@withContext EngineUpdateStatus.Error("Engine initialization failed")
        }
        try {
            val ytChannel = when (channel) {
                UpdateChannel.STABLE -> YoutubeDL.UpdateChannel.STABLE
                UpdateChannel.NIGHTLY -> YoutubeDL.UpdateChannel.NIGHTLY
            }
            val status = YoutubeDL.getInstance().updateYoutubeDL(context, ytChannel)
            val updatedVersion = getYtDlpVersion()
            preferencesRepository.setEngineVersions(updatedVersion, if (isFfmpegAvailable) "FFmpeg Bundled" else "")
            when (status) {
                YoutubeDL.UpdateStatus.DONE -> EngineUpdateStatus.Updated(updatedVersion)
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> EngineUpdateStatus.UpToDate(updatedVersion)
                null -> EngineUpdateStatus.Error("Update returned empty status")
            }
        } catch (e: Exception) {
            Log.e(TAG, "yt-dlp self-update failed", e)
            EngineUpdateStatus.Error(e.message ?: "Failed to update yt-dlp")
        }
    }

    suspend fun fetchMediaInfo(rawUrl: String): Result<MediaInfo> = withContext(Dispatchers.IO) {
        val url = UrlParser.extractFirstUrl(rawUrl)
            ?: return@withContext Result.failure(MediaExtractionException.InvalidUrl())

        val platform = UrlParser.detectPlatform(url)
        if (UrlParser.isDirectMediaUrl(url)) {
            return@withContext Result.success(probeDirectMediaUrl(url))
        }

        if (!ensureInitialized()) {
            return@withContext Result.failure(
                MediaExtractionException.ExtractionFailed("Media engine could not be initialized")
            )
        }

        val prefs = preferencesRepository.getSnapshot()
        val proxyUri = resolveProxyUri(prefs)

        try {
            cookieManager.withEphemeralCookieFile { cookieFile ->
                if (UrlParser.isLikelyPlaylistUrl(url)) {
                    val playlistInfo = fetchPlaylistMetadata(url, proxyUri, cookieFile)
                    if (playlistInfo != null && playlistInfo.playlistEntries.size > 1) {
                        return@withEphemeralCookieFile Result.success(playlistInfo)
                    }
                }

                val request = YoutubeDLRequest(url).apply {
                    addOption("--no-playlist")
                    addOption("--no-warnings")
                    addOption("--skip-download")
                    if (!proxyUri.isNullOrBlank()) addOption("--proxy", proxyUri)
                    if (cookieFile != null) addOption("--cookies", cookieFile.absolutePath)
                }

                val info = YoutubeDL.getInstance().getInfo(request)
                val mappedFormats = info.formats.orEmpty()
                    .mapNotNull { fmt ->
                        val fId = fmt.formatId ?: return@mapNotNull null
                        val vcodec = fmt.vcodec?.takeUnless { it == "none" }
                        val acodec = fmt.acodec?.takeUnless { it == "none" }
                        val isAudioOnly = vcodec == null && acodec != null
                        val isVideoOnly = vcodec != null && acodec == null
                        val height = fmt.height.takeIf { it > 0 }
                        val fps = fmt.fps.takeIf { it > 0 }
                        val size = fmt.fileSize.takeIf { it > 0L }
                            ?: fmt.fileSizeApproximate.takeIf { it > 0L }
                        val bitrate = fmt.tbr.takeIf { it > 0 }?.toInt()
                        val resLabel = when {
                            isAudioOnly -> "${fmt.ext?.uppercase(Locale.US) ?: "AUDIO"} ${bitrate ?: 128}kbps"
                            height != null && fps != null && fps >= 50 -> "${height}p${fps}"
                            height != null -> "${height}p"
                            !fmt.formatNote.isNullOrBlank() -> fmt.formatNote.orEmpty()
                            else -> fmt.ext?.uppercase(Locale.US) ?: "Stream"
                        }
                        MediaFormatOption(
                            formatId = fId,
                            ext = fmt.ext ?: "mp4",
                            resolution = resLabel,
                            height = height,
                            fps = fps,
                            vcodec = vcodec,
                            acodec = acodec,
                            fileSizeBytes = size,
                            bitrateKbps = bitrate,
                            isAudioOnly = isAudioOnly,
                            isVideoOnly = isVideoOnly,
                            label = buildFormatDisplayLabel(resLabel, fmt.ext, size, isAudioOnly, isVideoOnly)
                        )
                    }
                    .sortedWith(
                        compareByDescending<MediaFormatOption> { !it.isAudioOnly }
                            .thenByDescending { it.height ?: 0 }
                            .thenByDescending { it.fps ?: 0 }
                            .thenByDescending { it.bitrateKbps ?: 0 }
                    )

                val estimatedSize = info.fileSize.takeIf { it > 0L }
                    ?: info.fileSizeApproximate.takeIf { it > 0L }
                    ?: mappedFormats.firstOrNull { !it.isAudioOnly }?.fileSizeBytes

                Result.success(
                    MediaInfo(
                        url = info.webpageUrl?.takeIf { it.isNotBlank() } ?: url,
                        title = info.title?.takeIf { it.isNotBlank() } ?: "Untitled Media",
                        uploader = info.uploader?.takeIf { it.isNotBlank() }
                            ?: platform.displayName,
                        durationSeconds = info.duration.toLong().coerceAtLeast(0L),
                        thumbnailUrl = info.thumbnail,
                        platform = platform,
                        estimatedSizeBytes = estimatedSize,
                        formats = mappedFormats,
                        isPlaylist = false,
                        isDirectLink = false,
                        isAgeRestricted = false
                    )
                )
            }
        } catch (e: YoutubeDLException) {
            val msg = e.message.orEmpty()
            val mapped = when {
                UrlParser.isDrmError(msg) -> MediaExtractionException.DrmProtected()
                UrlParser.isAuthOrAgeGateError(msg) -> MediaExtractionException.AuthRequired()
                else -> MediaExtractionException.ExtractionFailed(
                    msg.lineSequence().lastOrNull { it.isNotBlank() } ?: "Extraction failed",
                    e
                )
            }
            Result.failure(mapped)
        } catch (e: Exception) {
            Result.failure(MediaExtractionException.ExtractionFailed(e.message ?: "Unknown error", e))
        }
    }

    private fun fetchPlaylistMetadata(
        url: String,
        proxyUri: String?,
        cookieFile: File?
    ): MediaInfo? = runCatching {
        val request = YoutubeDLRequest(url).apply {
            addOption("--flat-playlist")
            addOption("-J")
            addOption("--no-warnings")
            if (!proxyUri.isNullOrBlank()) addOption("--proxy", proxyUri)
            if (cookieFile != null) addOption("--cookies", cookieFile.absolutePath)
        }
        val response = YoutubeDL.getInstance().execute(request)
        val root = jsonParser.parseToJsonElement(response.out).jsonObject
        val entriesJson = root["entries"]?.jsonArray ?: return@runCatching null
        if (entriesJson.isEmpty()) return@runCatching null

        val entries = entriesJson.mapIndexedNotNull { idx, elem ->
            val obj = elem.jsonObject
            val entryUrl = obj["url"]?.jsonPrimitive?.content
                ?: obj["webpage_url"]?.jsonPrimitive?.content
                ?: return@mapIndexedNotNull null
            val normalizedUrl = if (entryUrl.startsWith("http")) {
                entryUrl
            } else {
                "https://www.youtube.com/watch?v=$entryUrl"
            }
            PlaylistEntry(
                id = obj["id"]?.jsonPrimitive?.content ?: "item_$idx",
                url = normalizedUrl,
                title = obj["title"]?.jsonPrimitive?.content ?: "Item ${idx + 1}",
                durationSeconds = obj["duration"]?.jsonPrimitive?.longOrNull ?: 0L,
                thumbnailUrl = obj["thumbnails"]?.jsonArray?.lastOrNull()?.jsonObject
                    ?.get("url")?.jsonPrimitive?.content,
                uploader = obj["uploader"]?.jsonPrimitive?.content,
                isSelected = true
            )
        }

        if (entries.isEmpty()) return@runCatching null

        MediaInfo(
            url = url,
            title = root["title"]?.jsonPrimitive?.content ?: "Playlist (${entries.size} items)",
            uploader = root["uploader"]?.jsonPrimitive?.content ?: UrlParser.detectPlatform(url).displayName,
            durationSeconds = entries.sumOf { it.durationSeconds },
            thumbnailUrl = entries.firstOrNull()?.thumbnailUrl,
            platform = UrlParser.detectPlatform(url),
            estimatedSizeBytes = null,
            formats = emptyList(),
            isPlaylist = true,
            playlistEntries = entries
        )
    }.getOrNull()

    private fun probeDirectMediaUrl(url: String): MediaInfo {
        val fileName = runCatching {
            URI(url).path.substringAfterLast('/').substringBefore('?').ifBlank { "direct_media" }
        }.getOrDefault("direct_media")
        val ext = fileName.substringAfterLast('.', "mp4").lowercase(Locale.US)
        val isAudio = ext in setOf("mp3", "m4a", "opus", "flac", "ogg", "wav", "aac")

        val contentLength = runCatching {
            val req = Request.Builder().url(url).head().build()
            okHttpClient.newCall(req).execute().use { resp ->
                resp.header("Content-Length")?.toLongOrNull()
            }
        }.getOrNull()

        return MediaInfo(
            url = url,
            title = fileName.substringBeforeLast('.').ifBlank { "Direct Media" },
            uploader = runCatching { URI(url).host.orEmpty() }.getOrDefault("Direct Link"),
            durationSeconds = 0L,
            thumbnailUrl = null,
            platform = UrlParser.detectPlatform(url),
            estimatedSizeBytes = contentLength,
            formats = listOf(
                MediaFormatOption(
                    formatId = "best",
                    ext = ext,
                    resolution = if (isAudio) ext.uppercase(Locale.US) else "Original",
                    height = null,
                    fps = null,
                    vcodec = if (isAudio) null else ext,
                    acodec = ext,
                    fileSizeBytes = contentLength,
                    bitrateKbps = null,
                    isAudioOnly = isAudio,
                    isVideoOnly = false,
                    label = buildFormatDisplayLabel(
                        if (isAudio) ext.uppercase(Locale.US) else "Direct Stream",
                        ext,
                        contentLength,
                        isAudio,
                        false
                    )
                )
            ),
            isDirectLink = true
        )
    }

    suspend fun executeDownload(
        taskId: String,
        config: DownloadRequestConfig,
        onProgress: (DownloadProgressUpdate) -> Unit
    ): Result<ExportedMediaResult> = withContext(Dispatchers.IO) {
        if (!UrlParser.isValidHttpUrl(config.url)) {
            return@withContext Result.failure(MediaExtractionException.InvalidUrl())
        }
        if (!ensureInitialized()) {
            return@withContext Result.failure(
                MediaExtractionException.ExtractionFailed("Media engine failed to initialize")
            )
        }

        val prefs = preferencesRepository.getSnapshot()
        val proxyUri = resolveProxyUri(prefs)
        val workspaceDir = mediaStoreExporter.getTempWorkspaceDir(taskId)
        val outputTemplate = File(workspaceDir, "%(title).80s [%(id)s].%(ext)s").absolutePath

        try {
            val exported = cookieManager.withEphemeralCookieFile { cookieFile ->
                val request = buildDownloadRequest(
                    config = config,
                    outputTemplate = outputTemplate,
                    proxyUri = proxyUri,
                    cookieFile = cookieFile
                )

                YoutubeDL.getInstance().execute(request, taskId) { progress, etaInSeconds, line ->
                    val parsed = parseProgressLine(
                        progress = progress,
                        etaInSeconds = etaInSeconds,
                        line = line.orEmpty()
                    )
                    onProgress(parsed)
                }

                val producedFile = findPrimaryOutputFile(workspaceDir)
                    ?: throw MediaExtractionException.ExtractionFailed("No output media file was produced")

                val displayTitle = config.title.ifBlank { producedFile.nameWithoutExtension }
                mediaStoreExporter.exportMediaFile(
                    sourceFile = producedFile,
                    displayTitle = displayTitle,
                    subfolder = prefs.downloadSubfolder,
                    saveToVault = config.saveToVault
                )
            }
            Result.success(exported)
        } catch (e: YoutubeDLException) {
            val msg = e.message.orEmpty()
            val mapped = when {
                UrlParser.isDrmError(msg) -> MediaExtractionException.DrmProtected()
                UrlParser.isAuthOrAgeGateError(msg) -> MediaExtractionException.AuthRequired()
                else -> MediaExtractionException.ExtractionFailed(
                    msg.lineSequence().lastOrNull { it.isNotBlank() } ?: "Download failed",
                    e
                )
            }
            Result.failure(mapped)
        } catch (e: Exception) {
            Result.failure(MediaExtractionException.ExtractionFailed(e.message ?: "Download failed", e))
        } finally {
            mediaStoreExporter.cleanupTempWorkspace(taskId)
        }
    }

    fun cancelProcess(taskId: String): Boolean {
        return runCatching { YoutubeDL.getInstance().destroyProcessById(taskId) }.getOrDefault(false)
    }

    private fun buildDownloadRequest(
        config: DownloadRequestConfig,
        outputTemplate: String,
        proxyUri: String?,
        cookieFile: File?
    ): YoutubeDLRequest {
        return YoutubeDLRequest(config.url).apply {
            addOption("-o", outputTemplate)
            addOption("--no-playlist")
            addOption("--no-mtime")
            addOption("--newline")
            addOption("--continue")

            // Format selection
            if (!config.customFormatId.isNullOrBlank()) {
                if (config.preset.isAudioOnly) {
                    addOption("-f", config.customFormatId)
                } else {
                    addOption("-f", "${config.customFormatId}+bestaudio/best")
                }
            } else {
                applyPresetFormat(this, config)
            }

            // Container / Audio extraction via FFmpeg
            if (config.preset.isAudioOnly) {
                val audioFmt = config.preset.preferredAudioFormat ?: AudioFormat.MP3
                addOption("-x")
                addOption("--audio-format", audioFmt.extension)
                if (audioFmt == AudioFormat.MP3) {
                    addOption("--audio-quality", "320K")
                } else {
                    addOption("--audio-quality", "0")
                }
            } else if (isFfmpegAvailable) {
                addOption("--merge-output-format", config.videoContainer.extension)
                addOption("--remux-video", config.videoContainer.extension)
            }

            // FFmpeg Post-Processing
            if (isFfmpegAvailable) {
                if (config.embedThumbnail) addOption("--embed-thumbnail")
                if (config.embedMetadata) addOption("--embed-metadata")
                if (config.embedSubtitles) {
                    addOption("--write-subs")
                    addOption("--write-auto-subs")
                    addOption("--sub-langs", "en.*,fa.*")
                    addOption("--embed-subs")
                }
                if (config.splitChapters) addOption("--split-chapters")
            }

            if (config.sponsorBlockEnabled) {
                addOption("--sponsorblock-remove", "default")
            }

            // Multi-connection acceleration via aria2c (skip for HLS/DASH manifests handled better natively)
            val isAdaptiveManifest = config.url.contains(".m3u8", ignoreCase = true) ||
                config.url.contains(".mpd", ignoreCase = true)
            if (config.useAria2c && isAria2cAvailable && !isAdaptiveManifest) {
                addOption("--downloader", "libaria2c.so")
                addOption("--downloader-args", "aria2c:-x 16 -s 16 -k 1M --summary-interval=1")
            }

            if (!proxyUri.isNullOrBlank()) {
                addOption("--proxy", proxyUri)
            }

            if (cookieFile != null) {
                addOption("--cookies", cookieFile.absolutePath)
            }

            // Power-user sanitized CLI arguments
            val sanitized = CliArgsSanitizer.parseAndSanitize(config.customCliArgs)
            sanitized.options.forEach { (flag, value) ->
                if (value != null) {
                    addOption(flag, value)
                } else {
                    addOption(flag)
                }
            }
        }
    }

    private fun applyPresetFormat(request: YoutubeDLRequest, config: DownloadRequestConfig) {
        val preset = config.preset
        val selector = when {
            preset.isAudioOnly -> "bestaudio/best"
            preset == DownloadPreset.BEST_QUALITY -> "bestvideo+bestaudio/best"
            preset == DownloadPreset.VIDEO_1080P60 ->
                "bestvideo[height<=1080][fps<=60]+bestaudio/best[height<=1080]/best"
            preset.maxHeight != null ->
                "bestvideo[height<=${preset.maxHeight}]+bestaudio/best[height<=${preset.maxHeight}]/best"
            else -> "bestvideo+bestaudio/best"
        }
        request.addOption("-f", selector)
    }

    private suspend fun resolveProxyUri(prefs: com.example.domain.model.UserPreferences): String? {
        val password = if (prefs.hasProxyPassword) {
            preferencesRepository.getDecryptedProxyPassword()
        } else {
            ""
        }
        return when (val result = ProxyConfigValidator.validateAndBuildUri(
            type = prefs.proxyType,
            host = prefs.proxyHost,
            port = prefs.proxyPort,
            username = prefs.proxyUsername,
            password = password
        )) {
            is ProxyConfigValidator.ValidationResult.Valid -> result.proxyUri
            is ProxyConfigValidator.ValidationResult.Invalid -> null
        }
    }

    private fun findPrimaryOutputFile(workspaceDir: File): File? {
        val ignoredExtensions = setOf("part", "ytdl", "aria2", "tmp", "jpg", "jpeg", "png", "webp", "vtt", "srt", "json")
        return workspaceDir.listFiles()
            ?.filter { it.isFile && it.length() > 0L && it.extension.lowercase(Locale.US) !in ignoredExtensions }
            ?.maxByOrNull { it.length() }
            ?: workspaceDir.listFiles()?.filter { it.isFile && it.length() > 0L }?.maxByOrNull { it.length() }
    }

    private fun buildFormatDisplayLabel(
        resolution: String,
        ext: String?,
        sizeBytes: Long?,
        isAudioOnly: Boolean,
        isVideoOnly: Boolean
    ): String {
        val parts = mutableListOf(resolution)
        if (!ext.isNullOrBlank()) parts.add(ext.uppercase(Locale.US))
        if (isAudioOnly) parts.add("Audio") else if (isVideoOnly) parts.add("+Auto Audio")
        if (sizeBytes != null && sizeBytes > 0L) parts.add(formatBytes(sizeBytes))
        return parts.joinToString(" • ")
    }

    companion object {
        private const val TAG = "YoutubeDlManager"

        private val speedRegex = Regex("""at\s+([\d.]+)\s*([KMG]?i?B)/s""", RegexOption.IGNORE_CASE)
        private val ariaSpeedRegex = Regex("""DL:([\d.]+)([KMG]?i?B)""", RegexOption.IGNORE_CASE)
        private val sizeRegex = Regex("""of\s+~?([\d.]+)\s*([KMG]?i?B)""", RegexOption.IGNORE_CASE)

        fun parseProgressLine(
            progress: Float,
            etaInSeconds: Long,
            line: String
        ): DownloadProgressUpdate {
            val isMerging = line.contains("[Merger]", ignoreCase = true) ||
                line.contains("[ExtractAudio]", ignoreCase = true) ||
                line.contains("[Fixup", ignoreCase = true) ||
                line.contains("[EmbedThumbnail]", ignoreCase = true)

            val speedMatch = speedRegex.find(line) ?: ariaSpeedRegex.find(line)
            val speedBytes = speedMatch?.let {
                parseHumanSizeToBytes(it.groupValues[1], it.groupValues[2])
            } ?: 0L

            val sizeMatch = sizeRegex.find(line)
            val totalBytes = sizeMatch?.let {
                parseHumanSizeToBytes(it.groupValues[1], it.groupValues[2])
            } ?: 0L

            val safeProgress = progress.coerceIn(0f, 100f)
            val downloadedBytes = if (totalBytes > 0L) {
                ((totalBytes * safeProgress) / 100f).toLong()
            } else {
                0L
            }

            return DownloadProgressUpdate(
                progressPercent = safeProgress,
                speedBytesPerSec = speedBytes,
                etaSeconds = etaInSeconds.coerceAtLeast(0L),
                totalBytes = totalBytes,
                downloadedBytes = downloadedBytes,
                isMerging = isMerging,
                rawLine = line
            )
        }

        fun parseHumanSizeToBytes(numberStr: String, unitStr: String): Long {
            val value = numberStr.toDoubleOrNull() ?: return 0L
            val multiplier = when (unitStr.uppercase(Locale.US)) {
                "B" -> 1.0
                "KB", "KIB" -> 1024.0
                "MB", "MIB" -> 1024.0 * 1024.0
                "GB", "GIB" -> 1024.0 * 1024.0 * 1024.0
                else -> 1.0
            }
            return (value * multiplier).toLong()
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "—"
            val kb = 1024.0
            val mb = kb * 1024.0
            val gb = mb * 1024.0
            return when {
                bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
                bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
                bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
                else -> "$bytes B"
            }
        }
    }
}
