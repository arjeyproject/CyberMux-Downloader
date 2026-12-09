package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.YoutubeDlManager
import com.example.domain.model.DownloadPreset
import com.example.domain.model.MediaInfo
import com.example.domain.model.VideoContainer
import com.example.ui.components.CyberGlassCard
import com.example.ui.components.CyberGradientButton
import com.example.ui.components.MediaMetadataShimmerCard
import com.example.ui.components.TechnicalMetricText
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CyberMuxThemeTokens
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.ErrorCrimson
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickDownloadSheet(
    uiState: HomeUiState,
    nsfwBlurMask: Boolean,
    isPersian: Boolean,
    onDismiss: () -> Unit,
    onRetryFetch: () -> Unit,
    onSelectPreset: (DownloadPreset) -> Unit,
    onSelectCustomFormat: (String?) -> Unit,
    onSelectContainer: (VideoContainer) -> Unit,
    onTogglePlaylistItem: (String) -> Unit,
    onSelectAllPlaylist: (Boolean) -> Unit,
    onUpdateOptions: (
        embedThumbnail: Boolean,
        embedMetadata: Boolean,
        embedSubtitles: Boolean,
        splitChapters: Boolean,
        sponsorBlockEnabled: Boolean,
        useAria2c: Boolean,
        saveToVault: Boolean,
        customCliArgs: String
    ) -> Unit,
    onConfirmDownload: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = CyberMuxThemeTokens.colors
    var showAdvancedStreams by remember { mutableStateOf(false) }
    var showPostProcessing by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = extended.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("quick_download_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = CyberOrange,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPersian) "تنظیمات دانلود سریع" else "Quick Download",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Metadata Card (Loading / Success / Error)
            when (val fetch = uiState.fetchState) {
                is MediaFetchState.Loading -> MediaMetadataShimmerCard()
                is MediaFetchState.Success -> MediaInfoPreviewCard(
                    info = fetch.mediaInfo,
                    blurThumbnail = nsfwBlurMask
                )
                is MediaFetchState.Error -> {
                    CyberGlassCard(
                        borderColor = ErrorCrimson.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Error",
                                tint = ErrorCrimson,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        fetch.isDrm -> if (isPersian) "محتوای دارای قفل DRM پشتیبانی نمی‌شود"
                                            else "DRM-Protected Stream Unsupported"
                                        fetch.isAuthRequired -> if (isPersian) "نیاز به کوکی / ورود حساب کاربری"
                                            else "Login or Cookies Required"
                                        else -> if (isPersian) "خطا در استخراج اطلاعات لینک"
                                            else "Metadata Fetch Failed"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ErrorCrimson
                                )
                                Text(
                                    text = fetch.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onRetryFetch) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isPersian) "تلاش مجدد" else "Retry")
                            }
                        }
                    }
                }
                is MediaFetchState.Idle -> Unit
            }

            // Playlist Batch Selector
            val mediaInfo = (uiState.fetchState as? MediaFetchState.Success)?.mediaInfo
            if (mediaInfo != null && mediaInfo.isPlaylist && mediaInfo.playlistEntries.isNotEmpty()) {
                CyberGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                contentDescription = null,
                                tint = CyberOrange
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPersian) {
                                    "پلی‌لیست (${uiState.selectedPlaylistIds.size}/${mediaInfo.playlistEntries.size})"
                                } else {
                                    "Playlist (${uiState.selectedPlaylistIds.size}/${mediaInfo.playlistEntries.size})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row {
                            TextButton(onClick = { onSelectAllPlaylist(true) }) {
                                Text(if (isPersian) "همه" else "All", color = CyberOrange)
                            }
                            TextButton(onClick = { onSelectAllPlaylist(false) }) {
                                Text(if (isPersian) "هیچ‌کدام" else "None")
                            }
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    ) {
                        items(mediaInfo.playlistEntries, key = { it.id }) { entry ->
                            val checked = entry.id in uiState.selectedPlaylistIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTogglePlaylistItem(entry.id) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onTogglePlaylistItem(entry.id) },
                                    colors = CheckboxDefaults.colors(checkedColor = CyberOrange)
                                )
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (entry.durationSeconds > 0L) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TechnicalMetricText(
                                        text = formatDuration(entry.durationSeconds),
                                        color = extended.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Video Quality Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = CyberOrange, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPersian) "کیفیت ویدیو" else "Video Presets",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DownloadPreset.entries.filter { !it.isAudioOnly }.forEach { preset ->
                        val selected = uiState.selectedPreset == preset && uiState.customFormatId == null
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPreset(preset) },
                            label = {
                                TechnicalMetricText(
                                    text = preset.label,
                                    color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberOrange,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }

            // Container Selector (when Video selected)
            AnimatedVisibility(visible = !uiState.selectedPreset.isAudioOnly) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPersian) "فرمت:" else "Container:",
                        style = MaterialTheme.typography.labelMedium,
                        color = extended.mutedText
                    )
                    VideoContainer.entries.forEach { container ->
                        val selected = uiState.selectedContainer == container
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectContainer(container) },
                            label = {
                                TechnicalMetricText(
                                    text = container.name,
                                    color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberGlow,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }

            // Audio-Only Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Audiotrack, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPersian) "فقط صدا (Audio)" else "Audio Only",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DownloadPreset.entries.filter { it.isAudioOnly }.forEach { preset ->
                        val selected = uiState.selectedPreset == preset && uiState.customFormatId == null
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPreset(preset) },
                            label = {
                                TechnicalMetricText(
                                    text = preset.label,
                                    color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberOrange,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }

            // Expandable Custom Stream Selector from live yt-dlp formats
            if (mediaInfo != null && mediaInfo.formats.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.cardElevated,
                    border = BorderStroke(1.dp, extended.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdvancedStreams = !showAdvancedStreams },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isPersian) {
                                    "انتخاب دستی استریم (${mediaInfo.formats.size})"
                                } else {
                                    "Custom Stream Selector (${mediaInfo.formats.size})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (showAdvancedStreams) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = CyberOrange
                            )
                        }
                        AnimatedVisibility(visible = showAdvancedStreams) {
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                mediaInfo.formats.take(16).forEach { fmt ->
                                    val chosen = uiState.customFormatId == fmt.formatId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (chosen) CyberOrange.copy(alpha = 0.2f) else Color.Transparent
                                            )
                                            .clickable {
                                                onSelectCustomFormat(if (chosen) null else fmt.formatId)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TechnicalMetricText(
                                            text = "#${fmt.formatId} • ${fmt.label}",
                                            color = if (chosen) AmberGlow else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (chosen) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = CyberOrange,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Post-Processing & Vault Expandable Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extended.cardElevated,
                border = BorderStroke(1.dp, extended.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPostProcessing = !showPostProcessing },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = CyberOrange, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isPersian) "پردازش FFmpeg، گاوصندوق و آرگومان‌ها" else "FFmpeg, Vault & Power Options",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = if (showPostProcessing) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = CyberOrange
                        )
                    }
                    AnimatedVisibility(visible = showPostProcessing) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SheetSwitchRow(
                                label = if (isPersian) "ذخیره در گاوصندوق خصوصی (Vault)" else "Save to Private Vault",
                                checked = uiState.saveToVault,
                                onCheckedChange = {
                                    onUpdateOptions(
                                        uiState.embedThumbnail, uiState.embedMetadata, uiState.embedSubtitles,
                                        uiState.splitChapters, uiState.sponsorBlockEnabled, uiState.useAria2c,
                                        it, uiState.customCliArgs
                                    )
                                }
                            )
                            SheetSwitchRow(
                                label = if (isPersian) "شتاب‌دهنده چنداتصالی aria2c" else "aria2c Multi-Connection Boost",
                                checked = uiState.useAria2c,
                                onCheckedChange = {
                                    onUpdateOptions(
                                        uiState.embedThumbnail, uiState.embedMetadata, uiState.embedSubtitles,
                                        uiState.splitChapters, uiState.sponsorBlockEnabled, it,
                                        uiState.saveToVault, uiState.customCliArgs
                                    )
                                }
                            )
                            SheetSwitchRow(
                                label = if (isPersian) "درج کاور و متادیتا (FFmpeg)" else "Embed Thumbnail & Metadata",
                                checked = uiState.embedThumbnail && uiState.embedMetadata,
                                onCheckedChange = {
                                    onUpdateOptions(
                                        it, it, uiState.embedSubtitles,
                                        uiState.splitChapters, uiState.sponsorBlockEnabled, uiState.useAria2c,
                                        uiState.saveToVault, uiState.customCliArgs
                                    )
                                }
                            )
                            SheetSwitchRow(
                                label = if (isPersian) "درج زیرنویس (SRT/VTT)" else "Embed Subtitles (EN/FA)",
                                checked = uiState.embedSubtitles,
                                onCheckedChange = {
                                    onUpdateOptions(
                                        uiState.embedThumbnail, uiState.embedMetadata, it,
                                        uiState.splitChapters, uiState.sponsorBlockEnabled, uiState.useAria2c,
                                        uiState.saveToVault, uiState.customCliArgs
                                    )
                                }
                            )
                            SheetSwitchRow(
                                label = if (isPersian) "حذف بخش‌های تبلیغاتی (SponsorBlock)" else "Remove Sponsors (SponsorBlock)",
                                checked = uiState.sponsorBlockEnabled,
                                onCheckedChange = {
                                    onUpdateOptions(
                                        uiState.embedThumbnail, uiState.embedMetadata, uiState.embedSubtitles,
                                        uiState.splitChapters, it, uiState.useAria2c,
                                        uiState.saveToVault, uiState.customCliArgs
                                    )
                                }
                            )
                            SheetSwitchRow(
                                label = if (isPersian) "جداسازی فصل‌ها (Split Chapters)" else "Split Chapters",
                                checked = uiState.splitChapters,
                                onCheckedChange = {
                                    onUpdateOptions(
                                        uiState.embedThumbnail, uiState.embedMetadata, uiState.embedSubtitles,
                                        it, uiState.sponsorBlockEnabled, uiState.useAria2c,
                                        uiState.saveToVault, uiState.customCliArgs
                                    )
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = extended.subtleDivider)
                            OutlinedTextField(
                                value = uiState.customCliArgs,
                                onValueChange = {
                                    onUpdateOptions(
                                        uiState.embedThumbnail, uiState.embedMetadata, uiState.embedSubtitles,
                                        uiState.splitChapters, uiState.sponsorBlockEnabled, uiState.useAria2c,
                                        uiState.saveToVault, it
                                    )
                                },
                                label = { Text(if (isPersian) "آرگومان‌های سفارشی yt-dlp" else "Custom yt-dlp CLI Args") },
                                placeholder = { Text("--limit-rate 5M --geo-bypass") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Primary Enqueue Download Button
            val isDrmBlocked = (uiState.fetchState as? MediaFetchState.Error)?.isDrm == true
            CyberGradientButton(
                onClick = onConfirmDownload,
                enabled = !uiState.isEnqueuing && !isDrmBlocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_sheet_download_button")
            ) {
                Icon(
                    imageVector = if (uiState.saveToVault) Icons.Rounded.Lock else Icons.Rounded.Download,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        uiState.isEnqueuing -> if (isPersian) "در حال افزودن به صف..." else "Adding to Queue..."
                        mediaInfo?.isPlaylist == true -> if (isPersian) {
                            "دانلود ${uiState.selectedPlaylistIds.size} مورد انتخاب‌شده"
                        } else {
                            "Download ${uiState.selectedPlaylistIds.size} Selected Items"
                        }
                        uiState.saveToVault -> if (isPersian) "دانلود در گاوصندوق خصوصی" else "Download to Private Vault"
                        else -> if (isPersian) "شروع دانلود" else "Start Download"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
private fun MediaInfoPreviewCard(
    info: MediaInfo,
    blurThumbnail: Boolean
) {
    val extended = CyberMuxThemeTokens.colors
    CyberGlassCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(106.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extended.cardElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!info.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = info.thumbnailUrl,
                        contentDescription = info.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .then(if (blurThumbnail) Modifier.blur(16.dp) else Modifier)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = CyberOrange,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = info.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${info.uploader} • ${info.platform.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (info.durationSeconds > 0L) {
                        TechnicalMetricText(
                            text = formatDuration(info.durationSeconds),
                            color = AmberGlow
                        )
                    }
                    if (info.estimatedSizeBytes != null && info.estimatedSizeBytes > 0L) {
                        TechnicalMetricText(
                            text = "~${YoutubeDlManager.formatBytes(info.estimatedSizeBytes)}",
                            color = CyberOrange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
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

fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return "00:00"
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
