package com.abcworld.submanager.domain.model

import com.abcworld.submanager.domain.util.FormulaEvaluator
import java.util.Calendar

data class Subscription(
    val id: Long = 0,
    val name: String,
    val amount: Double,
    val currency: String = "KRW",
    val exchangeRateToKrw: Double = 1.0,
    val billingDay: Int,
    val billingMonth: Int? = null,
    val billingCycle: BillingCycle,
    val categoryId: Long,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    // 할부 전용 필드 (billingMonth=시작월, billingDay=시작일 재사용)
    val installmentMonths: Int? = null,
    val installmentStartYear: Int? = null,
    val payOnBusinessDay: Boolean = false,
    val formula: String? = null
) {
    // 현재 날짜 기준으로 계산 (수식이 있으면 오늘 기준 재계산)
    fun amountInKrw(): Double {
        val now = Calendar.getInstance()
        return amountInKrw(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1)
    }

    fun amountInKrw(year: Int, month: Int): Double {
        val base = if (formula != null) {
            FormulaEvaluator.evaluate(formula, year, month) ?: amount
        } else amount
        return if (currency == "USD") base * exchangeRateToKrw else base
    }

    fun installmentEndYearMonth(): Pair<Int, Int>? {
        if (billingCycle != BillingCycle.INSTALLMENT) return null
        val startYear = installmentStartYear ?: return null
        val startMonth = billingMonth ?: return null
        val months = installmentMonths ?: return null
        val totalMonths = (startYear * 12 + startMonth - 1) + (months - 1)
        return Pair(totalMonths / 12, totalMonths % 12 + 1)
    }

    fun isInstallmentActiveAt(year: Int, month: Int): Boolean {
        if (billingCycle != BillingCycle.INSTALLMENT) return false
        val startYear = installmentStartYear ?: return false
        val startMonth = billingMonth ?: return false
        val months = installmentMonths ?: return false
        val current = year * 12 + month
        val start = startYear * 12 + startMonth
        val end = start + months - 1
        return current in start..end
    }
}
