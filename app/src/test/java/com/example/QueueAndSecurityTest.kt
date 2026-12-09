package com.example

import com.example.core.BidiFormatters
import com.example.core.CliArgsSanitizer
import com.example.core.ProxyConfigValidator
import com.example.core.YoutubeDlManager
import com.example.domain.QueueOrderManager
import com.example.domain.model.AppLanguage
import com.example.domain.model.DownloadStatus
import com.example.domain.model.DownloadTask
import com.example.domain.model.PlatformType
import com.example.domain.model.ProxyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueAndSecurityTest {

    private fun fakeTask(
        id: String,
        status: DownloadStatus,
        order: Int,
        progress: Float = 0f
    ) = DownloadTask(
        id = id,
        url = "https://example.com/$id",
        title = "Task $id",
        uploader = "CyberMux",
        thumbnailUrl = null,
        platform = PlatformType.YOUTUBE,
        status = status,
        progress = progress,
        speedBytesPerSec = 0L,
        etaSeconds = 0L,
        totalBytes = 0L,
        downloadedBytes = 0L,
        filePath = null,
        contentUri = null,
        mimeType = null,
        formatLabel = "1080p60",
        errorMessage = null,
        isVault = false,
        isNsfwBlurred = false,
        queueOrder = order,
        createdAt = order.toLong() * 1000L,
        completedAt = null,
        configJson = "{}"
    )

    @Test
    fun `QueueOrderManager reorders items safely within list bounds`() {
        val initial = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), QueueOrderManager.reorderTask(initial, "b", moveUp = true))
        assertEquals(listOf("a", "c", "b"), QueueOrderManager.reorderTask(initial, "b", moveUp = false))
        // Boundary no-ops
        assertEquals(initial, QueueOrderManager.reorderTask(initial, "a", moveUp = true))
        assertEquals(initial, QueueOrderManager.reorderTask(initial, "c", moveUp = false))
    }

    @Test
    fun `QueueOrderManager respects concurrency limits and queue priority`() {
        val tasks = listOf(
            fakeTask("running1", DownloadStatus.DOWNLOADING, order = 0, progress = 50f),
            fakeTask("queued2", DownloadStatus.QUEUED, order = 2),
            fakeTask("queued1", DownloadStatus.QUEUED, order = 1),
            fakeTask("queued3", DownloadStatus.QUEUED, order = 3),
            fakeTask("paused1", DownloadStatus.PAUSED, order = 0)
        )

        val dispatch = QueueOrderManager.selectNextTasksToDispatch(tasks, maxConcurrent = 3)
        assertEquals(listOf("queued1", "queued2"), dispatch.map { it.id })

        val aggregate = QueueOrderManager.computeAggregateProgress(
            listOf(
                fakeTask("t1", DownloadStatus.DOWNLOADING, 0, progress = 80f),
                fakeTask("t2", DownloadStatus.DOWNLOADING, 1, progress = 20f),
                fakeTask("t3", DownloadStatus.COMPLETED, 2, progress = 100f)
            )
        )
        assertEquals(50f, aggregate, 0.01f)
    }

    @Test
    fun `CliArgsSanitizer keeps safe power-user options and strips dangerous flags`() {
        val raw = """--limit-rate 5M --geo-bypass --user-agent "CyberMux/1.0" --exec "rm -rf /" -o /sdcard/evil.mp4"""
        val sanitized = CliArgsSanitizer.parseAndSanitize(raw)

        assertEquals(
            listOf(
                "--limit-rate" to "5M",
                "--geo-bypass" to null,
                "--user-agent" to "CyberMux/1.0"
            ),
            sanitized.options
        )
        assertTrue("--exec" in sanitized.skippedFlags)
        assertTrue("-o" in sanitized.skippedFlags)
    }

    @Test
    fun `ProxyConfigValidator validates hosts ports and URL-encodes credentials`() {
        val validSocks = ProxyConfigValidator.validateAndBuildUri(
            type = ProxyType.SOCKS5,
            host = "127.0.0.1",
            port = 1080,
            username = "cyber user",
            password = "p@ss:word"
        )
        assertTrue(validSocks is ProxyConfigValidator.ValidationResult.Valid)
        assertEquals(
            "socks5://cyber+user:p%40ss%3Aword@127.0.0.1:1080",
            (validSocks as ProxyConfigValidator.ValidationResult.Valid).proxyUri
        )

        val invalidPort = ProxyConfigValidator.validateAndBuildUri(
            type = ProxyType.HTTP,
            host = "proxy.example.com",
            port = 70000
        )
        assertTrue(invalidPort is ProxyConfigValidator.ValidationResult.Invalid)

        val invalidHost = ProxyConfigValidator.validateAndBuildUri(
            type = ProxyType.HTTP,
            host = "bad host;rm -rf",
            port = 8080
        )
        assertTrue(invalidHost is ProxyConfigValidator.ValidationResult.Invalid)
    }

    @Test
    fun `BidiFormatters wraps technical metrics in LTR isolates and converts Persian digits`() {
        val speed = BidiFormatters.formatSpeedLtr(12 * 1024L * 1024L)
        assertTrue(speed.startsWith('\u2066'))
        assertTrue(speed.endsWith('\u2069'))
        assertTrue(speed.contains("12.0 MB/s"))

        assertEquals("۱۲ مورد", BidiFormatters.localizeNarrativeDigits("12 مورد", AppLanguage.PERSIAN))
        assertEquals("12 items", BidiFormatters.localizeNarrativeDigits("12 items", AppLanguage.ENGLISH))
    }

    @Test
    fun `YoutubeDlManager parses progress speed size and FFmpeg merging status`() {
        val downloading = YoutubeDlManager.parseProgressLine(
            progress = 42.5f,
            etaInSeconds = 18L,
            line = "[download]  42.5% of  100.00MiB at   10.00MiB/s ETA 00:18"
        )
        assertEquals(42.5f, downloading.progressPercent, 0.01f)
        assertEquals(18L, downloading.etaSeconds)
        assertEquals(10L * 1024L * 1024L, downloading.speedBytesPerSec)
        assertEquals(100L * 1024L * 1024L, downloading.totalBytes)
        assertEquals(false, downloading.isMerging)

        val merging = YoutubeDlManager.parseProgressLine(
            progress = 100f,
            etaInSeconds = 0L,
            line = "[Merger] Merging formats into \"video.mp4\""
        )
        assertTrue(merging.isMerging)
    }
}
