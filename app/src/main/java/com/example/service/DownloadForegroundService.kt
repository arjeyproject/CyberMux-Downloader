package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.CyberMuxApp
import com.example.MainActivity
import com.example.R
import com.example.core.YoutubeDlManager
import com.example.data.local.PreferencesRepository
import com.example.data.local.dao.DownloadDao
import com.example.data.local.entity.DownloadEntity
import com.example.data.repository.DownloadRepository
import com.example.domain.model.DownloadStatus
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@AndroidEntryPoint
class DownloadForegroundService : Service() {

    @Inject
    lateinit var downloadDao: DownloadDao

    @Inject
    lateinit var downloadRepository: DownloadRepository

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    @Inject
    lateinit var youtubeDlManager: YoutubeDlManager

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Uncaught download service coroutine error", throwable)
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    private val dispatchMutex = Mutex()
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val liveSummaries = ConcurrentHashMap<String, ActiveNotificationSnapshot>()

    @Volatile
    private var isForegroundStarted = false

    private data class ActiveNotificationSnapshot(
        val taskId: String,
        val title: String,
        val progress: Int,
        val speedBytesPerSec: Long,
        val etaSeconds: Long,
        val isMerging: Boolean
    )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureForegroundNotification()

        when (intent?.action) {
            ACTION_PAUSE_TASK -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID)
                if (!taskId.isNullOrBlank()) {
                    handlePauseTask(taskId)
                }
            }
            ACTION_CANCEL_TASK -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID)
                if (!taskId.isNullOrBlank()) {
                    handleCancelTask(taskId)
                }
            }
            ACTION_PAUSE_ALL -> handlePauseAll()
            else -> scheduleNextTasks()
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        activeJobs.keys.forEach { taskId ->
            youtubeDlManager.cancelProcess(taskId)
        }
        activeJobs.clear()
        liveSummaries.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureForegroundNotification() {
        if (isForegroundStarted) return
        val notification = buildAggregateNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID_FOREGROUND,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID_FOREGROUND, notification)
        }
        isForegroundStarted = true
    }

    private fun scheduleNextTasks() {
        serviceScope.launch {
            dispatchMutex.withLock {
                val maxConcurrent = preferencesRepository.getSnapshot().concurrentDownloads.coerceIn(1, 5)
                val availableSlots = (maxConcurrent - activeJobs.size).coerceAtLeast(0)
                if (availableSlots == 0) return@withLock

                val queued = downloadDao.getQueuedTasks().take(availableSlots)
                if (queued.isEmpty() && activeJobs.isEmpty()) {
                    stopServiceGracefully()
                    return@withLock
                }

                queued.forEach { entity ->
                    if (!activeJobs.containsKey(entity.id)) {
                        startTaskJob(entity)
                    }
                }
            }
        }
    }

    private fun startTaskJob(entity: DownloadEntity) {
        val job = serviceScope.launch {
            val config = downloadRepository.decodeConfig(entity.configJson)
            if (config == null) {
                downloadDao.updateStatus(entity.id, DownloadStatus.FAILED.name, "Invalid download configuration")
                return@launch
            }

            liveSummaries[entity.id] = ActiveNotificationSnapshot(
                taskId = entity.id,
                title = entity.title,
                progress = 0,
                speedBytesPerSec = 0L,
                etaSeconds = 0L,
                isMerging = false
            )
            downloadDao.updateStatus(entity.id, DownloadStatus.DOWNLOADING.name, null)
            updateForegroundNotification()

            var lastUpdateMs = 0L

            try {
                val result = youtubeDlManager.executeDownload(
                    taskId = entity.id,
                    config = config
                ) { progressUpdate ->
                    val now = System.currentTimeMillis()
                    if (now - lastUpdateMs >= PROGRESS_THROTTLE_MS || progressUpdate.isMerging) {
                        lastUpdateMs = now
                        val status = if (progressUpdate.isMerging) {
                            DownloadStatus.MERGING
                        } else {
                            DownloadStatus.DOWNLOADING
                        }
                        liveSummaries[entity.id] = ActiveNotificationSnapshot(
                            taskId = entity.id,
                            title = entity.title,
                            progress = progressUpdate.progressPercent.toInt().coerceIn(0, 100),
                            speedBytesPerSec = progressUpdate.speedBytesPerSec,
                            etaSeconds = progressUpdate.etaSeconds,
                            isMerging = progressUpdate.isMerging
                        )
                        downloadRepository.recordSpeedSample(entity.id, progressUpdate.speedBytesPerSec)
                        serviceScope.launch {
                            downloadDao.updateProgress(
                                id = entity.id,
                                status = status.name,
                                progress = progressUpdate.progressPercent,
                                speedBytesPerSec = progressUpdate.speedBytesPerSec,
                                etaSeconds = progressUpdate.etaSeconds,
                                totalBytes = progressUpdate.totalBytes,
                                downloadedBytes = progressUpdate.downloadedBytes
                            )
                            updateForegroundNotification()
                        }
                    }
                }

                result.onSuccess { exported ->
                    if (config.isIncognito && !config.saveToVault) {
                        // Incognito mode: file saved to storage, history record purged
                        downloadDao.deleteById(entity.id)
                    } else {
                        downloadDao.markCompleted(
                            id = entity.id,
                            filePath = exported.filePath,
                            contentUri = exported.contentUri,
                            mimeType = exported.mimeType,
                            finalBytes = exported.sizeBytes,
                            completedAt = System.currentTimeMillis()
                        )
                    }
                    postCompletionNotification(entity.title, isSuccess = true, detail = null)
                }.onFailure { error ->
                    val current = downloadDao.getById(entity.id)
                    if (current != null && current.status != DownloadStatus.PAUSED.name) {
                        val reason = error.message ?: "Download failed"
                        downloadDao.updateStatus(entity.id, DownloadStatus.FAILED.name, reason)
                        postCompletionNotification(entity.title, isSuccess = false, detail = reason)
                    }
                }
            } catch (_: CancellationException) {
                // Task paused or cancelled cleanly
            } finally {
                activeJobs.remove(entity.id)
                liveSummaries.remove(entity.id)
                downloadRepository.clearSpeedSamples(entity.id)
                updateForegroundNotification()
                scheduleNextTasks()
            }
        }
        activeJobs[entity.id] = job
    }

    private fun handlePauseTask(taskId: String) {
        youtubeDlManager.cancelProcess(taskId)
        activeJobs.remove(taskId)?.cancel()
        liveSummaries.remove(taskId)
        serviceScope.launch {
            downloadDao.updateStatus(taskId, DownloadStatus.PAUSED.name, null)
            updateForegroundNotification()
            scheduleNextTasks()
        }
    }

    private fun handleCancelTask(taskId: String) {
        youtubeDlManager.cancelProcess(taskId)
        activeJobs.remove(taskId)?.cancel()
        liveSummaries.remove(taskId)
        serviceScope.launch {
            downloadDao.deleteById(taskId)
            updateForegroundNotification()
            scheduleNextTasks()
        }
    }

    private fun handlePauseAll() {
        val ids = activeJobs.keys.toList()
        ids.forEach { taskId ->
            youtubeDlManager.cancelProcess(taskId)
            activeJobs.remove(taskId)?.cancel()
            liveSummaries.remove(taskId)
        }
        serviceScope.launch {
            downloadDao.pauseInterruptedDownloads()
            stopServiceGracefully()
        }
    }

    private fun stopServiceGracefully() {
        isForegroundStarted = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateForegroundNotification() {
        if (!isForegroundStarted) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID_FOREGROUND, buildAggregateNotification())
    }

    private fun buildAggregateNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val primary = liveSummaries.values.firstOrNull()
        val activeCount = liveSummaries.size

        val title = when {
            primary == null -> getString(R.string.app_name)
            activeCount > 1 -> "${primary.title} (+${activeCount - 1})"
            else -> primary.title
        }

        val contentText = when {
            primary == null -> "Preparing download queue..."
            primary.isMerging -> "Merging streams with FFmpeg..."
            else -> buildString {
                append("${primary.progress}%")
                if (primary.speedBytesPerSec > 0L) {
                    append(" • ${YoutubeDlManager.formatBytes(primary.speedBytesPerSec)}/s")
                }
                if (primary.etaSeconds > 0L) {
                    append(" • ETA ${formatEta(primary.etaSeconds)}")
                }
            }
        }

        val builder = NotificationCompat.Builder(this, CyberMuxApp.CHANNEL_DOWNLOADS_ACTIVE)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (primary == null || primary.isMerging || primary.progress == 0) {
            builder.setProgress(100, primary?.progress ?: 0, true)
        } else {
            builder.setProgress(100, primary.progress, false)
        }

        if (primary != null) {
            val pauseIntent = PendingIntent.getService(
                this,
                REQUEST_CODE_PAUSE,
                Intent(this, DownloadForegroundService::class.java).apply {
                    action = ACTION_PAUSE_TASK
                    putExtra(EXTRA_TASK_ID, primary.taskId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val cancelIntent = PendingIntent.getService(
                this,
                REQUEST_CODE_CANCEL,
                Intent(this, DownloadForegroundService::class.java).apply {
                    action = ACTION_CANCEL_TASK
                    putExtra(EXTRA_TASK_ID, primary.taskId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_pause, "Pause", pauseIntent)
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelIntent)
        }

        return builder.build()
    }

    private fun postCompletionNotification(title: String, isSuccess: Boolean, detail: String?) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val openAppIntent = PendingIntent.getActivity(
            this,
            title.hashCode(),
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CyberMuxApp.CHANNEL_DOWNLOADS_COMPLETED)
            .setSmallIcon(
                if (isSuccess) android.R.drawable.stat_sys_download_done
                else android.R.drawable.stat_notify_error
            )
            .setContentTitle(if (isSuccess) "Download Complete" else "Download Failed")
            .setContentText(detail?.take(140) ?: title)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        manager.notify(title.hashCode().and(0x7FFFFFFF) + 2000, notification)
    }

    private fun formatEta(seconds: Long): String {
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    companion object {
        private const val TAG = "DownloadFgService"
        private const val NOTIFICATION_ID_FOREGROUND = 1042
        private const val REQUEST_CODE_PAUSE = 2001
        private const val REQUEST_CODE_CANCEL = 2002
        private const val PROGRESS_THROTTLE_MS = 450L

        const val ACTION_START_QUEUE = "com.example.action.START_QUEUE"
        const val ACTION_PAUSE_TASK = "com.example.action.PAUSE_TASK"
        const val ACTION_CANCEL_TASK = "com.example.action.CANCEL_TASK"
        const val ACTION_PAUSE_ALL = "com.example.action.PAUSE_ALL"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
