package com.example.data.repository

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.core.MediaStoreExporter
import com.example.core.UrlParser
import com.example.core.YoutubeDlManager
import com.example.data.local.PreferencesRepository
import com.example.data.local.dao.DownloadDao
import com.example.data.local.entity.DownloadEntity
import com.example.data.local.entity.toDomain
import com.example.domain.model.DownloadRequestConfig
import com.example.domain.model.DownloadStatus
import com.example.domain.model.DownloadTask
import com.example.service.DownloadForegroundService
import com.example.service.DownloadQueueWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class DownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadDao: DownloadDao,
    private val preferencesRepository: PreferencesRepository,
    private val mediaStoreExporter: MediaStoreExporter,
    private val youtubeDlManager: YoutubeDlManager,
    private val workManager: WorkManager,
    private val json: Json
) {
    val activeQueue: Flow<List<DownloadTask>> = downloadDao.observeActiveQueue()
        .map { list -> list.map { it.toDomain() } }

    val completedHistory: Flow<List<DownloadTask>> = downloadDao.observeCompletedHistory()
        .map { list -> list.map { it.toDomain() } }

    val vaultItems: Flow<List<DownloadTask>> = downloadDao.observeVaultItems()
        .map { list -> list.map { it.toDomain() } }

    private val _speedHistory = MutableStateFlow<Map<String, List<Long>>>(emptyMap())
    val speedHistory: StateFlow<Map<String, List<Long>>> = _speedHistory.asStateFlow()

    fun recordSpeedSample(taskId: String, speedBytesPerSec: Long) {
        if (speedBytesPerSec <= 0L) return
        _speedHistory.update { current ->
            val samples = (current[taskId].orEmpty() + speedBytesPerSec).takeLast(MAX_SPARKLINE_SAMPLES)
            current + (taskId to samples)
        }
    }

    fun clearSpeedSamples(taskId: String) {
        _speedHistory.update { it - taskId }
    }

    suspend fun enqueueDownload(config: DownloadRequestConfig): String {
        val prefs = preferencesRepository.getSnapshot()
        val taskId = UUID.randomUUID().toString()
        val nextOrder = downloadDao.getMaxQueueOrder() + 1
        val platform = UrlParser.detectPlatform(config.url)
        val mergedConfig = config.copy(
            isIncognito = config.isIncognito || prefs.incognitoMode
        )

        val entity = DownloadEntity(
            id = taskId,
            url = mergedConfig.url,
            title = mergedConfig.title.ifBlank { UrlParser.sanitizeFileName(mergedConfig.url, "Queued Media") },
            uploader = mergedConfig.uploader.ifBlank { platform.displayName },
            thumbnailUrl = mergedConfig.thumbnailUrl,
            platform = platform.name,
            status = DownloadStatus.QUEUED.name,
            progress = 0f,
            speedBytesPerSec = 0L,
            etaSeconds = 0L,
            totalBytes = 0L,
            downloadedBytes = 0L,
            filePath = null,
            contentUri = null,
            mimeType = null,
            formatLabel = mergedConfig.customFormatId?.let { "Format #$it" } ?: mergedConfig.preset.label,
            errorMessage = null,
            isVault = mergedConfig.saveToVault,
            isNsfwBlurred = prefs.nsfwBlurMask || mergedConfig.isNsfwHint,
            queueOrder = nextOrder,
            createdAt = System.currentTimeMillis(),
            completedAt = null,
            configJson = json.encodeToString(mergedConfig)
        )

        downloadDao.insert(entity)
        triggerQueueProcessing()
        return taskId
    }

    suspend fun enqueueBatch(configs: List<DownloadRequestConfig>): List<String> {
        if (configs.isEmpty()) return emptyList()
        val prefs = preferencesRepository.getSnapshot()
        var nextOrder = downloadDao.getMaxQueueOrder() + 1
        val now = System.currentTimeMillis()
        val entities = configs.map { raw ->
            val merged = raw.copy(isIncognito = raw.isIncognito || prefs.incognitoMode)
            val platform = UrlParser.detectPlatform(merged.url)
            DownloadEntity(
                id = UUID.randomUUID().toString(),
                url = merged.url,
                title = merged.title.ifBlank { "Queued Media" },
                uploader = merged.uploader.ifBlank { platform.displayName },
                thumbnailUrl = merged.thumbnailUrl,
                platform = platform.name,
                status = DownloadStatus.QUEUED.name,
                progress = 0f,
                speedBytesPerSec = 0L,
                etaSeconds = 0L,
                totalBytes = 0L,
                downloadedBytes = 0L,
                filePath = null,
                contentUri = null,
                mimeType = null,
                formatLabel = merged.customFormatId?.let { "Format #$it" } ?: merged.preset.label,
                errorMessage = null,
                isVault = merged.saveToVault,
                isNsfwBlurred = prefs.nsfwBlurMask || merged.isNsfwHint,
                queueOrder = nextOrder++,
                createdAt = now,
                completedAt = null,
                configJson = json.encodeToString(merged)
            )
        }
        downloadDao.insertAll(entities)
        triggerQueueProcessing()
        return entities.map { it.id }
    }

    suspend fun pauseDownload(taskId: String) {
        youtubeDlManager.cancelProcess(taskId)
        downloadDao.updateStatus(taskId, DownloadStatus.PAUSED.name, null)
        clearSpeedSamples(taskId)
        sendServiceAction(DownloadForegroundService.ACTION_PAUSE_TASK, taskId)
    }

    suspend fun resumeDownload(taskId: String) {
        downloadDao.updateStatus(taskId, DownloadStatus.QUEUED.name, null)
        triggerQueueProcessing()
    }

    suspend fun retryDownload(taskId: String) {
        downloadDao.updateProgress(
            id = taskId,
            status = DownloadStatus.QUEUED.name,
            progress = 0f,
            speedBytesPerSec = 0L,
            etaSeconds = 0L,
            totalBytes = 0L,
            downloadedBytes = 0L
        )
        triggerQueueProcessing()
    }

    suspend fun cancelDownload(taskId: String) {
        youtubeDlManager.cancelProcess(taskId)
        downloadDao.deleteById(taskId)
        mediaStoreExporter.cleanupTempWorkspace(taskId)
        clearSpeedSamples(taskId)
        sendServiceAction(DownloadForegroundService.ACTION_CANCEL_TASK, taskId)
    }

    suspend fun reorderQueue(orderedTaskIds: List<String>) {
        downloadDao.reorderQueue(orderedTaskIds)
    }

    suspend fun deleteDownload(taskId: String, deleteFile: Boolean) {
        val entity = downloadDao.getById(taskId)
        if (deleteFile && entity != null) {
            mediaStoreExporter.deleteExportedMedia(
                filePath = entity.filePath,
                contentUri = entity.contentUri,
                isVault = entity.isVault
            )
        }
        downloadDao.deleteById(taskId)
        clearSpeedSamples(taskId)
    }

    suspend fun clearCompletedHistory() {
        downloadDao.clearCompletedHistory()
    }

    fun decodeConfig(configJson: String): DownloadRequestConfig? =
        runCatching { json.decodeFromString<DownloadRequestConfig>(configJson) }.getOrNull()

    fun triggerQueueProcessing() {
        val intent = Intent(context, DownloadForegroundService::class.java).apply {
            action = DownloadForegroundService.ACTION_START_QUEUE
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onFailure {
            // Fallback to WorkManager if foreground launch is restricted by OS background policy
            scheduleRecoveryWork()
        }
    }

    fun scheduleRecoveryWork() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<DownloadQueueWorker>()
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniqueWork(
            DownloadQueueWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    private fun sendServiceAction(action: String, taskId: String) {
        val intent = Intent(context, DownloadForegroundService::class.java).apply {
            this.action = action
            putExtra(DownloadForegroundService.EXTRA_TASK_ID, taskId)
        }
        runCatching { context.startService(intent) }
    }

    companion object {
        private const val MAX_SPARKLINE_SAMPLES = 24
    }
}
