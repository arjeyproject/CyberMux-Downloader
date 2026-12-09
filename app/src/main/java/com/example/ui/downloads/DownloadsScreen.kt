package com.example.ui.downloads

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.YoutubeDlManager
import com.example.domain.model.AppLanguage
import com.example.domain.model.DownloadStatus
import com.example.domain.model.DownloadTask
import com.example.ui.components.CyberGlassCard
import com.example.ui.components.CyberGradientButton
import com.example.ui.components.CyberLottieBadge
import com.example.ui.components.CyberRadialProgressIndicator
import com.example.ui.components.SpeedSparklineGraph
import com.example.ui.components.TechnicalMetricText
import com.example.ui.home.formatDuration
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CyberMuxThemeTokens
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessEmerald
import java.io.File

@Composable
fun DownloadsScreen(
    onShowSnackbar: (String) -> Unit,
    viewModel: DownloadsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val extended = CyberMuxThemeTokens.colors
    val isPersian = uiState.preferences.language == AppLanguage.PERSIAN

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isPersian) "مدیریت دانلودها" else "Downloads",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (uiState.selectedTab == DownloadsTab.COMPLETED && uiState.completedTasks.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            viewModel.clearHistory()
                            onShowSnackbar(if (isPersian) "تاریخچه پاک شد" else "History cleared")
                        },
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear History",
                            tint = extended.mutedText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Segmented Tab Pill (Active / Completed / Vault)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = extended.cardSurface,
                border = BorderStroke(1.dp, extended.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        Triple(
                            DownloadsTab.ACTIVE,
                            if (isPersian) "فعال" else "Active",
                            uiState.activeTasks.size
                        ),
                        Triple(
                            DownloadsTab.COMPLETED,
                            if (isPersian) "تکمیل‌شده" else "Completed",
                            uiState.completedTasks.size
                        ),
                        Triple(
                            DownloadsTab.VAULT,
                            if (isPersian) "گاوصندوق" else "Vault",
                            uiState.vaultTasks.size
                        )
                    )
                    tabs.forEach { (tab, label, count) ->
                        val selected = uiState.selectedTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) CyberOrange else Color.Transparent)
                                .clickable { viewModel.selectTab(tab) }
                                .padding(vertical = 10.dp)
                                .testTag("downloads_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (tab == DownloadsTab.VAULT) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (selected) Color.Black else extended.mutedText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "$label ($count)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = uiState.selectedTab,
                label = "downloads_tab_content",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    DownloadsTab.ACTIVE -> {
                        if (uiState.activeTasks.isEmpty()) {
                            EmptyDownloadsState(
                                title = if (isPersian) "صف دانلود خالی است" else "No Active Downloads",
                                subtitle = if (isPersian) {
                                    "لینک جدیدی را در صفحه اصلی وارد کنید یا از برنامه‌های دیگر Share کنید."
                                } else {
                                    "Paste a URL on the Home tab or share from any app to start downloading."
                                }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(uiState.activeTasks, key = { _, item -> item.id }) { idx, task ->
                                    ActiveDownloadCard(
                                        task = task,
                                        speedSamples = uiState.speedHistory[task.id].orEmpty(),
                                        canMoveUp = idx > 0,
                                        canMoveDown = idx < uiState.activeTasks.lastIndex,
                                        isPersian = isPersian,
                                        onPause = { viewModel.pauseTask(task.id) },
                                        onResume = { viewModel.resumeTask(task.id) },
                                        onRetry = { viewModel.retryTask(task.id) },
                                        onCancel = { viewModel.cancelTask(task.id) },
                                        onMoveUp = { viewModel.moveTaskOrder(task.id, moveUp = true) },
                                        onMoveDown = { viewModel.moveTaskOrder(task.id, moveUp = false) }
                                    )
                                }
                            }
                        }
                    }

                    DownloadsTab.COMPLETED -> {
                        if (uiState.completedTasks.isEmpty()) {
                            EmptyDownloadsState(
                                title = if (isPersian) "هنوز فایلی دانلود نشده" else "No Completed Files Yet",
                                subtitle = if (isPersian) {
                                    "فایل‌های دانلودشده اینجا نمایش داده می‌شوند و بلافاصله در گالری شما ذخیره می‌شوند."
                                } else {
                                    "Completed videos and audio appear here and sync automatically with your Gallery."
                                }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(uiState.completedTasks, key = { _, item -> item.id }) { _, task ->
                                    CompletedDownloadCard(
                                        task = task,
                                        blurMaskEnabled = uiState.preferences.nsfwBlurMask || task.isNsfwBlurred,
                                        isPersian = isPersian,
                                        onPlay = { viewModel.openPreview(task) },
                                        onShare = { shareMedia(context, task, onShowSnackbar) },
                                        onOpenWith = { openMediaExternal(context, task, onShowSnackbar) },
                                        onInfo = { viewModel.openFileInfo(task) },
                                        onDelete = { viewModel.requestDelete(task) }
                                    )
                                }
                            }
                        }
                    }

                    DownloadsTab.VAULT -> {
                        if (!uiState.isVaultUnlocked) {
                            VaultBiometricGateCard(
                                isPersian = isPersian,
                                onUnlockClick = {
                                    authenticateVault(
                                        context = context,
                                        isPersian = isPersian,
                                        onSuccess = { viewModel.markVaultUnlocked(true) },
                                        onError = { msg -> onShowSnackbar(msg) }
                                    )
                                }
                            )
                        } else if (uiState.vaultTasks.isEmpty()) {
                            EmptyDownloadsState(
                                title = if (isPersian) "گاوصندوق خصوصی خالی است" else "Private Vault Is Empty",
                                subtitle = if (isPersian) {
                                    "برای مخفی ماندن فایل از گالری، هنگام دانلود گزینه «گاوصندوق خصوصی» را فعال کنید."
                                } else {
                                    "Enable 'Save to Private Vault' in the Quick Download sheet to keep media hidden from Gallery."
                                }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(uiState.vaultTasks, key = { _, item -> item.id }) { _, task ->
                                    CompletedDownloadCard(
                                        task = task,
                                        blurMaskEnabled = uiState.preferences.nsfwBlurMask || task.isNsfwBlurred,
                                        isPersian = isPersian,
                                        onPlay = { viewModel.openPreview(task) },
                                        onShare = { shareMedia(context, task, onShowSnackbar) },
                                        onOpenWith = { openMediaExternal(context, task, onShowSnackbar) },
                                        onInfo = { viewModel.openFileInfo(task) },
                                        onDelete = { viewModel.requestDelete(task) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Built-in Media3 ExoPlayer Preview Dialog
    uiState.previewTask?.let { task ->
        MediaPreviewDialog(
            task = task,
            onDismiss = viewModel::closePreview
        )
    }

    // File Info Dialog
    uiState.infoTask?.let { task ->
        AlertDialog(
            onDismissRequest = viewModel::closeFileInfo,
            title = { Text(if (isPersian) "مشخصات فایل" else "File Information", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TechnicalMetricText(text = "Platform: ${task.platform.displayName}", color = AmberGlow)
                    TechnicalMetricText(text = "Format: ${task.formatLabel}")
                    TechnicalMetricText(text = "Size: ${YoutubeDlManager.formatBytes(task.totalBytes)}")
                    TechnicalMetricText(text = "MIME: ${task.mimeType ?: "unknown"}")
                    TechnicalMetricText(text = "Path: ${task.filePath ?: task.contentUri ?: "N/A"}", maxLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::closeFileInfo) {
                    Text(if (isPersian) "بستن" else "Close", color = CyberOrange)
                }
            }
        )
    }

    // Delete Confirmation Dialog
    uiState.deleteTargetTask?.let { task ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDeleteRequest,
            title = { Text(if (isPersian) "حذف دانلود" else "Delete Download", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = if (isPersian) {
                        "آیا مایلید «${task.title}» را از لیست و حافظه دستگاه حذف کنید؟"
                    } else {
                        "Delete \"${task.title}\" from history only or also remove the media file from storage?"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmDelete(deleteFileFromDisk = true) }) {
                    Text(if (isPersian) "حذف کامل فایل" else "Delete File", color = ErrorCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.confirmDelete(deleteFileFromDisk = false) }) {
                        Text(if (isPersian) "فقط از لیست" else "Record Only", color = CyberOrange)
                    }
                    TextButton(onClick = viewModel::cancelDeleteRequest) {
                        Text(if (isPersian) "لغو" else "Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun ActiveDownloadCard(
    task: DownloadTask,
    speedSamples: List<Long>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isPersian: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val extended = CyberMuxThemeTokens.colors
    val statusColor = when (task.status) {
        DownloadStatus.FAILED -> ErrorCrimson
        DownloadStatus.PAUSED -> extended.warning
        DownloadStatus.MERGING -> AmberGlow
        else -> CyberOrange
    }

    CyberGlassCard(
        borderColor = statusColor.copy(alpha = 0.35f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CyberRadialProgressIndicator(
                progressPercent = task.progress,
                size = 62.dp,
                isIndeterminate = task.status == DownloadStatus.FETCHING || task.status == DownloadStatus.MERGING
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TechnicalMetricText(
                        text = task.status.name,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                    TechnicalMetricText(
                        text = task.formatLabel,
                        color = extended.mutedText
                    )
                }
                if (task.speedBytesPerSec > 0L || task.etaSeconds > 0L) {
                    TechnicalMetricText(
                        text = "${YoutubeDlManager.formatBytes(task.speedBytesPerSec)}/s • ETA ${formatDuration(task.etaSeconds)}",
                        color = AmberGlow
                    )
                }
                if (!task.errorMessage.isNullOrBlank()) {
                    Text(
                        text = task.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorCrimson,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (task.status == DownloadStatus.DOWNLOADING && speedSamples.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            SpeedSparklineGraph(speedSamples = speedSamples)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (canMoveUp) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                    }
                }
                if (canMoveDown) {
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                when (task.status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.FETCHING, DownloadStatus.MERGING -> {
                        IconButton(onClick = onPause) {
                            Icon(Icons.Rounded.Pause, contentDescription = if (isPersian) "توقف" else "Pause", tint = AmberGlow)
                        }
                    }
                    DownloadStatus.PAUSED -> {
                        IconButton(onClick = onResume) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = if (isPersian) "ادامه" else "Resume", tint = SuccessEmerald)
                        }
                    }
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                        IconButton(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = if (isPersian) "تلاش مجدد" else "Retry", tint = CyberOrange)
                        }
                    }
                    DownloadStatus.COMPLETED -> Unit
                }
                IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Close, contentDescription = if (isPersian) "لغو" else "Cancel", tint = ErrorCrimson)
                }
            }
        }
    }
}

@Composable
private fun CompletedDownloadCard(
    task: DownloadTask,
    blurMaskEnabled: Boolean,
    isPersian: Boolean,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onOpenWith: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = CyberMuxThemeTokens.colors
    var revealed by remember(task.id) { mutableStateOf(false) }
    val applyBlur = blurMaskEnabled && !revealed

    CyberGlassCard(
        contentPadding = PaddingValues(12.dp),
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extended.cardElevated)
                    .clickable {
                        if (applyBlur) revealed = true else onPlay()
                    },
                contentAlignment = Alignment.Center
            ) {
                if (!task.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = task.thumbnailUrl,
                        contentDescription = task.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .then(if (applyBlur) Modifier.blur(18.dp) else Modifier)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (applyBlur) Icons.Rounded.Visibility else Icons.Rounded.PlayArrow,
                            contentDescription = "Play Preview",
                            tint = CyberOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                TechnicalMetricText(
                    text = "${task.formatLabel} • ${YoutubeDlManager.formatBytes(task.totalBytes)}",
                    color = AmberGlow
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onPlay) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = if (isPersian) "پخش" else "Play", tint = CyberOrange)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = if (isPersian) "اشتراک‌گذاری" else "Share")
            }
            IconButton(onClick = onOpenWith) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = if (isPersian) "باز کردن با" else "Open With")
            }
            IconButton(onClick = onInfo) {
                Icon(Icons.Rounded.Info, contentDescription = if (isPersian) "اطلاعات" else "Info")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = if (isPersian) "حذف" else "Delete", tint = ErrorCrimson)
            }
        }
    }
}

