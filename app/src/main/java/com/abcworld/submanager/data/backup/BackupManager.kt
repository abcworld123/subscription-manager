package com.abcworld.submanager.data.backup

import com.abcworld.submanager.domain.model.BillingCycle
import com.abcworld.submanager.domain.model.Category
import com.abcworld.submanager.domain.model.Subscription
import com.google.gson.Gson

data class BackupData(
    val version: Int = 1,
    val categories: List<CategoryBackup>,
    val subscriptions: List<SubscriptionBackup>
)

data class CategoryBackup(val id: Long, val name: String, val colorHex: String)

data class SubscriptionBackup(
    val id: Long,
    val name: String,
    val amount: Double,
    val currency: String,
    val exchangeRateToKrw: Double,
    val billingDay: Int,
    val billingMonth: Int?,
    val billingCycle: String,
    val categoryId: Long,
    val installmentMonths: Int?,
    val installmentStartYear: Int?,
    val payOnBusinessDay: Boolean,
    val formula: String?
)

object BackupManager {
    private val gson = Gson()

    fun toJson(categories: List<Category>, subscriptions: List<Subscription>): String {
        val data = BackupData(
            categories = categories.map { CategoryBackup(it.id, it.name, it.colorHex) },
            subscriptions = subscriptions.map {
                SubscriptionBackup(
                    id = it.id,
                    name = it.name,
                    amount = it.amount,
                    currency = it.currency,
                    exchangeRateToKrw = it.exchangeRateToKrw,
                    billingDay = it.billingDay,
                    billingMonth = it.billingMonth,
                    billingCycle = it.billingCycle.name,
                    categoryId = it.categoryId,
                    installmentMonths = it.installmentMonths,
                    installmentStartYear = it.installmentStartYear,
                    payOnBusinessDay = it.payOnBusinessDay,
                    formula = it.formula
                )
            }
        )
        return gson.toJson(data)
    }

    fun fromJson(json: String): BackupData = gson.fromJson(json, BackupData::class.java)

    fun toSubscription(sub: SubscriptionBackup, newCategoryId: Long): Subscription =
        Subscription(
            id = 0,
            name = sub.name,
            amount = sub.amount,
            currency = sub.currency,
            exchangeRateToKrw = sub.exchangeRateToKrw,
            billingDay = sub.billingDay,
            billingMonth = sub.billingMonth,
            billingCycle = BillingCycle.valueOf(sub.billingCycle),
            categoryId = newCategoryId,
            installmentMonths = sub.installmentMonths,
            installmentStartYear = sub.installmentStartYear,
            payOnBusinessDay = sub.payOnBusinessDay,
            formula = sub.formula
        )
}
