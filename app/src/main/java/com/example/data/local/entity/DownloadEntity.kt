package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.DownloadStatus
import com.example.domain.model.DownloadTask
import com.example.domain.model.PlatformType

@Entity(
    tableName = "downloads",
    indices = [
        Index(value = ["status"]),
        Index(value = ["is_vault"]),
        Index(value = ["queue_order"])
    ]
)
data class DownloadEntity(
    @PrimaryKey
    val id: String,
    val url: String,
    val title: String,
    val uploader: String,
    @ColumnInfo(name = "thumbnail_url")
    val thumbnailUrl: String?,
    val platform: String,
    val status: String,
    val progress: Float,
    @ColumnInfo(name = "speed_bytes_per_sec")
    val speedBytesPerSec: Long,
    @ColumnInfo(name = "eta_seconds")
    val etaSeconds: Long,
    @ColumnInfo(name = "total_bytes")
    val totalBytes: Long,
    @ColumnInfo(name = "downloaded_bytes")
    val downloadedBytes: Long,
    @ColumnInfo(name = "file_path")
    val filePath: String?,
    @ColumnInfo(name = "content_uri")
    val contentUri: String?,
    @ColumnInfo(name = "mime_type")
    val mimeType: String?,
    @ColumnInfo(name = "format_label")
    val formatLabel: String,
    @ColumnInfo(name = "error_message")
    val errorMessage: String?,
    @ColumnInfo(name = "is_vault")
    val isVault: Boolean,
    @ColumnInfo(name = "is_nsfw_blurred")
    val isNsfwBlurred: Boolean,
    @ColumnInfo(name = "queue_order")
    val queueOrder: Int,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long?,
    @ColumnInfo(name = "config_json")
    val configJson: String
)

fun DownloadEntity.toDomain(): DownloadTask = DownloadTask(
    id = id,
    url = url,
    title = title,
    uploader = uploader,
    thumbnailUrl = thumbnailUrl,
    platform = runCatching { PlatformType.valueOf(platform) }.getOrDefault(PlatformType.UNIVERSAL),
    status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.QUEUED),
    progress = progress,
    speedBytesPerSec = speedBytesPerSec,
    etaSeconds = etaSeconds,
    totalBytes = totalBytes,
    downloadedBytes = downloadedBytes,
    filePath = filePath,
    contentUri = contentUri,
    mimeType = mimeType,
    formatLabel = formatLabel,
    errorMessage = errorMessage,
    isVault = isVault,
    isNsfwBlurred = isNsfwBlurred,
    queueOrder = queueOrder,
    createdAt = createdAt,
    completedAt = completedAt,
    configJson = configJson
)

fun DownloadTask.toEntity(): DownloadEntity = DownloadEntity(
    id = id,
    url = url,
    title = title,
    uploader = uploader,
    thumbnailUrl = thumbnailUrl,
    platform = platform.name,
    status = status.name,
    progress = progress,
    speedBytesPerSec = speedBytesPerSec,
    etaSeconds = etaSeconds,
    totalBytes = totalBytes,
    downloadedBytes = downloadedBytes,
    filePath = filePath,
    contentUri = contentUri,
    mimeType = mimeType,
    formatLabel = formatLabel,
    errorMessage = errorMessage,
    isVault = isVault,
    isNsfwBlurred = isNsfwBlurred,
    queueOrder = queueOrder,
    createdAt = createdAt,
    completedAt = completedAt,
    configJson = configJson
)
