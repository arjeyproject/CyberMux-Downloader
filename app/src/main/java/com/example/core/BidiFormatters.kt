package com.example.core

import com.example.domain.model.AppLanguage
import java.util.Locale

/**
 * Bidirectional (LTR/RTL) formatting utilities ensuring technical metrics (download speed,
 * resolution, bitrate, ETA, URLs, and handles) remain crisp LTR inside Persian RTL strings
 * and Android system notifications.
 */
object BidiFormatters {

    private const val LRI = '\u2066' // Left-to-Right Isolate
    private const val PDI = '\u2069' // Pop Directional Isolate

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    /**
     * Wraps a technical metric or handle in Unicode LTR Isolate markers so bidirectional
     * rendering inside Persian RTL sentences never flips units or punctuation.
     */
    fun wrapLtrIsolate(technicalText: String): String = "$LRI$technicalText$PDI"

    fun formatSpeedLtr(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return wrapLtrIsolate("0 B/s")
        return wrapLtrIsolate("${YoutubeDlManager.formatBytes(bytesPerSec)}/s")
    }

    fun formatEtaLtr(etaSeconds: Long): String {
        val safe = etaSeconds.coerceAtLeast(0L)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        val formatted = if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
        return wrapLtrIsolate(formatted)
    }

    /**
     * Converts ASCII digits to Persian digits for prose/narrative counts when Persian is active.
     * Technical telemetry metrics should use [wrapLtrIsolate] with Latin digits instead.
     */
    fun localizeNarrativeDigits(text: String, language: AppLanguage): String {
        if (language != AppLanguage.PERSIAN) return text
        val builder = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') {
                builder.append(persianDigits[ch - '0'])
            } else {
                builder.append(ch)
            }
        }
        return builder.toString()
    }
}
