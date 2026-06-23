package com.abcworld.submanager.notification

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.abcworld.submanager.SubManagerApplication
import com.abcworld.submanager.domain.model.BillingCycle
import com.abcworld.submanager.domain.model.Subscription
import kotlinx.coroutines.flow.first
import java.util.Calendar

class NotificationWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as SubManagerApplication
        val subscriptions = app.subscriptionRepository.getAll().first()
        val calendar = Calendar.getInstance()
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
        val currentMonth = calendar.get(Calendar.MONTH) + 1

        val upcoming = subscriptions.filter { sub ->
            val daysUntil = daysUntilBilling(sub, currentDay, currentMonth)
            daysUntil in 0..3
        }

        if (upcoming.isNotEmpty()) {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            upcoming.forEach { sub ->
                val daysUntil = daysUntilBilling(sub, currentDay, currentMonth)
                val message = when (daysUntil) {
                    0 -> "${sub.name} 결제일입니다"
                    1 -> "${sub.name} 결제 D-1"
                    else -> "${sub.name} 결제 D-$daysUntil"
                }
                val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("구독 결제 알림")
                    .setContentText(message)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .build()
                manager.notify(sub.id.toInt(), notification)
            }
        }

        return Result.success()
    }

    private fun daysUntilBilling(sub: Subscription, currentDay: Int, currentMonth: Int): Int {
        val now = Calendar.getInstance()
        val currentYear = now.get(Calendar.YEAR)
        return when (sub.billingCycle) {
            BillingCycle.MONTHLY -> {
                val diff = sub.billingDay - currentDay
                if (diff < 0) Int.MAX_VALUE else diff
            }
            BillingCycle.QUARTERLY, BillingCycle.SEMI_ANNUAL -> {
                daysUntilPeriodicBilling(sub, if (sub.billingCycle == BillingCycle.QUARTERLY) 3 else 6)
            }
            BillingCycle.YEARLY -> {
                val billingMonth = sub.billingMonth ?: return Int.MAX_VALUE
                val targetCal = Calendar.getInstance().apply {
                    set(currentYear, billingMonth - 1, sub.billingDay)
                    if (before(now)) add(Calendar.YEAR, 1)
                }
                ((targetCal.timeInMillis - now.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
            }
            BillingCycle.INSTALLMENT -> {
                if (!sub.isInstallmentActiveAt(currentYear, currentMonth)) return Int.MAX_VALUE
                val diff = sub.billingDay - currentDay
                if (diff < 0) Int.MAX_VALUE else diff
            }
        }
    }

    private fun daysUntilPeriodicBilling(sub: Subscription, intervalMonths: Int): Int {
        val startMonth = sub.billingMonth ?: return Int.MAX_VALUE
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val candidates = mutableListOf<Calendar>()
        repeat(2) { yearOffset ->
            var m = startMonth
            while (m <= 12) {
                candidates.add(Calendar.getInstance().apply {
                    set(year + yearOffset, m - 1, sub.billingDay, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                })
                m += intervalMonths
            }
        }
        val next = candidates.filter { !it.before(now) }.minByOrNull { it.timeInMillis }
            ?: return Int.MAX_VALUE
        return ((next.timeInMillis - now.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
    }

    companion object {
        const val CHANNEL_ID = "subscription_reminder"
    }
}
