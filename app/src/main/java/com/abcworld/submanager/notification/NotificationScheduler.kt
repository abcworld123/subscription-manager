package com.abcworld.submanager.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

object NotificationScheduler {
    fun createNotificationChannel(context: Context) {
        val channel = NotificationChannel(
            NotificationWorker.CHANNEL_ID,
            "구독 결제 알림",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "다가오는 구독 결제일을 알려드립니다"
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    fun scheduleDailyCheck(context: Context) {
        val request = PeriodicWorkRequestBuilder<NotificationWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().build())
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "subscription_daily_check",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
