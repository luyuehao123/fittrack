package com.fittrack

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat

object NotificationHelper {
    const val CHANNEL_ID = "fittrack_ai"
    private var notifyId = 1000

    fun createChannels(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, "AI 训练评价", NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "训练完成后的AI分析结果" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(context: Context, title: String, text: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(notifyId++, notification)
    }
}
