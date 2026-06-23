package com.abcworld.submanager.domain.util

import net.objecthunter.exp4j.ExpressionBuilder
import net.objecthunter.exp4j.function.Function as Exp4jFunction
import java.time.Year
import java.time.YearMonth

object FormulaEvaluator {
    val VARIABLES = listOf("monthDays", "yearDays", "month")

    private val CUSTOM_FUNCTIONS = arrayOf(
        object : Exp4jFunction("round", 1) {
            override fun apply(vararg args: Double) = Math.round(args[0]).toDouble()
        },
        object : Exp4jFunction("roundup", 1) {
            override fun apply(vararg args: Double) = Math.ceil(args[0])
        },
        object : Exp4jFunction("rounddown", 1) {
            override fun apply(vararg args: Double) = Math.floor(args[0])
        }
    )

    /**
     * 수식을 평가해 Double 반환. 실패 시 null.
     * 변수: monthDays(월 일수 28~31), yearDays(연도 일수 365/366), month(현재 월 1~12)
     * 추가 함수: round(반올림), roundup(올림), rounddown(내림/버림)
     * 기본 함수: abs, ceil, floor, sqrt, pow, log, log10 등 / 상수: pi, e
     */
    fun evaluate(formula: String, year: Int, month: Int): Double? {
        return try {
            val daysInMonth = YearMonth.of(year, month).lengthOfMonth().toDouble()
            val daysInYear = if (Year.isLeap(year.toLong())) 366.0 else 365.0
            // prevMonthDays는 year/month를 캡처해야 해서 evaluate 내에서 생성
            val prevMonthDaysFunc = object : Exp4jFunction("prevMonthDays", 1) {
                override fun apply(vararg args: Double): Double {
                    val n = args[0].toInt().coerceAtLeast(1)
                    return YearMonth.of(year, month).minusMonths(n.toLong()).lengthOfMonth().toDouble()
                }
            }
            ExpressionBuilder(formula)
                .functions(*CUSTOM_FUNCTIONS, prevMonthDaysFunc)
                .variables("monthDays", "yearDays", "month")
                .build()
                .setVariable("monthDays", daysInMonth)
                .setVariable("yearDays", daysInYear)
                .setVariable("month", month.toDouble())
                .evaluate()
                .takeIf { it.isFinite() }
        } catch (e: Exception) {
            null
        }
    }

    fun isFormula(text: String): Boolean =
        text.replace(",", "").toDoubleOrNull() == null && text.isNotBlank()
}
