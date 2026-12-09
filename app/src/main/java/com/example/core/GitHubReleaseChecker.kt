package com.example.core

import com.example.BuildConfig
import com.example.domain.model.AppReleaseInfo
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class GitHubReleaseChecker @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun checkLatestRelease(): Result<AppReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(RELEASES_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "CyberMux-Android/${BuildConfig.VERSION_NAME}")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("GitHub API returned HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val obj = json.parseToJsonElement(body).jsonObject
                val tagName = obj["tag_name"]?.jsonPrimitive?.content.orEmpty()
                val htmlUrl = obj["html_url"]?.jsonPrimitive?.content
                    ?: RELEASES_FALLBACK_URL
                val notes = obj["body"]?.jsonPrimitive?.content.orEmpty()
                val isNewer = isRemoteVersionNewer(
                    current = BuildConfig.VERSION_NAME,
                    remote = tagName
                )
                AppReleaseInfo(
                    tagName = tagName.ifBlank { "v${BuildConfig.VERSION_NAME}" },
                    releaseUrl = htmlUrl,
                    notes = notes,
                    isNewer = isNewer
                )
            }
        }
    }

    internal fun isRemoteVersionNewer(current: String, remote: String): Boolean {
        val currentParts = current.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val remoteParts = remote.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(currentParts.size, remoteParts.size)
        for (i in 0 until maxLen) {
            val c = currentParts.getOrElse(i) { 0 }
            val r = remoteParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    companion object {
        private const val RELEASES_API_URL =
            "https://api.github.com/repos/arjeyproject/CyberMux-Downloader/releases/latest"
        const val RELEASES_FALLBACK_URL =
            "https://github.com/arjeyproject/CyberMux-Downloader/releases"
    }
}
