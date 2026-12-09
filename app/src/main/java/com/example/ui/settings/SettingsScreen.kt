package com.example.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.domain.model.AppLanguage
import com.example.domain.model.EngineUpdateStatus
import com.example.domain.model.ProxyType
import com.example.domain.model.ThemeMode
import com.example.domain.model.UpdateChannel
import com.example.domain.model.VideoContainer
import com.example.ui.components.CyberGlassCard
import com.example.ui.components.CyberGradientButton
import com.example.ui.components.TechnicalMetricText
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CyberMuxThemeTokens
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessEmerald
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onShowSnackbar: (String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = uiState.preferences
    val context = LocalContext.current
    val extended = CyberMuxThemeTokens.colors
    val isPersian = prefs.language == AppLanguage.PERSIAN

    var showDirectoryDialog by remember { mutableStateOf(false) }
    var showProxyDialog by remember { mutableStateOf(false) }
    var showCliDialog by remember { mutableStateOf(false) }
    var showCookieWebView by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg -> onShowSnackbar(msg) }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .padding(bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = if (isPersian) "تنظیمات و اطلاعات سازنده" else "Settings & Creator Hub",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            // Pinned Highlighted Developer & Official Channels Card
            CyberMuxCreatorHubCard(
                isPersian = isPersian,
                ytDlpVersion = prefs.ytDlpVersion.ifBlank { "Bundled" },
                ffmpegVersion = prefs.ffmpegVersion.ifBlank { "Bundled" },
                isCheckingUpdate = uiState.isCheckingAppUpdate,
                onOpenYouTube = { openExternalUrl(context, SettingsViewModel.CYBERMUX_YOUTUBE_URL) },
                onOpenTelegram = { openExternalUrl(context, SettingsViewModel.CYBERMUX_TELEGRAM_URL) },
                onCheckAppUpdates = viewModel::checkForAppUpdates
            )

            // 1. General Settings (Language, Theme, Directory, Clipboard)
            SettingsSectionCard(
                title = if (isPersian) "عمومی و ظاهر" else "General & Appearance",
                icon = Icons.Rounded.Palette
            ) {
                // Language Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = CyberOrange, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isPersian) "زبان برنامه" else "App Language",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(AppLanguage.ENGLISH to "English", AppLanguage.PERSIAN to "فارسی").forEach { (lang, label) ->
                            val selected = prefs.language == lang
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setLanguage(lang) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberOrange,
                                    selectedLabelColor = Color.Black
                                ),
                                modifier = Modifier.testTag("settings_lang_${lang.tag}")
                            )
                        }
                    }
                }

                HorizontalDivider(color = extended.subtleDivider)

                // Theme Mode Switcher
                Text(
                    text = if (isPersian) "حالت نمایش (تم)" else "Theme Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = extended.mutedText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val modes = listOf(
                        ThemeMode.AMOLED to if (isPersian) "AMOLED مشکی" else "AMOLED Night",
                        ThemeMode.DARK to if (isPersian) "تاریک" else "Dark",
                        ThemeMode.LIGHT to if (isPersian) "روشن" else "Light",
                        ThemeMode.SYSTEM to if (isPersian) "سیستم" else "System"
                    )
                    modes.forEach { (mode, label) ->
                        val selected = prefs.themeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberOrange,
                                selectedLabelColor = Color.Black
                            ),
                            modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = extended.subtleDivider)

                // Download Directory
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDirectoryDialog = true }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isPersian) "پوشه ذخیره دانلودها" else "Default Download Directory",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            TechnicalMetricText(
                                text = "Movies|Music|Download/${prefs.downloadSubfolder}",
                                color = extended.mutedText
                            )
                        }
                    }
                    Text(
                        text = if (isPersian) "ویرایش" else "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyberOrange
                    )
                }

                SettingsSwitchRow(
                    title = if (isPersian) "تشخیص هوشمند کلیپ‌بورد" else "Smart Clipboard Detector",
                    subtitle = if (isPersian) "پیشنهاد خودکار لینک‌های کپی‌شده" else "Show one-tap fetch banner for copied links",
                    checked = prefs.clipboardAutoDetect,
                    onCheckedChange = { viewModel.updatePrivacy(clipboardAutoDetect = it) }
                )
            }

            // 2. Engine Settings (yt-dlp updater, aria2c, concurrency, FFmpeg, CLI)
            SettingsSectionCard(
                title = if (isPersian) "موتور دانلود (yt-dlp & FFmpeg)" else "Download Engine (yt-dlp & FFmpeg)",
                icon = Icons.Rounded.Tune
            ) {
                // yt-dlp Update Channel + One-Tap Self-Updater
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPersian) "کانال بروزرسانی yt-dlp" else "yt-dlp Update Channel",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        TechnicalMetricText(
                            text = when (val st = uiState.engineUpdateStatus) {
                                is EngineUpdateStatus.Checking -> "Checking release..."
                                is EngineUpdateStatus.Updated -> "Updated: ${st.version}"
                                is EngineUpdateStatus.UpToDate -> "Up to date: ${st.version}"
                                is EngineUpdateStatus.Error -> st.message
                                is EngineUpdateStatus.Idle -> "v${prefs.ytDlpVersion.ifBlank { "Bundled" }}"
                            },
                            color = if (uiState.engineUpdateStatus is EngineUpdateStatus.Error) ErrorCrimson else AmberGlow
                        )
                    }
                    OutlinedButton(
                        onClick = viewModel::updateYtDlpNow,
                        enabled = uiState.engineUpdateStatus !is EngineUpdateStatus.Checking,
                        border = BorderStroke(1.dp, CyberOrange),
                        modifier = Modifier.testTag("update_ytdlp_button")
                    ) {
                        if (uiState.engineUpdateStatus is EngineUpdateStatus.Checking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = CyberOrange
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyberOrange, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPersian) "بروزرسانی" else "Update", color = CyberOrange)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UpdateChannel.entries.forEach { channel ->
                        val selected = prefs.updateChannel == channel
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setUpdateChannel(channel) },
                            label = { Text(channel.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberOrange,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }

                SettingsSwitchRow(
                    title = if (isPersian) "بروزرسانی خودکار yt-dlp" else "Auto-Update yt-dlp",
                    subtitle = if (isPersian) "سازگاری همیشگی با تغییرات سایت‌ها" else "Keep extractors fresh automatically",
                    checked = prefs.autoUpdateYtDlp,
                    onCheckedChange = viewModel::setAutoUpdateYtDlp
                )

                SettingsSwitchRow(
                    title = if (isPersian) "شتاب‌دهنده چنداتصالی aria2c" else "aria2c Multi-Connection Accelerator",
                    subtitle = if (isPersian) "تا ۱۶ اتصال همزمان برای حداکثر سرعت" else "Up to 16 parallel connections per download",
                    checked = prefs.useAria2c,
                    onCheckedChange = viewModel::setUseAria2c
                )

                HorizontalDivider(color = extended.subtleDivider)

                // Concurrent Downloads Slider (1-5)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isPersian) "حداکثر دانلود همزمان" else "Concurrent Downloads Limit",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        TechnicalMetricText(
                            text = "${prefs.concurrentDownloads}",
                            color = CyberOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = prefs.concurrentDownloads.toFloat(),
                        onValueChange = { viewModel.setConcurrentDownloads(it.roundToInt()) },
                        valueRange = 1f..5f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberOrange,
                            activeTrackColor = CyberOrange
                        )
                    )
                }

                // Default Container
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPersian) "فرمت پیش‌فرض ویدیو" else "Default Video Container",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VideoContainer.entries.forEach { container ->
                            val selected = prefs.defaultVideoContainer == container
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setDefaultVideoContainer(container) },
                                label = { TechnicalMetricText(container.name, color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberGlow,
                                    selectedLabelColor = Color.Black
                                )
                            )
                        }
                    }
                }

                SettingsSwitchRow(
                    title = if (isPersian) "درج کاور و متادیتا (FFmpeg)" else "Embed Thumbnail & Metadata",
                    subtitle = if (isPersian) "افزودن خودکار کاور و تگ‌های ID3/MP4" else "Auto-tag artwork & metadata into outputs",
                    checked = prefs.embedThumbnail && prefs.embedMetadata,
                    onCheckedChange = { viewModel.updatePostProcessing(embedThumbnail = it, embedMetadata = it) }
                )

                SettingsSwitchRow(
                    title = if (isPersian) "درج خودکار زیرنویس" else "Embed Subtitles",
                    subtitle = if (isPersian) "زیرنویس انگلیسی و فارسی (.srt/.vtt)" else "Embed EN/FA captions when available",
                    checked = prefs.embedSubtitles,
                    onCheckedChange = { viewModel.updatePostProcessing(embedSubtitles = it) }
                )

                SettingsSwitchRow(
                    title = if (isPersian) "حذف تبلیغات ویدیو (SponsorBlock)" else "SponsorBlock Auto-Skip",
                    subtitle = if (isPersian) "برش خودکار بخش‌های اسپانسر یوتیوب" else "Strip sponsor segments during post-processing",
                    checked = prefs.sponsorBlockEnabled,
                    onCheckedChange = { viewModel.updatePostProcessing(sponsorBlockEnabled = it) }
                )

                SettingsSwitchRow(
                    title = if (isPersian) "تقسیم فصل‌ها (Split Chapters)" else "Split Video Chapters",
                    subtitle = if (isPersian) "جدا کردن فصل‌های ویدیو با FFmpeg" else "Split chapters into separate files",
                    checked = prefs.splitChapters,
                    onCheckedChange = { viewModel.updatePostProcessing(splitChapters = it) }
                )

                HorizontalDivider(color = extended.subtleDivider)

                // Power-User Custom CLI Template
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCliDialog = true }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, tint = CyberOrange, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isPersian) "قالب آرگومان سفارشی yt-dlp" else "Power-User Custom CLI Args",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            TechnicalMetricText(
                                text = prefs.customCliArgs.ifBlank { if (isPersian) "خالی (پیش‌فرض)" else "None configured" },
                                color = extended.mutedText
                            )
                        }
                    }
                    Text(if (isPersian) "ویرایش" else "Edit", color = CyberOrange, style = MaterialTheme.typography.labelLarge)
                }
            }

            // 3. Network & Privacy Section
            SettingsSectionCard(
                title = if (isPersian) "شبکه، پروکسی و حریم خصوصی" else "Network, Proxy & Privacy",
                icon = Icons.Rounded.Security
            ) {
                // Proxy Config
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showProxyDialog = true }
                        .padding(vertical = 4.dp)
                        .testTag("settings_proxy_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = CyberOrange, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isPersian) "پروکسی HTTP / SOCKS5" else "HTTP / SOCKS5 Proxy",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            TechnicalMetricText(
                                text = if (prefs.proxyType == ProxyType.NONE) {
                                    "Disabled"
                                } else {
                                    "${prefs.proxyType.name} • ${prefs.proxyHost}:${prefs.proxyPort}"
                                },
                                color = if (prefs.proxyType == ProxyType.NONE) extended.mutedText else SuccessEmerald
                            )
                        }
                    }
                    Text(if (isPersian) "تنظیم" else "Configure", color = CyberOrange, style = MaterialTheme.typography.labelLarge)
                }

                HorizontalDivider(color = extended.subtleDivider)

                // Cookie WebView Manager
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showCookieWebView = true }
                            .testTag("settings_cookie_webview_row")
                    ) {
                        Icon(Icons.Rounded.Cookie, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isPersian) "مدیریت کوکی‌ها (WebView)" else "Cookie & Auth WebView Manager",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = if (prefs.hasSavedCookies) {
                                    if (isPersian) "کوکی‌های رمزنگاری‌شده فعال هستند" else "Encrypted session cookies saved"
                                } else {
                                    if (isPersian) "برای لینک‌های محدودیت سنی یا خصوصی" else "Sign in for age-gated or private links"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (prefs.hasSavedCookies) SuccessEmerald else extended.mutedText
                            )
                        }
                    }
                    if (prefs.hasSavedCookies) {
                        TextButton(onClick = viewModel::clearSavedCookies) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear Cookies", tint = ErrorCrimson, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        TextButton(onClick = { showCookieWebView = true }) {
                            Text(if (isPersian) "ورود" else "Open", color = CyberOrange)
                        }
                    }
                }

                HorizontalDivider(color = extended.subtleDivider)

                SettingsSwitchRow(
                    title = if (isPersian) "حالت ناشناس (Incognito)" else "Incognito Mode",
                    subtitle = if (isPersian) "ذخیره فایل بدون ثبت در تاریخچه برنامه" else "Disable download history logging",
                    checked = prefs.incognitoMode,
                    onCheckedChange = { viewModel.updatePrivacy(incognitoMode = it) }
                )

                SettingsSwitchRow(
                    title = if (isPersian) "تار کردن خودکار کاورها (Blur Mask)" else "Sensitive Thumbnail Blur Mask",
                    subtitle = if (isPersian) "مخفی‌سازی پیش‌نمایش تصاویر حساس تا لمس" else "Blur media thumbnails until tapped",
                    checked = prefs.nsfwBlurMask,
                    onCheckedChange = { viewModel.updatePrivacy(nsfwBlurMask = it) }
                )

                SettingsSwitchRow(
                    title = if (isPersian) "قفل بیومتریک گاوصندوق (Vault)" else "Biometric Private Vault Lock",
                    subtitle = if (isPersian) "نیاز به اثر انگشت یا پین برای تب گاوصندوق" else "Require fingerprint or PIN to unlock Vault tab",
                    checked = prefs.biometricVaultLock,
                    onCheckedChange = { viewModel.updatePrivacy(biometricVaultLock = it) }
                )
            }
        }
    }

    // Dialogs
    if (showDirectoryDialog) {
        var dirText by remember { mutableStateOf(prefs.downloadSubfolder) }
        AlertDialog(
            onDismissRequest = { showDirectoryDialog = false },
            title = { Text(if (isPersian) "نام پوشه ذخیره" else "Download Subfolder") },
            text = {
                OutlinedTextField(
                    value = dirText,
                    onValueChange = { dirText = it },
                    singleLine = true,
                    label = { Text("Subfolder Name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setDownloadSubfolder(dirText)
                    showDirectoryDialog = false
                }) { Text(if (isPersian) "ذخیره" else "Save", color = CyberOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showDirectoryDialog = false }) { Text(if (isPersian) "لغو" else "Cancel") }
            }
        )
    }

    if (showCliDialog) {
        var cliText by remember { mutableStateOf(prefs.customCliArgs) }
        AlertDialog(
            onDismissRequest = { showCliDialog = false },
            title = { Text(if (isPersian) "آرگومان سفارشی yt-dlp" else "Custom yt-dlp CLI Args") },
            text = {
                OutlinedTextField(
                    value = cliText,
                    onValueChange = { cliText = it },
                    placeholder = { Text("--limit-rate 8M --geo-bypass") },
                    minLines = 2
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setCustomCliArgs(cliText)
                    showCliDialog = false
                }) { Text(if (isPersian) "ذخیره" else "Save", color = CyberOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showCliDialog = false }) { Text(if (isPersian) "لغو" else "Cancel") }
            }
        )
    }

    if (showProxyDialog) {
        ProxyConfigDialog(
            initialType = prefs.proxyType,
            initialHost = prefs.proxyHost,
            initialPort = prefs.proxyPort.toString(),
            initialUser = prefs.proxyUsername,
            isPersian = isPersian,
            onDismiss = { showProxyDialog = false },
            onSave = { type, host, port, user, pass ->
                val error = viewModel.saveProxySettings(type, host, port, user, pass)
                if (error == null) showProxyDialog = false
                error
            }
        )
    }

    if (showCookieWebView) {
        CookieWebViewDialog(
            isPersian = isPersian,
            onDismiss = { showCookieWebView = false },
            onExtractCookies = viewModel::captureWebViewCookies
        )
    }
}

