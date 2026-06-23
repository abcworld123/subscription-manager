package com.abcworld.submanager.ui.util

import com.abcworld.submanager.domain.model.Subscription
import com.abcworld.submanager.domain.util.FormulaEvaluator
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

private val krwFormatter = NumberFormat.getNumberInstance(Locale.KOREA)

fun Subscription.formatAmountDisplay(): String {
    val now = Calendar.getInstance()
    return formatAmountDisplay(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1)
}

fun Subscription.formatAmountDisplay(year: Int, month: Int): String {
    val base = if (formula != null) {
        FormulaEvaluator.evaluate(formula, year, month) ?: amount
    } else amount

    return if (currency == "USD") {
        val usdStr = if (amount == amount.toLong().toDouble()) "$${amount.toLong()}"
                     else "$${String.format("%.2f", amount)}"
        val krw = (base * exchangeRateToKrw).toLong()
        "$usdStr (₩${krwFormatter.format(krw)})"
    } else {
        "₩${krwFormatter.format(base.toLong())}"
    }
}
