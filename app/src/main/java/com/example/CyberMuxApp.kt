package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CyberMuxApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return

            val activeChannel = NotificationChannel(
                CHANNEL_DOWNLOADS_ACTIVE,
                getString(R.string.notif_channel_active_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_active_desc)
                setShowBadge(false)
            }

            val completedChannel = NotificationChannel(
                CHANNEL_DOWNLOADS_COMPLETED,
                getString(R.string.notif_channel_completed_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notif_channel_completed_desc)
            }

            manager.createNotificationChannel(activeChannel)
            manager.createNotificationChannel(completedChannel)
        }
    }

    companion object {
        const val CHANNEL_DOWNLOADS_ACTIVE = "cybermux_downloads_active"
        const val CHANNEL_DOWNLOADS_COMPLETED = "cybermux_downloads_completed"
    }
}