@Composable
private fun CyberMuxCreatorHubCard(
    isPersian: Boolean,
    ytDlpVersion: String,
    ffmpegVersion: String,
    isCheckingUpdate: Boolean,
    onOpenYouTube: () -> Unit,
    onOpenTelegram: () -> Unit,
    onCheckAppUpdates: () -> Unit
) {
    val extended = CyberMuxThemeTokens.colors
    CyberGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cybermux_creator_hub_card"),
        borderColor = CyberOrange.copy(alpha = 0.55f),
        borderWidth = 1.5.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(CyberOrange, AmberGlow))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = "CyberMux", tint = Color.Black, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "CyberMux Official Hub",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = CyberOrange, modifier = Modifier.size(16.dp))
                }
                TechnicalMetricText(
                    text = "v${BuildConfig.VERSION_NAME} • yt-dlp $ytDlpVersion • $ffmpegVersion",
                    color = AmberGlow
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Official Channels Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onOpenYouTube,
                shape = RoundedCornerShape(14.dp),
                color = Color(0x26FF0033),
                border = BorderStroke(1.dp, Color(0x66FF0033)),
                modifier = Modifier
                    .weight(1f)
                    .testTag("creator_youtube_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "YouTube", tint = Color(0xFFFF3355), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    TechnicalMetricText(text = "@cybermux", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = extended.mutedText, modifier = Modifier.size(13.dp))
                }
            }

            Surface(
                onClick = onOpenTelegram,
                shape = RoundedCornerShape(14.dp),
                color = Color(0x2426A5E4),
                border = BorderStroke(1.dp, Color(0x6626A5E4)),
                modifier = Modifier
                    .weight(1f)
                    .testTag("creator_telegram_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Telegram", tint = Color(0xFF29B6F6), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    TechnicalMetricText(text = "@cyber_mux", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = extended.mutedText, modifier = Modifier.size(13.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        CyberGradientButton(
            onClick = onCheckAppUpdates,
            enabled = !isCheckingUpdate,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("check_app_updates_button")
        ) {
            if (isCheckingUpdate) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
            } else {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isPersian) "بررسی بروزرسانی برنامه (GitHub)" else "Check for App Updates",
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    CyberGlassCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CyberOrange.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = CyberOrange, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuxThemeTokens.colors.mutedText
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = CyberOrange
            )
        )
    }
}

@Composable
private fun ProxyConfigDialog(
    initialType: ProxyType,
    initialHost: String,
    initialPort: String,
    initialUser: String,
    isPersian: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProxyType, String, String, String, String) -> String?
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var host by remember { mutableStateOf(initialHost) }
    var port by remember { mutableStateOf(initialPort) }
    var username by remember { mutableStateOf(initialUser) }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isPersian) "تنظیمات پروکسی" else "Proxy Configuration", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProxyType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type; errorMsg = null },
                            label = { Text(type.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberOrange,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
                if (selectedType != ProxyType.NONE) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it; errorMsg = null },
                        label = { Text("Host / IP") },
                        placeholder = { Text("127.0.0.1") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                        label = { Text("Port") },
                        placeholder = { Text("1080") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username (Optional)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password (Encrypted)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
                errorMsg?.let { err ->
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = ErrorCrimson)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                errorMsg = onSave(selectedType, host, port, username, password)
            }) {
                Text(if (isPersian) "ذخیره" else "Save", color = CyberOrange, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isPersian) "لغو" else "Cancel") }
        }
    )
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
