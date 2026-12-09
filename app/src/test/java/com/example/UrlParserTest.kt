package com.example

import com.example.core.UrlParser
import com.example.domain.model.PlatformType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlParserTest {

    @Test
    fun `extractFirstUrl extracts clean URL from noisy share text`() {
        val shared = "Check out this awesome video! https://youtu.be/dQw4w9WgXcQ?si=abc123. Watch now!"
        assertEquals("https://youtu.be/dQw4w9WgXcQ?si=abc123", UrlParser.extractFirstUrl(shared))
    }

    @Test
    fun `extractFirstUrl rejects unsafe javascript file and data schemes`() {
        assertNull(UrlParser.extractFirstUrl("javascript:alert(1)"))
        assertNull(UrlParser.extractFirstUrl("file:///etc/passwd"))
        assertNull(UrlParser.extractFirstUrl("data:text/html,<script>alert(1)</script>"))
        assertNull(UrlParser.extractFirstUrl("not a url at all"))
        assertNull(UrlParser.extractFirstUrl("   "))
    }

    @Test
    fun `detectPlatform recognizes all flagship platforms and preserves universal sites without filtering`() {
        assertEquals(PlatformType.YOUTUBE, UrlParser.detectPlatform("https://www.youtube.com/shorts/abc123"))
        assertEquals(PlatformType.INSTAGRAM, UrlParser.detectPlatform("https://www.instagram.com/reel/XYZ999/"))
        assertEquals(PlatformType.TIKTOK, UrlParser.detectPlatform("https://vm.tiktok.com/ZM8abc123/"))
        assertEquals(PlatformType.X_TWITTER, UrlParser.detectPlatform("https://x.com/cybermux/status/123456"))
        assertEquals(PlatformType.REDDIT, UrlParser.detectPlatform("https://www.reddit.com/r/androiddev/comments/abc"))
        assertEquals(PlatformType.FACEBOOK, UrlParser.detectPlatform("https://fb.watch/abc123/"))
        assertEquals(PlatformType.TWITCH, UrlParser.detectPlatform("https://clips.twitch.tv/FunClip"))
        assertEquals(PlatformType.VIMEO, UrlParser.detectPlatform("https://vimeo.com/123456789"))
        assertEquals(PlatformType.SOUNDCLOUD, UrlParser.detectPlatform("https://soundcloud.com/artist/track"))
        assertEquals(PlatformType.TELEGRAM, UrlParser.detectPlatform("https://t.me/cyber_mux/42"))
        assertEquals(PlatformType.PINTEREST, UrlParser.detectPlatform("https://pin.it/abc123"))

        // Universal yt-dlp domains (including arbitrary sites) must never be filtered out
        val customSite = "https://example-media-portal.org/watch/987654"
        assertTrue(UrlParser.isValidHttpUrl(customSite))
        assertEquals(PlatformType.UNIVERSAL, UrlParser.detectPlatform(customSite))
    }

    @Test
    fun `detectPlatform identifies direct video audio and streaming manifest links`() {
        assertTrue(UrlParser.isDirectMediaUrl("https://cdn.example.com/video/movie.mp4"))
        assertTrue(UrlParser.isDirectMediaUrl("https://live.example.com/stream/master.m3u8?token=xyz"))
        assertTrue(UrlParser.isDirectMediaUrl("https://cdn.example.com/dash/manifest.mpd"))
        assertTrue(UrlParser.isDirectMediaUrl("https://audio.example.com/song.mp3"))
        assertEquals(PlatformType.DIRECT_MEDIA, UrlParser.detectPlatform("https://cdn.example.com/clip.webm"))
    }

    @Test
    fun `isLikelyPlaylistUrl distinguishes playlists from radio mixes`() {
        assertTrue(UrlParser.isLikelyPlaylistUrl("https://www.youtube.com/playlist?list=PL123456789"))
        assertTrue(UrlParser.isLikelyPlaylistUrl("https://www.youtube.com/watch?v=abc&list=PL12345"))
        assertTrue(UrlParser.isLikelyPlaylistUrl("https://soundcloud.com/user/sets/chill-mix"))
        assertFalse(UrlParser.isLikelyPlaylistUrl("https://www.youtube.com/watch?v=abc&list=RDabc"))
        assertFalse(UrlParser.isLikelyPlaylistUrl("https://www.youtube.com/watch?v=abc"))
    }

    @Test
    fun `error classifiers accurately identify DRM and auth or age-gate errors`() {
        assertTrue(UrlParser.isDrmError("ERROR: [generic] This video is DRM protected (Widevine)"))
        assertFalse(UrlParser.isDrmError("ERROR: HTTP Error 404: Not Found"))

        assertTrue(UrlParser.isAuthOrAgeGateError("ERROR: Sign in to confirm your age. This video may be inappropriate"))
        assertTrue(UrlParser.isAuthOrAgeGateError("ERROR: Login required — use --cookies"))
        assertFalse(UrlParser.isAuthOrAgeGateError("ERROR: Connection timed out"))
    }

    @Test
    fun `sanitizeFileName removes illegal filesystem characters and prevents empty names`() {
        assertEquals("CyberMux_ 4K_Test_Video", UrlParser.sanitizeFileName("CyberMux: 4K/Test*Video"))
        assertEquals("cybermux_media", UrlParser.sanitizeFileName("...///:::"))
    }
}
