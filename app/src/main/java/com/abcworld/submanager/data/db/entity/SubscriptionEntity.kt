package com.abcworld.submanager.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.abcworld.submanager.domain.model.BillingCycle
import com.abcworld.submanager.domain.model.Subscription

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val amount: Double,
    val currency: String,
    val exchangeRateToKrw: Double,
    val billingDay: Int,
    val billingMonth: Int?,
    val billingCycle: String,
    val categoryId: Long,
    val isActive: Boolean,
    val createdAt: Long,
    val installmentMonths: Int? = null,
    val installmentStartYear: Int? = null,
    val payOnBusinessDay: Boolean = false,
    val formula: String? = null
) {
    fun toDomain() = Subscription(
        id = id,
        name = name,
        amount = amount,
        currency = currency,
        exchangeRateToKrw = exchangeRateToKrw,
        billingDay = billingDay,
        billingMonth = billingMonth,
        billingCycle = BillingCycle.valueOf(billingCycle),
        categoryId = categoryId,
        isActive = isActive,
        createdAt = createdAt,
        installmentMonths = installmentMonths,
        installmentStartYear = installmentStartYear,
        payOnBusinessDay = payOnBusinessDay,
        formula = formula
    )

    companion object {
        fun fromDomain(sub: Subscription) = SubscriptionEntity(
            id = sub.id,
            name = sub.name,
            amount = sub.amount,
            currency = sub.currency,
            exchangeRateToKrw = sub.exchangeRateToKrw,
            billingDay = sub.billingDay,
            billingMonth = sub.billingMonth,
            billingCycle = sub.billingCycle.name,
            categoryId = sub.categoryId,
            isActive = sub.isActive,
            createdAt = sub.createdAt,
            installmentMonths = sub.installmentMonths,
            installmentStartYear = sub.installmentStartYear,
            payOnBusinessDay = sub.payOnBusinessDay,
            formula = sub.formula
        )
    }
}