@Composable
private fun VaultBiometricGateCard(
    isPersian: Boolean,
    onUnlockClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 112.dp),
        contentAlignment = Alignment.Center
    ) {
        CyberGlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = CyberOrange.copy(alpha = 0.45f),
            contentPadding = PaddingValues(28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(CyberOrange.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = "Biometric Vault Lock",
                        tint = CyberOrange,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Text(
                    text = if (isPersian) "گاوصندوق خصوصی قفل است" else "Private Vault Locked",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isPersian) {
                        "برای مشاهده فایل‌های مخفی‌شده، با اثر انگشت یا رمز دستگاه احراز هویت کنید."
                    } else {
                        "Authenticate with biometrics or device PIN to access your private downloaded media."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberMuxThemeTokens.colors.mutedText,
                    textAlign = TextAlign.Center
                )
                CyberGradientButton(
                    onClick = onUnlockClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlock_vault_biometric_button")
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPersian) "باز کردن گاوصندوق" else "Unlock Vault",
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDownloadsState(
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 112.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            CyberLottieBadge(
                rawRes = R.raw.lottie_empty_queue,
                modifier = Modifier.size(110.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CyberMuxThemeTokens.colors.mutedText,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun resolveShareableUri(context: Context, task: DownloadTask): Uri? {
    val contentUriStr = task.contentUri
    if (!contentUriStr.isNullOrBlank() && contentUriStr.startsWith("content://")) {
        return Uri.parse(contentUriStr)
    }
    val filePath = task.filePath ?: return null
    val file = File(filePath)
    if (!file.exists()) return null
    return runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}

private fun shareMedia(context: Context, task: DownloadTask, onError: (String) -> Unit) {
    val uri = resolveShareableUri(context, task)
    if (uri == null) {
        onError("File cannot be shared (Vault files stay private)")
        return
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = task.mimeType ?: "*/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, task.title))
    }.onFailure {
        onError("No app available to share this file")
    }
}

private fun openMediaExternal(context: Context, task: DownloadTask, onError: (String) -> Unit) {
    val uri = resolveShareableUri(context, task)
    if (uri == null) {
        onError("Use built-in player for private vault media")
        return
    }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, task.mimeType ?: "*/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        onError("No external media player found")
    }
}

private fun authenticateVault(
    context: Context,
    isPersian: Boolean,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context as? FragmentActivity
    if (activity == null) {
        onSuccess()
        return
    }
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    val canAuth = BiometricManager.from(context).canAuthenticate(authenticators)
    if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
        // Device has no biometric or PIN configured; unlock gracefully rather than deadlocking
        onSuccess()
        return
    }

    val executor = ContextCompat.getMainExecutor(context)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                ) {
                    onError(errString.toString())
                }
            }
        }
    )

    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(if (isPersian) "احراز هویت گاوصندوق CyberMux" else "Unlock CyberMux Vault")
        .setSubtitle(if (isPersian) "برای دسترسی به فایل‌های خصوصی تأیید کنید" else "Verify your identity to view private media")
        .setAllowedAuthenticators(authenticators)
        .build()
    prompt.authenticate(info)
}
