package com.abcworld.submanager

import android.app.Application
import com.abcworld.submanager.data.db.AppDatabase
import com.abcworld.submanager.data.network.ExchangeRateRepository
import com.abcworld.submanager.data.network.HolidayRepository
import com.abcworld.submanager.data.repository.CategoryRepository
import com.abcworld.submanager.data.repository.SubscriptionRepository
import com.abcworld.submanager.notification.NotificationScheduler

class SubManagerApplication : Application() {
    val database by lazy { AppDatabase.getInstance(this) }
    val subscriptionRepository by lazy { SubscriptionRepository(database.subscriptionDao()) }
    val categoryRepository by lazy { CategoryRepository(database.categoryDao()) }
    val exchangeRateRepository by lazy { ExchangeRateRepository() }
    val holidayRepository by lazy { HolidayRepository(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationScheduler.createNotificationChannel(this)
        NotificationScheduler.scheduleDailyCheck(this)
    }
}
