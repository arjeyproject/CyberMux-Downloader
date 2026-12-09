package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.DownloadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    @Query(
        """
        SELECT * FROM downloads
        WHERE status IN ('QUEUED', 'FETCHING', 'DOWNLOADING', 'MERGING', 'PAUSED', 'FAILED')
        ORDER BY queue_order ASC, created_at ASC
        """
    )
    fun observeActiveQueue(): Flow<List<DownloadEntity>>

    @Query(
        """
        SELECT * FROM downloads
        WHERE status = 'COMPLETED' AND is_vault = 0
        ORDER BY completed_at DESC, created_at DESC
        """
    )
    fun observeCompletedHistory(): Flow<List<DownloadEntity>>

    @Query(
        """
        SELECT * FROM downloads
        WHERE status = 'COMPLETED' AND is_vault = 1
        ORDER BY completed_at DESC, created_at DESC
        """
    )
    fun observeVaultItems(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE status = 'QUEUED' ORDER BY queue_order ASC, created_at ASC")
    suspend fun getQueuedTasks(): List<DownloadEntity>

    @Query(
        """
        SELECT COUNT(*) FROM downloads
        WHERE status IN ('FETCHING', 'DOWNLOADING', 'MERGING')
        """
    )
    suspend fun countRunningTasks(): Int

    @Query("SELECT COALESCE(MAX(queue_order), 0) FROM downloads")
    suspend fun getMaxQueueOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DownloadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<DownloadEntity>)

    @Update
    suspend fun update(entity: DownloadEntity)

    @Query(
        """
        UPDATE downloads
        SET status = :status,
            progress = :progress,
            speed_bytes_per_sec = :speedBytesPerSec,
            eta_seconds = :etaSeconds,
            total_bytes = CASE WHEN :totalBytes > 0 THEN :totalBytes ELSE total_bytes END,
            downloaded_bytes = CASE WHEN :downloadedBytes > 0 THEN :downloadedBytes ELSE downloaded_bytes END,
            error_message = NULL
        WHERE id = :id
        """
    )
    suspend fun updateProgress(
        id: String,
        status: String,
        progress: Float,
        speedBytesPerSec: Long,
        etaSeconds: Long,
        totalBytes: Long,
        downloadedBytes: Long
    )

    @Query(
        """
        UPDATE downloads
        SET status = :status,
            error_message = :errorMessage,
            speed_bytes_per_sec = 0,
            eta_seconds = 0
        WHERE id = :id
        """
    )
    suspend fun updateStatus(id: String, status: String, errorMessage: String? = null)

    @Query(
        """
        UPDATE downloads
        SET status = 'COMPLETED',
            progress = 100.0,
            speed_bytes_per_sec = 0,
            eta_seconds = 0,
            file_path = :filePath,
            content_uri = :contentUri,
            mime_type = :mimeType,
            total_bytes = CASE WHEN :finalBytes > 0 THEN :finalBytes ELSE total_bytes END,
            downloaded_bytes = CASE WHEN :finalBytes > 0 THEN :finalBytes ELSE downloaded_bytes END,
            completed_at = :completedAt,
            error_message = NULL
        WHERE id = :id
        """
    )
    suspend fun markCompleted(
        id: String,
        filePath: String?,
        contentUri: String?,
        mimeType: String?,
        finalBytes: Long,
        completedAt: Long
    )

    @Query("UPDATE downloads SET queue_order = :queueOrder WHERE id = :id")
    suspend fun updateQueueOrder(id: String, queueOrder: Int)

    @Transaction
    suspend fun reorderQueue(orderedIds: List<String>) {
        orderedIds.forEachIndexed { index, taskId ->
            updateQueueOrder(taskId, index)
        }
    }

    @Query("UPDATE downloads SET is_vault = :isVault WHERE id = :id")
    suspend fun updateVaultFlag(id: String, isVault: Boolean)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM downloads WHERE status = 'COMPLETED' AND is_vault = 0")
    suspend fun clearCompletedHistory()

    @Query(
        """
        UPDATE downloads
        SET status = 'PAUSED', speed_bytes_per_sec = 0, eta_seconds = 0
        WHERE status IN ('FETCHING', 'DOWNLOADING', 'MERGING')
        """
    )
    suspend fun pauseInterruptedDownloads()
}
