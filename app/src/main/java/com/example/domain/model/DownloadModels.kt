package com.example.domain.model

import kotlinx.serialization.Serializable

enum class DownloadStatus {
    QUEUED,
    FETCHING,
    DOWNLOADING,
    MERGING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED;

    val isActive: Boolean
        get() = this == QUEUED || this == FETCHING || this == DOWNLOADING || this == MERGING
}

enum class PlatformType(val displayName: String) {
    YOUTUBE("YouTube"),
    INSTAGRAM("Instagram"),
    TIKTOK("TikTok"),
    X_TWITTER("X / Twitter"),
    REDDIT("Reddit"),
    FACEBOOK("Facebook"),
    TWITCH("Twitch"),
    VIMEO("Vimeo"),
    SOUNDCLOUD("SoundCloud"),
    TELEGRAM("Telegram"),
    PINTEREST("Pinterest"),
    DIRECT_MEDIA("Direct Stream"),
    UNIVERSAL("Universal")
}

@Serializable
enum class DownloadPreset(
    val label: String,
    val isAudioOnly: Boolean,
    val maxHeight: Int?,
    val preferredAudioFormat: AudioFormat? = null
) {
    BEST_QUALITY("Best Quality", false, null),
    VIDEO_2160P("4K / 2160p", false, 2160),
    VIDEO_1440P("1440p QHD", false, 1440),
    VIDEO_1080P60("1080p60", false, 1080),
    VIDEO_720P("720p HD", false, 720),
    VIDEO_480P("480p SD", false, 480),
    VIDEO_360P("360p Compact", false, 360),
    AUDIO_MP3_320("MP3 320kbps", true, null, AudioFormat.MP3),
    AUDIO_M4A("M4A AAC", true, null, AudioFormat.M4A),
    AUDIO_OPUS("OPUS", true, null, AudioFormat.OPUS),
    AUDIO_FLAC("FLAC Lossless", true, null, AudioFormat.FLAC)
}

@Serializable
enum class VideoContainer(val extension: String) {
    MP4("mp4"),
    MKV("mkv"),
    WEBM("webm")
}

@Serializable
enum class AudioFormat(val extension: String, val bitrateLabel: String) {
    MP3("mp3", "320k"),
    M4A("m4a", "256k"),
    OPUS("opus", "160k"),
    FLAC("flac", "Lossless")
}

enum class ThemeMode {
    AMOLED,
    DARK,
    LIGHT,
    SYSTEM
}

enum class AppLanguage(val tag: String, val isRtl: Boolean) {
    ENGLISH("en", false),
    PERSIAN("fa", true);

    companion object {
        fun fromTag(tag: String): AppLanguage =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: ENGLISH
    }
}

enum class UpdateChannel {
    STABLE,
    NIGHTLY
}

enum class ProxyType(val scheme: String?) {
    NONE(null),
    HTTP("http"),
    SOCKS5("socks5")
}

data class MediaFormatOption(
    val formatId: String,
    val ext: String,
    val resolution: String,
    val height: Int?,
    val fps: Int?,
    val vcodec: String?,
    val acodec: String?,
    val fileSizeBytes: Long?,
    val bitrateKbps: Int?,
    val isAudioOnly: Boolean,
    val isVideoOnly: Boolean,
    val label: String
)

data class PlaylistEntry(
    val id: String,
    val url: String,
    val title: String,
    val durationSeconds: Long,
    val thumbnailUrl: String?,
    val uploader: String?,
    val isSelected: Boolean = true
)

data class MediaInfo(
    val url: String,
    val title: String,
    val uploader: String,
    val durationSeconds: Long,
    val thumbnailUrl: String?,
    val platform: PlatformType,
    val estimatedSizeBytes: Long?,
    val formats: List<MediaFormatOption>,
    val isPlaylist: Boolean = false,
    val playlistEntries: List<PlaylistEntry> = emptyList(),
    val isDirectLink: Boolean = false,
    val isAgeRestricted: Boolean = false
)

@Serializable
data class DownloadRequestConfig(
    val url: String,
    val title: String = "",
    val uploader: String = "",
    val thumbnailUrl: String? = null,
    val durationSeconds: Long = 0L,
    val preset: DownloadPreset = DownloadPreset.BEST_QUALITY,
    val customFormatId: String? = null,
    val videoContainer: VideoContainer = VideoContainer.MP4,
    val embedThumbnail: Boolean = true,
    val embedMetadata: Boolean = true,
    val embedSubtitles: Boolean = false,
    val splitChapters: Boolean = false,
    val sponsorBlockEnabled: Boolean = false,
    val useAria2c: Boolean = true,
    val customCliArgs: String = "",
    val saveToVault: Boolean = false,
    val isIncognito: Boolean = false,
    val isNsfwHint: Boolean = false
)

data class DownloadTask(
    val id: String,
    val url: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String?,
    val platform: PlatformType,
    val status: DownloadStatus,
    val progress: Float,
    val speedBytesPerSec: Long,
    val etaSeconds: Long,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val filePath: String?,
    val contentUri: String?,
    val mimeType: String?,
    val formatLabel: String,
    val errorMessage: String?,
    val isVault: Boolean,
    val isNsfwBlurred: Boolean,
    val queueOrder: Int,
    val createdAt: Long,
    val completedAt: Long?,
    val configJson: String
)

data class UserPreferences(
    val isAppUnlocked: Boolean = false,
    val gateClickedAt: Long = 0L,
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val downloadSubfolder: String = "CyberMux",
    val updateChannel: UpdateChannel = UpdateChannel.STABLE,
    val autoUpdateYtDlp: Boolean = true,
    val ytDlpVersion: String = "",
    val ffmpegVersion: String = "",
    val useAria2c: Boolean = true,
    val concurrentDownloads: Int = 2,
    val defaultVideoContainer: VideoContainer = VideoContainer.MP4,
    val embedThumbnail: Boolean = true,
    val embedMetadata: Boolean = true,
    val embedSubtitles: Boolean = false,
    val splitChapters: Boolean = false,
    val sponsorBlockEnabled: Boolean = false,
    val customCliArgs: String = "",
    val proxyType: ProxyType = ProxyType.NONE,
    val proxyHost: String = "",
    val proxyPort: Int = 1080,
    val proxyUsername: String = "",
    val hasProxyPassword: Boolean = false,
    val hasSavedCookies: Boolean = false,
    val incognitoMode: Boolean = false,
    val nsfwBlurMask: Boolean = false,
    val biometricVaultLock: Boolean = false,
    val clipboardAutoDetect: Boolean = true
)

sealed class EngineUpdateStatus {
    data object Idle : EngineUpdateStatus()
    data object Checking : EngineUpdateStatus()
    data class UpToDate(val version: String) : EngineUpdateStatus()
    data class Updated(val version: String) : EngineUpdateStatus()
    data class Error(val message: String) : EngineUpdateStatus()
}

data class AppReleaseInfo(
    val tagName: String,
    val releaseUrl: String,
    val notes: String,
    val isNewer: Boolean
)
