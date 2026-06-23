package com.abcworld.submanager.ui.dashboard

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abcworld.submanager.SubManagerApplication
import com.abcworld.submanager.domain.model.BillingCycle
import com.abcworld.submanager.domain.model.Category
import com.abcworld.submanager.domain.model.Subscription
import kotlinx.coroutines.flow.*
import java.util.Calendar
import androidx.core.content.edit

data class CategorySpending(
    val category: Category,
    val monthlyAmount: Double,
)

data class MonthlyPayment(
    val subscription: Subscription,
    val category: Category?,
    val daysUntilBilling: Int? = null,  // 7일 이내면 값, 초과/해당없음이면 null
)

data class DashboardUiState(
    val monthlyTotal: Double = 0.0,
    val yearlyTotal: Double = 0.0,
    val spentThisMonth: List<MonthlyPayment> = emptyList(),
    val spentTotal: Double = 0.0,
    val remainingThisMonth: List<MonthlyPayment> = emptyList(),
    val remainingTotal: Double = 0.0,
    val categorySpending: List<CategorySpending> = emptyList(),
    val availableCategories: List<Category> = emptyList(),
    val selectedCategoryIds: Set<Long>? = null,  // null=전체선택, emptySet=전체해제
    val includeInstallment: Boolean = true,
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SubManagerApplication
    private val prefs = application.getSharedPreferences("dashboard_prefs", Context.MODE_PRIVATE)

    private val _selectedCategoryIds = MutableStateFlow(
        when (val saved = prefs.getString("category_filter", "all")) {
            "all", null -> null
            "" -> emptySet()
            else -> saved.split(",").mapNotNull { it.toLongOrNull() }.toSet()
        }
    )
    private val _includeInstallment = MutableStateFlow(prefs.getBoolean("include_installment", true))

    fun toggleIncludeInstallment() {
        val new = !_includeInstallment.value
        _includeInstallment.value = new
        prefs.edit { putBoolean("include_installment", new) }
    }

    fun toggleCategoryFilter(categoryId: Long, allCategoryIds: Set<Long>) {
        _selectedCategoryIds.update { current ->
            val effectiveCurrent = current ?: allCategoryIds
            val next = if (categoryId in effectiveCurrent) effectiveCurrent - categoryId
                       else effectiveCurrent + categoryId
            if (next.size == allCategoryIds.size) null else next
        }
        saveCategoryFilter(_selectedCategoryIds.value)
    }

    fun selectAllCategories() {
        _selectedCategoryIds.value = null
        saveCategoryFilter(null)
    }

    fun deselectAllCategories() {
        _selectedCategoryIds.value = emptySet()
        saveCategoryFilter(emptySet())
    }

    private fun saveCategoryFilter(ids: Set<Long>?) {
        val value = when {
            ids == null -> "all"
            ids.isEmpty() -> ""
            else -> ids.joinToString(",")
        }
        prefs.edit { putString("category_filter", value)}
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        app.subscriptionRepository.getAll(),
        app.categoryRepository.getAll(),
        _selectedCategoryIds,
        _includeInstallment
    ) { subscriptions, categories, selectedIds, includeInstallment ->
        val categoryMap = categories.associateBy { it.id }
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)

        val base = when {
            selectedIds == null -> subscriptions
            selectedIds.isEmpty() -> emptyList()
            else -> subscriptions.filter { it.categoryId in selectedIds }
        }
        val filtered = if (includeInstallment) base
                       else base.filter { it.billingCycle != BillingCycle.INSTALLMENT }

        val currentYear = calendar.get(Calendar.YEAR)

        val monthlyTotal = filtered.sumOf { sub ->
            when (sub.billingCycle) {
                BillingCycle.MONTHLY -> sub.amountInKrw(currentYear, currentMonth)
                BillingCycle.QUARTERLY -> if (isPeriodicMonth(sub.billingMonth, 3, currentMonth)) sub.amountInKrw(currentYear, currentMonth) else 0.0
                BillingCycle.SEMI_ANNUAL -> if (isPeriodicMonth(sub.billingMonth, 6, currentMonth)) sub.amountInKrw(currentYear, currentMonth) else 0.0
                BillingCycle.YEARLY -> if (sub.billingMonth == currentMonth) sub.amountInKrw(currentYear, currentMonth) else 0.0
                BillingCycle.INSTALLMENT -> if (sub.isInstallmentActiveAt(currentYear, currentMonth)) sub.amountInKrw(currentYear, currentMonth) else 0.0
            }
        }

        val yearlyTotal = filtered.sumOf { sub ->
            when (sub.billingCycle) {
                BillingCycle.MONTHLY -> (1..12).sumOf { m -> sub.amountInKrw(currentYear, m) }
                BillingCycle.QUARTERLY -> sub.amountInKrw(currentYear, currentMonth) * 4
                BillingCycle.SEMI_ANNUAL -> sub.amountInKrw(currentYear, currentMonth) * 2
                BillingCycle.YEARLY -> sub.amountInKrw(currentYear, currentMonth)
                BillingCycle.INSTALLMENT -> {
                    val activeMonths = (1..12).count { sub.isInstallmentActiveAt(currentYear, it) }
                    sub.amountInKrw(currentYear, currentMonth) * activeMonths
                }
            }
        }

        val spentThisMonth = filtered.filter { sub ->
            when (sub.billingCycle) {
                BillingCycle.MONTHLY -> sub.billingDay < currentDay
                BillingCycle.QUARTERLY -> isPeriodicMonth(sub.billingMonth, 3, currentMonth) && sub.billingDay < currentDay
                BillingCycle.SEMI_ANNUAL -> isPeriodicMonth(sub.billingMonth, 6, currentMonth) && sub.billingDay < currentDay
                BillingCycle.YEARLY -> sub.billingMonth == currentMonth && sub.billingDay < currentDay
                BillingCycle.INSTALLMENT -> sub.isInstallmentActiveAt(currentYear, currentMonth) && sub.billingDay < currentDay
            }
        }.sortedBy { it.billingDay }.map { MonthlyPayment(it, categoryMap[it.categoryId]) }

        val remainingThisMonth = filtered.filter { sub ->
            when (sub.billingCycle) {
                BillingCycle.MONTHLY -> sub.billingDay >= currentDay
                BillingCycle.QUARTERLY -> isPeriodicMonth(sub.billingMonth, 3, currentMonth) && sub.billingDay >= currentDay
                BillingCycle.SEMI_ANNUAL -> isPeriodicMonth(sub.billingMonth, 6, currentMonth) && sub.billingDay >= currentDay
                BillingCycle.YEARLY -> sub.billingMonth == currentMonth && sub.billingDay >= currentDay
                BillingCycle.INSTALLMENT -> sub.isInstallmentActiveAt(currentYear, currentMonth) && sub.billingDay >= currentDay
            }
        }.sortedBy { it.billingDay }.map { sub ->
            val days = daysUntilBilling(sub, currentDay, currentMonth)
            MonthlyPayment(sub, categoryMap[sub.categoryId], if (days in 0..7) days else null)
        }

        val categorySpending = categories.map { category ->
            val total = filtered
                .filter { it.categoryId == category.id }
                .sumOf { sub ->
                    when (sub.billingCycle) {
                        BillingCycle.MONTHLY -> sub.amountInKrw(currentYear, currentMonth)
                        BillingCycle.QUARTERLY -> sub.amountInKrw(currentYear, currentMonth) / 3
                        BillingCycle.SEMI_ANNUAL -> sub.amountInKrw(currentYear, currentMonth) / 6
                        BillingCycle.YEARLY -> sub.amountInKrw(currentYear, currentMonth) / 12
                        BillingCycle.INSTALLMENT ->
                            if (sub.isInstallmentActiveAt(currentYear, currentMonth)) sub.amountInKrw(currentYear, currentMonth) else 0.0
                    }
                }
            CategorySpending(category = category, monthlyAmount = total)
        }.filter { it.monthlyAmount > 0 }.sortedByDescending { it.monthlyAmount }

        DashboardUiState(
            monthlyTotal = monthlyTotal,
            yearlyTotal = yearlyTotal,
            spentThisMonth = spentThisMonth,
            spentTotal = spentThisMonth.sumOf { it.subscription.amountInKrw(currentYear, currentMonth) },
            remainingThisMonth = remainingThisMonth,
            remainingTotal = remainingThisMonth.sumOf { it.subscription.amountInKrw(currentYear, currentMonth) },
            categorySpending = categorySpending,
            availableCategories = categories,
            selectedCategoryIds = selectedIds,
            includeInstallment = includeInstallment
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    private fun isPeriodicMonth(billingMonth: Int?, intervalMonths: Int, currentMonth: Int): Boolean {
        val start = billingMonth ?: return false
        return ((currentMonth - start) % intervalMonths + intervalMonths) % intervalMonths == 0
    }

    private fun daysUntilBilling(sub: Subscription, currentDay: Int, currentMonth: Int): Int {
        val now = Calendar.getInstance()
        val currentYear = now.get(Calendar.YEAR)
        return when (sub.billingCycle) {
            BillingCycle.MONTHLY -> {
                val diff = sub.billingDay - currentDay
                if (diff < 0) diff + daysInCurrentMonth() else diff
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
                if (diff < 0) diff + daysInCurrentMonth() else diff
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

    private fun daysInCurrentMonth(): Int {
        return Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH)
    }
}
