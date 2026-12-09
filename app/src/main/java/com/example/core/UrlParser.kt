package com.example.core

import com.example.domain.model.PlatformType
import java.net.URI
import java.util.Locale

object UrlParser {

    private val urlRegex = Regex(
        pattern = """https?://[^\s<>"'`{}\[\]|\\^]+""",
        option = RegexOption.IGNORE_CASE
    )

    private val directMediaExtensions = setOf(
        "mp4", "m3u8", "mpd", "webm", "mp3", "m4a", "opus", "flac", "mkv", "mov", "ogg", "wav", "aac"
    )

    private val drmIndicators = listOf(
        "drm",
        "widevine",
        "playready",
        "fairplay",
        "this video is drm protected",
        "encrypted media",
        "unsupported drm"
    )

    private val ageOrAuthIndicators = listOf(
        "sign in to confirm your age",
        "age-restricted",
        "login required",
        "cookies",
        "private video",
        "members-only"
    )

    private fun hostMatches(host: String, vararg domains: String): Boolean =
        domains.any { domain -> host == domain || host.endsWith(".$domain") }

    /**
     * Extracts the first valid HTTP/HTTPS URL from arbitrary shared or clipboard text.
     * Strips trailing sentence punctuation and rejects unsafe schemes.
     */
    fun extractFirstUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val match = urlRegex.find(rawText.trim()) ?: return null
        val cleaned = match.value.trimEnd('.', ',', ';', ')', ']', '!', '?')
        return if (isValidHttpUrl(cleaned)) cleaned else null
    }

    /**
     * Validates that a URL uses http/https with a non-blank host and no control characters.
     */
    fun isValidHttpUrl(candidate: String?): Boolean {
        if (candidate.isNullOrBlank()) return false
        if (candidate.any { it.isISOControl() || it.isWhitespace() }) return false
        return try {
            val uri = URI(candidate.trim())
            val scheme = uri.scheme?.lowercase(Locale.US)
            val host = uri.host
            (scheme == "http" || scheme == "https") && !host.isNullOrBlank() && host.contains('.')
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Detects the platform for UI badges using strict domain-boundary matching without ever
     * blocking or filtering any yt-dlp domain.
     */
    fun detectPlatform(url: String): PlatformType {
        if (isDirectMediaUrl(url)) return PlatformType.DIRECT_MEDIA
        val host = runCatching { URI(url).host?.lowercase(Locale.US) }.getOrNull().orEmpty()
        return when {
            hostMatches(host, "youtube.com", "youtu.be", "youtube-nocookie.com") -> PlatformType.YOUTUBE
            hostMatches(host, "instagram.com", "instagr.am") -> PlatformType.INSTAGRAM
            hostMatches(host, "tiktok.com") -> PlatformType.TIKTOK
            hostMatches(host, "x.com", "twitter.com", "t.co") -> PlatformType.X_TWITTER
            hostMatches(host, "reddit.com", "redd.it") -> PlatformType.REDDIT
            hostMatches(host, "facebook.com", "fb.watch", "fb.com") -> PlatformType.FACEBOOK
            hostMatches(host, "twitch.tv") -> PlatformType.TWITCH
            hostMatches(host, "vimeo.com") -> PlatformType.VIMEO
            hostMatches(host, "soundcloud.com", "snd.sc") -> PlatformType.SOUNDCLOUD
            hostMatches(host, "t.me", "telegram.me", "telegram.org") -> PlatformType.TELEGRAM
            hostMatches(host, "pinterest.com", "pin.it") -> PlatformType.PINTEREST
            else -> PlatformType.UNIVERSAL
        }
    }

    fun isDirectMediaUrl(url: String): Boolean {
        val path = runCatching { URI(url).path?.lowercase(Locale.US) }.getOrNull().orEmpty()
        val ext = path.substringAfterLast('.', missingDelimiterValue = "")
        return ext in directMediaExtensions
    }

    fun isLikelyPlaylistUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.US)
        return (lower.contains("youtube.com/playlist") ||
            (lower.contains("list=") && !lower.contains("list=rd"))) ||
            lower.contains("/sets/")
    }

    fun isDrmError(errorOutput: String?): Boolean {
        if (errorOutput.isNullOrBlank()) return false
        val lower = errorOutput.lowercase(Locale.US)
        return drmIndicators.any { lower.contains(it) }
    }

    fun isAuthOrAgeGateError(errorOutput: String?): Boolean {
        if (errorOutput.isNullOrBlank()) return false
        val lower = errorOutput.lowercase(Locale.US)
        return ageOrAuthIndicators.any { lower.contains(it) }
    }

    fun sanitizeFileName(rawTitle: String, fallback: String = "cybermux_media"): String {
        val cleaned = rawTitle
            .replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), "_")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('.')
            .take(100)
        return if (cleaned.trim('_', '.', ' ').isBlank()) fallback else cleaned
    }
}
