package com.example.ui.home

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLanguage
import com.example.domain.model.DownloadPreset
import com.example.domain.model.PlatformType
import com.example.ui.components.CyberGlassCard
import com.example.ui.components.CyberGradientButton
import com.example.ui.components.TechnicalMetricText
import com.example.ui.components.animatedOrangeGlowBorder
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CyberMuxThemeTokens
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.DeepEmber

@Composable
fun HomeScreen(
    onOpenDownloadsTab: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val activeCount by viewModel.activeDownloadCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val extended = CyberMuxThemeTokens.colors
    val isPersian = prefs.language == AppLanguage.PERSIAN

    var isInputFocused by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Download proceeds gracefully regardless of notification grant */ }
    )

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Smart Clipboard detection on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val clip = readClipboardText(context)
                viewModel.inspectClipboardText(clip)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.DownloadEnqueued -> {
                    val msg = if (isPersian) {
                        "${event.count} دانلود به صف اضافه شد"
                    } else {
                        "Queued ${event.count} download(s)"
                    }
                    onShowSnackbar(msg)
                }
                is HomeEvent.ShowMessage -> onShowSnackbar(event.message)
            }
        }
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
                .padding(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(CyberOrange, AmberGlow))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "CyberMux",
                            tint = Color.Black,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "CyberMux",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isPersian) "موتور دانلود همه‌کاره ۱۰۰۰+ سایت" else "Universal 1,000+ Site Engine",
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.mutedText
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (prefs.incognitoMode) {
                        Surface(
                            shape = CircleShape,
                            color = CyberOrange.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CyberOrange.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = "Incognito",
                                    tint = AmberGlow,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isPersian) "ناشناس" else "Incognito",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberGlow
                                )
                            }
                        }
                    }

                    if (activeCount > 0) {
                        Surface(
                            onClick = onOpenDownloadsTab,
                            shape = CircleShape,
                            color = CyberOrange
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Active Downloads",
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                TechnicalMetricText(
                                    text = "$activeCount",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Smart Clipboard Detector Banner
            AnimatedVisibility(
                visible = uiState.clipboardSuggestionUrl != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut()
            ) {
                val clipUrl = uiState.clipboardSuggestionUrl.orEmpty()
                CyberGlassCard(
                    borderColor = CyberOrange.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        ensureNotificationPermission()
                        viewModel.useClipboardSuggestion()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clipboard_detector_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = CyberOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPersian) "لینک جدید در کلیپ‌بورد شناسایی شد" else "Link Detected in Clipboard",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AmberGlow
                            )
                            TechnicalMetricText(
                                text = clipUrl,
                                color = extended.mutedText,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = viewModel::dismissClipboardSuggestion) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = extended.mutedText
                            )
                        }
                    }
                }
            }

            // Hero URL Input Card with Animated Glowing Orange Border
            CyberGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animatedOrangeGlowBorder(
                        isActive = isInputFocused || uiState.fetchState is MediaFetchState.Loading,
                        cornerRadius = 24.dp,
                        strokeWidth = 2.dp
                    ),
                shape = RoundedCornerShape(24.dp),
                borderColor = Color.Transparent,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = if (isPersian) "لینک ویدیو، ریلز، شورتس یا صدا را وارد کنید" else "Paste any video, reel, playlist, or audio link",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = uiState.urlInput,
                    onValueChange = viewModel::onUrlInputChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isInputFocused = it.isFocused }
                        .testTag("home_url_input"),
                    placeholder = {
                        Text(
                            text = "https://youtube.com/watch?v=... / tiktok / instagram",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = extended.mutedText
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberOrange,
                        unfocusedBorderColor = extended.subtleDivider,
                        cursorColor = CyberOrange,
                        focusedContainerColor = extended.cardElevated,
                        unfocusedContainerColor = extended.cardElevated
                    ),
                    trailingIcon = {
                        if (uiState.urlInput.isNotEmpty()) {
                            IconButton(
                                onClick = viewModel::clearUrlInput,
                                modifier = Modifier.testTag("clear_url_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear URL")
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val pasted = readClipboardText(context)
                                    if (!pasted.isNullOrBlank()) {
                                        viewModel.onUrlInputChanged(pasted)
                                    } else {
                                        onShowSnackbar(
                                            if (isPersian) "کلیپ‌بورد خالی است" else "Clipboard is empty"
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("paste_url_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = "Paste URL",
                                    tint = CyberOrange
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            ensureNotificationPermission()
                            viewModel.fetchMediaForSheet()
                        }
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberGradientButton(
                        onClick = {
                            ensureNotificationPermission()
                            viewModel.fetchMediaForSheet()
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("fetch_media_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPersian) "بررسی و انتخاب کیفیت" else "Inspect & Format",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            ensureNotificationPermission()
                            viewModel.quickBestDownload()
                        },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, CyberOrange),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(52.dp)
                            .testTag("quick_best_download_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = CyberOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPersian) "سریع" else "Quick",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CyberOrange,
                            maxLines = 1
                        )
                    }
                }
            }

            // Supported Platforms Strip
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isPersian) "پلتفرم‌های پشتیبانی‌شده (+۱۰۰۰ سایت)" else "Supported Extractors (1,000+ Sites)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlatformType.entries.forEach { platform ->
                        Surface(
                            shape = CircleShape,
                            color = extended.cardSurface,
                            border = BorderStroke(1.dp, extended.glassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = CyberOrange,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = platform.displayName,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // Quick Presets Grid (2x2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isPersian) "پریست‌های سریع دانلود" else "Quick Download Presets",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val quickPresets = listOf(
                    Triple(DownloadPreset.VIDEO_2160P, Icons.Rounded.HighQuality, if (isPersian) "کیفیت 4K الترا" else "4K Ultra HD"),
                    Triple(DownloadPreset.VIDEO_1080P60, Icons.Rounded.Bolt, if (isPersian) "فول اچ‌دی ۶۰ فریم" else "1080p60 Smooth"),
                    Triple(DownloadPreset.AUDIO_MP3_320, Icons.Rounded.Audiotrack, if (isPersian) "موسیقی MP3 320k" else "MP3 320kbps"),
                    Triple(DownloadPreset.AUDIO_FLAC, Icons.Rounded.MusicNote, if (isPersian) "صدای بی‌اتلاف FLAC" else "Lossless FLAC")
                )
                quickPresets.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { (preset, icon, subtitle) ->
                            val selected = uiState.selectedPreset == preset
                            QuickPresetTile(
                                title = preset.label,
                                subtitle = subtitle,
                                icon = icon,
                                selected = selected,
                                onClick = {
                                    viewModel.selectPreset(preset)
                                    if (uiState.urlInput.isNotBlank()) {
                                        ensureNotificationPermission()
                                        viewModel.fetchMediaForSheet()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Engine Status Bar
            CyberGlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPersian) "موتور فعال CyberMux" else "Active Engine Pipeline",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        TechnicalMetricText(
                            text = buildString {
                                append("yt-dlp ${prefs.ytDlpVersion.ifBlank { "Ready" }}")
                                append(" • FFmpeg")
                                if (prefs.useAria2c) append(" • aria2c x16")
                            },
                            color = AmberGlow
                        )
                    }
                    TechnicalMetricText(
                        text = "${prefs.concurrentDownloads}x",
                        color = CyberOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (uiState.showQuickSheet) {
        QuickDownloadSheet(
            uiState = uiState,
            nsfwBlurMask = prefs.nsfwBlurMask,
            isPersian = isPersian,
            onDismiss = viewModel::dismissQuickSheet,
            onRetryFetch = { viewModel.fetchMediaForSheet() },
            onSelectPreset = viewModel::selectPreset,
            onSelectCustomFormat = viewModel::selectCustomFormat,
            onSelectContainer = viewModel::selectContainer,
            onTogglePlaylistItem = viewModel::togglePlaylistEntry,
            onSelectAllPlaylist = viewModel::selectAllPlaylistEntries,
            onUpdateOptions = { thumb, meta, subs, chaps, sb, aria, vault, cli ->
                viewModel.updateSheetOptions(thumb, meta, subs, chaps, sb, aria, vault, cli)
            },
            onConfirmDownload = {
                ensureNotificationPermission()
                viewModel.confirmSheetDownload()
            }
        )
    }
}

@Composable
private fun QuickPresetTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = CyberMuxThemeTokens.colors
    CyberGlassCard(
        modifier = modifier,
        containerColor = if (selected) CyberOrange.copy(alpha = 0.14f) else extended.cardSurface,
        borderColor = if (selected) CyberOrange else extended.glassBorder,
        borderWidth = if (selected) 1.5.dp else 1.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) AmberGlow else CyberOrange,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        TechnicalMetricText(
            text = title,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = extended.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun readClipboardText(context: Context): String? {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val item = manager.primaryClip?.getItemAt(0) ?: return null
    return item.coerceToText(context)?.toString()
}
