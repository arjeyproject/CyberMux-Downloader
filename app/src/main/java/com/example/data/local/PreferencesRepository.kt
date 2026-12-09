package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.CryptoManager
import com.example.domain.model.AppLanguage
import com.example.domain.model.ProxyType
import com.example.domain.model.ThemeMode
import com.example.domain.model.UpdateChannel
import com.example.domain.model.UserPreferences
import com.example.domain.model.VideoContainer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cyberMuxDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cybermux_preferences"
)

@Singleton
class PreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoManager: CryptoManager
) {
    private object Keys {
        val IS_APP_UNLOCKED = booleanPreferencesKey("is_app_unlocked")
        val GATE_CLICKED_AT = longPreferencesKey("gate_clicked_at")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val DOWNLOAD_SUBFOLDER = stringPreferencesKey("download_subfolder")
        val UPDATE_CHANNEL = stringPreferencesKey("update_channel")
        val AUTO_UPDATE_YTDLP = booleanPreferencesKey("auto_update_ytdlp")
        val YTDLP_VERSION = stringPreferencesKey("ytdlp_version")
        val FFMPEG_VERSION = stringPreferencesKey("ffmpeg_version")
        val USE_ARIA2C = booleanPreferencesKey("use_aria2c")
        val CONCURRENT_DOWNLOADS = intPreferencesKey("concurrent_downloads")
        val DEFAULT_VIDEO_CONTAINER = stringPreferencesKey("default_video_container")
        val EMBED_THUMBNAIL = booleanPreferencesKey("embed_thumbnail")
        val EMBED_METADATA = booleanPreferencesKey("embed_metadata")
        val EMBED_SUBTITLES = booleanPreferencesKey("embed_subtitles")
        val SPLIT_CHAPTERS = booleanPreferencesKey("split_chapters")
        val SPONSORBLOCK_ENABLED = booleanPreferencesKey("sponsorblock_enabled")
        val CUSTOM_CLI_ARGS = stringPreferencesKey("custom_cli_args")
        val PROXY_TYPE = stringPreferencesKey("proxy_type")
        val PROXY_HOST = stringPreferencesKey("proxy_host")
        val PROXY_PORT = intPreferencesKey("proxy_port")
        val PROXY_USERNAME = stringPreferencesKey("proxy_username")
        val PROXY_PASSWORD_ENC = stringPreferencesKey("proxy_password_enc")
        val COOKIES_ENC = stringPreferencesKey("cookies_netscape_enc")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
        val NSFW_BLUR_MASK = booleanPreferencesKey("nsfw_blur_mask")
        val BIOMETRIC_VAULT_LOCK = booleanPreferencesKey("biometric_vault_lock")
        val CLIPBOARD_AUTO_DETECT = booleanPreferencesKey("clipboard_auto_detect")
    }

    val preferencesFlow: Flow<UserPreferences> = context.cyberMuxDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            UserPreferences(
                isAppUnlocked = prefs[Keys.IS_APP_UNLOCKED] ?: false,
                gateClickedAt = prefs[Keys.GATE_CLICKED_AT] ?: 0L,
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.AMOLED,
                language = prefs[Keys.LANGUAGE]
                    ?.let { AppLanguage.fromTag(it) }
                    ?: AppLanguage.ENGLISH,
                downloadSubfolder = prefs[Keys.DOWNLOAD_SUBFOLDER] ?: "CyberMux",
                updateChannel = prefs[Keys.UPDATE_CHANNEL]
                    ?.let { runCatching { UpdateChannel.valueOf(it) }.getOrNull() }
                    ?: UpdateChannel.STABLE,
                autoUpdateYtDlp = prefs[Keys.AUTO_UPDATE_YTDLP] ?: true,
                ytDlpVersion = prefs[Keys.YTDLP_VERSION] ?: "",
                ffmpegVersion = prefs[Keys.FFMPEG_VERSION] ?: "",
                useAria2c = prefs[Keys.USE_ARIA2C] ?: true,
                concurrentDownloads = (prefs[Keys.CONCURRENT_DOWNLOADS] ?: 2).coerceIn(1, 5),
                defaultVideoContainer = prefs[Keys.DEFAULT_VIDEO_CONTAINER]
                    ?.let { runCatching { VideoContainer.valueOf(it) }.getOrNull() }
                    ?: VideoContainer.MP4,
                embedThumbnail = prefs[Keys.EMBED_THUMBNAIL] ?: true,
                embedMetadata = prefs[Keys.EMBED_METADATA] ?: true,
                embedSubtitles = prefs[Keys.EMBED_SUBTITLES] ?: false,
                splitChapters = prefs[Keys.SPLIT_CHAPTERS] ?: false,
                sponsorBlockEnabled = prefs[Keys.SPONSORBLOCK_ENABLED] ?: false,
                customCliArgs = prefs[Keys.CUSTOM_CLI_ARGS] ?: "",
                proxyType = prefs[Keys.PROXY_TYPE]
                    ?.let { runCatching { ProxyType.valueOf(it) }.getOrNull() }
                    ?: ProxyType.NONE,
                proxyHost = prefs[Keys.PROXY_HOST] ?: "",
                proxyPort = (prefs[Keys.PROXY_PORT] ?: 1080).coerceIn(1, 65535),
                proxyUsername = prefs[Keys.PROXY_USERNAME] ?: "",
                hasProxyPassword = !prefs[Keys.PROXY_PASSWORD_ENC].isNullOrBlank(),
                hasSavedCookies = !prefs[Keys.COOKIES_ENC].isNullOrBlank(),
                incognitoMode = prefs[Keys.INCOGNITO_MODE] ?: false,
                nsfwBlurMask = prefs[Keys.NSFW_BLUR_MASK] ?: false,
                biometricVaultLock = prefs[Keys.BIOMETRIC_VAULT_LOCK] ?: false,
                clipboardAutoDetect = prefs[Keys.CLIPBOARD_AUTO_DETECT] ?: true
            )
        }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun recordGateClicked(timestampMs: Long) {
        context.cyberMuxDataStore.edit { it[Keys.GATE_CLICKED_AT] = timestampMs }
    }

    suspend fun setAppUnlocked(unlocked: Boolean) {
        context.cyberMuxDataStore.edit { it[Keys.IS_APP_UNLOCKED] = unlocked }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.cyberMuxDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.cyberMuxDataStore.edit { it[Keys.LANGUAGE] = language.tag }
    }

    suspend fun setDownloadSubfolder(subfolder: String) {
        val sanitized = subfolder.replace(Regex("""[\\/:*?"<>|.]"""), "").trim().ifBlank { "CyberMux" }
        context.cyberMuxDataStore.edit { it[Keys.DOWNLOAD_SUBFOLDER] = sanitized }
    }

    suspend fun setUpdateChannel(channel: UpdateChannel) {
        context.cyberMuxDataStore.edit { it[Keys.UPDATE_CHANNEL] = channel.name }
    }

    suspend fun setAutoUpdateYtDlp(enabled: Boolean) {
        context.cyberMuxDataStore.edit { it[Keys.AUTO_UPDATE_YTDLP] = enabled }
    }

    suspend fun setEngineVersions(ytDlp: String, ffmpeg: String) {
        context.cyberMuxDataStore.edit { prefs ->
            if (ytDlp.isNotBlank()) prefs[Keys.YTDLP_VERSION] = ytDlp
            if (ffmpeg.isNotBlank()) prefs[Keys.FFMPEG_VERSION] = ffmpeg
        }
    }

    suspend fun setUseAria2c(enabled: Boolean) {
        context.cyberMuxDataStore.edit { it[Keys.USE_ARIA2C] = enabled }
    }

    suspend fun setConcurrentDownloads(limit: Int) {
        context.cyberMuxDataStore.edit { it[Keys.CONCURRENT_DOWNLOADS] = limit.coerceIn(1, 5) }
    }

    suspend fun setDefaultVideoContainer(container: VideoContainer) {
        context.cyberMuxDataStore.edit { it[Keys.DEFAULT_VIDEO_CONTAINER] = container.name }
    }

    suspend fun setPostProcessingOptions(
        embedThumbnail: Boolean,
        embedMetadata: Boolean,
        embedSubtitles: Boolean,
        splitChapters: Boolean,
        sponsorBlockEnabled: Boolean
    ) {
        context.cyberMuxDataStore.edit { prefs ->
            prefs[Keys.EMBED_THUMBNAIL] = embedThumbnail
            prefs[Keys.EMBED_METADATA] = embedMetadata
            prefs[Keys.EMBED_SUBTITLES] = embedSubtitles
            prefs[Keys.SPLIT_CHAPTERS] = splitChapters
            prefs[Keys.SPONSORBLOCK_ENABLED] = sponsorBlockEnabled
        }
    }

    suspend fun setCustomCliArgs(args: String) {
        context.cyberMuxDataStore.edit { it[Keys.CUSTOM_CLI_ARGS] = args.trim() }
    }

    suspend fun saveProxyConfig(
        type: ProxyType,
        host: String,
        port: Int,
        username: String,
        password: String?
    ) {
        context.cyberMuxDataStore.edit { prefs ->
            prefs[Keys.PROXY_TYPE] = type.name
            prefs[Keys.PROXY_HOST] = host.trim()
            prefs[Keys.PROXY_PORT] = port.coerceIn(1, 65535)
            prefs[Keys.PROXY_USERNAME] = username.trim()
            if (password != null) {
                if (password.isEmpty()) {
                    prefs.remove(Keys.PROXY_PASSWORD_ENC)
                } else {
                    prefs[Keys.PROXY_PASSWORD_ENC] = cryptoManager.encrypt(password)
                }
            }
        }
    }

    suspend fun getDecryptedProxyPassword(): String {
        val encrypted = context.cyberMuxDataStore.data.first()[Keys.PROXY_PASSWORD_ENC] ?: return ""
        return cryptoManager.decrypt(encrypted).orEmpty()
    }

    suspend fun saveEncryptedCookies(netscapeCookieText: String) {
        context.cyberMuxDataStore.edit { prefs ->
            if (netscapeCookieText.isBlank()) {
                prefs.remove(Keys.COOKIES_ENC)
            } else {
                prefs[Keys.COOKIES_ENC] = cryptoManager.encrypt(netscapeCookieText)
            }
        }
    }

    suspend fun getDecryptedCookies(): String? {
        val encrypted = context.cyberMuxDataStore.data.first()[Keys.COOKIES_ENC] ?: return null
        return cryptoManager.decrypt(encrypted)
    }

    suspend fun clearCookies() {
        context.cyberMuxDataStore.edit { it.remove(Keys.COOKIES_ENC) }
    }

    suspend fun setPrivacyOptions(
        incognitoMode: Boolean? = null,
        nsfwBlurMask: Boolean? = null,
        biometricVaultLock: Boolean? = null,
        clipboardAutoDetect: Boolean? = null
    ) {
        context.cyberMuxDataStore.edit { prefs ->
            incognitoMode?.let { prefs[Keys.INCOGNITO_MODE] = it }
            nsfwBlurMask?.let { prefs[Keys.NSFW_BLUR_MASK] = it }
            biometricVaultLock?.let { prefs[Keys.BIOMETRIC_VAULT_LOCK] = it }
            clipboardAutoDetect?.let { prefs[Keys.CLIPBOARD_AUTO_DETECT] = it }
        }
    }
}
