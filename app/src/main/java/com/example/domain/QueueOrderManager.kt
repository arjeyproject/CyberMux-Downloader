package com.example.domain

import com.example.domain.model.DownloadStatus
import com.example.domain.model.DownloadTask

/**
 * Pure, deterministic download queue coordinator logic for reordering, concurrency slot
 * allocation (1-5 concurrent downloads), and aggregate progress computation.
 */
object QueueOrderManager {

    const val MIN_CONCURRENT = 1
    const val MAX_CONCURRENT = 5

    fun reorderTask(orderedIds: List<String>, taskId: String, moveUp: Boolean): List<String> {
        val index = orderedIds.indexOf(taskId)
        if (index < 0) return orderedIds
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in orderedIds.indices) return orderedIds

        val mutable = orderedIds.toMutableList()
        val temp = mutable[index]
        mutable[index] = mutable[targetIndex]
        mutable[targetIndex] = temp
        return mutable
    }

    fun selectNextTasksToDispatch(
        allTasks: List<DownloadTask>,
        maxConcurrent: Int
    ): List<DownloadTask> {
        val clampedLimit = maxConcurrent.coerceIn(MIN_CONCURRENT, MAX_CONCURRENT)
        val runningCount = allTasks.count {
            it.status == DownloadStatus.FETCHING ||
                it.status == DownloadStatus.DOWNLOADING ||
                it.status == DownloadStatus.MERGING
        }
        val availableSlots = (clampedLimit - runningCount).coerceAtLeast(0)
        if (availableSlots == 0) return emptyList()

        return allTasks
            .filter { it.status == DownloadStatus.QUEUED }
            .sortedWith(compareBy<DownloadTask> { it.queueOrder }.thenBy { it.createdAt })
            .take(availableSlots)
    }

    fun computeAggregateProgress(tasks: List<DownloadTask>): Float {
        val active = tasks.filter { it.status.isActive }
        if (active.isEmpty()) return 0f
        val sum = active.sumOf { it.progress.coerceIn(0f, 100f).toDouble() }
        return (sum / active.size).toFloat().coerceIn(0f, 100f)
    }
}
