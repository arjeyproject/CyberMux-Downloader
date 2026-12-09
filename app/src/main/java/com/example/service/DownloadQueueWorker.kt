package com.example.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.dao.DownloadDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * WorkManager coordinator that safely resumes queued downloads once network connectivity
 * returns or if the ForegroundService was deferred by OS background restrictions.
 */
@HiltWorker
class DownloadQueueWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val downloadDao: DownloadDao
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val pending = downloadDao.getQueuedTasks()
        if (pending.isEmpty()) return Result.success()

        return runCatching {
            val intent = Intent(appContext, DownloadForegroundService::class.java).apply {
                action = DownloadForegroundService.ACTION_START_QUEUE
            }
            ContextCompat.startForegroundService(appContext, intent)
            Result.success()
        }.getOrElse {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "cybermux_download_queue_worker"
        private const val MAX_RETRIES = 3
    }
}
