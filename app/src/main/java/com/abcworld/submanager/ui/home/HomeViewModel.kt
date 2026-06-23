package com.abcworld.submanager.ui.home

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abcworld.submanager.SubManagerApplication
import com.abcworld.submanager.data.backup.BackupManager
import com.abcworld.submanager.domain.model.BillingCycle
import com.abcworld.submanager.domain.model.Category
import com.abcworld.submanager.domain.model.Subscription
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Calendar

data class HomeUiState(
    val subscriptions: List<Subscription> = emptyList(),
    val categories: Map<Long, Category> = emptyMap(),
    val selectedIds: Set<Long> = emptySet(),
    val isSelectionMode: Boolean = false,
    val showCompletedInstallments: Boolean = true,
    val dDayMap: Map<Long, Int> = emptyMap()
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SubManagerApplication
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _showCompletedInstallments = MutableStateFlow(true)
    private val _holidays = MutableStateFlow<Set<LocalDate>>(emptySet())

    private val _backupEvent = MutableSharedFlow<String>()
    val backupEvent: SharedFlow<String> = _backupEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            val today = LocalDate.now()
            val h = app.holidayRepository.getHolidays(today.year) +
                    app.holidayRepository.getHolidays(today.year + 1)
            _holidays.value = h
        }
    }

    fun toggleShowCompletedInstallments() {
        _showCompletedInstallments.update { !it }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        app.subscriptionRepository.getAll(),
        app.categoryRepository.getAll(),
        _selectedIds,
        _showCompletedInstallments,
        _holidays
    ) { subscriptions, categories, selectedIds, showCompleted, holidays ->
        val now = Calendar.getInstance()
        val curYear = now.get(Calendar.YEAR)
        val curMonth = now.get(Calendar.MONTH) + 1
        val curDay = now.get(Calendar.DAY_OF_MONTH)

        val displayed = if (showCompleted) subscriptions
        else subscriptions.filter { sub ->
            sub.billingCycle != BillingCycle.INSTALLMENT || sub.isInstallmentActiveAt(curYear, curMonth)
        }

        val sorted =
            displayed.filter { it.billingCycle != BillingCycle.INSTALLMENT }
                .sortedWith(compareBy({ cycleOrder(it.billingCycle) }, { sortKey(it, curYear, curMonth) })) +
            displayed.filter { it.billingCycle == BillingCycle.INSTALLMENT }
                .sortedBy { it.billingDay }

        val today = LocalDate.of(curYear, curMonth, curDay)
        val dDayMap = sorted.mapNotNull { sub ->
            val days = daysUntilNextBilling(sub, curYear, curMonth, curDay, today, holidays)
            if (days != Int.MAX_VALUE) sub.id to days else null
        }.toMap()

        HomeUiState(
            subscriptions = sorted,
            categories = categories.associateBy { it.id },
            selectedIds = selectedIds,
            isSelectionMode = selectedIds.isNotEmpty(),
            showCompletedInstallments = showCompleted,
            dDayMap = dDayMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun toggleSelection(id: Long) {
        _selectedIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun deleteSelected() {
        viewModelScope.launch {
            val toDelete = uiState.value.subscriptions.filter { it.id in _selectedIds.value }
            toDelete.forEach { app.subscriptionRepository.delete(it) }
            _selectedIds.value = emptySet()
        }
    }

    fun getExportJson(): String {
        val state = uiState.value
        return BackupManager.toJson(
            categories = state.categories.values.toList(),
            subscriptions = state.subscriptions
        )
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = getApplication<Application>().contentResolver
                    .openInputStream(uri)?.bufferedReader()?.readText()
                    ?: run { _backupEvent.emit("가져오기 실패: 파일을 읽을 수 없습니다"); return@launch }
                val data = BackupManager.fromJson(json)
                app.subscriptionRepository.deleteAll()
                app.categoryRepository.deleteAll()
                val idMap = data.categories.associate { cat ->
                    val newId = app.categoryRepository.insert(
                        Category(name = cat.name, colorHex = cat.colorHex)
                    )
                    cat.id to newId
                }
                data.subscriptions.forEach { sub ->
                    app.subscriptionRepository.insert(
                        BackupManager.toSubscription(sub, idMap[sub.categoryId] ?: 0L)
                    )
                }
                _backupEvent.emit("${data.subscriptions.size}개 구독을 가져왔습니다")
            } catch (e: Exception) {
                _backupEvent.emit("가져오기 실패: 파일을 확인해주세요")
            }
        }
    }

    private fun daysUntilNextBilling(
        sub: Subscription,
        currentYear: Int,
        currentMonth: Int,
        currentDay: Int,
        today: LocalDate,
        holidays: Set<LocalDate>
    ): Int {
        val rawDays = rawDaysUntilBilling(sub, currentYear, currentMonth, currentDay)
        if (rawDays == Int.MAX_VALUE) return Int.MAX_VALUE
        if (!sub.payOnBusinessDay) return rawDays
        val billingDate = today.plusDays(rawDays.toLong())
        val adjusted = nextBusinessDay(billingDate, holidays)
        return ChronoUnit.DAYS.between(today, adjusted).toInt()
    }

    private fun rawDaysUntilBilling(sub: Subscription, currentYear: Int, currentMonth: Int, currentDay: Int): Int {
        return when (sub.billingCycle) {
            BillingCycle.MONTHLY -> {
                val diff = sub.billingDay - currentDay
                if (diff < 0) diff + daysInMonth(currentYear, currentMonth) else diff
            }
            BillingCycle.QUARTERLY -> daysUntilPeriodic(sub, 3)
            BillingCycle.SEMI_ANNUAL -> daysUntilPeriodic(sub, 6)
            BillingCycle.YEARLY -> {
                val billingMonth = sub.billingMonth ?: return Int.MAX_VALUE
                val now = Calendar.getInstance()
                val target = Calendar.getInstance().apply {
                    set(currentYear, billingMonth - 1, sub.billingDay, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (before(now)) add(Calendar.YEAR, 1)
                }
                ((target.timeInMillis - now.timeInMillis) / (1000L * 60 * 60 * 24)).toInt()
            }
            BillingCycle.INSTALLMENT -> {
                if (!sub.isInstallmentActiveAt(currentYear, currentMonth)) return Int.MAX_VALUE
                val diff = sub.billingDay - currentDay
                if (diff < 0) {
                    val nextYear = if (currentMonth == 12) currentYear + 1 else currentYear
                    val nextMonth = if (currentMonth == 12) 1 else currentMonth + 1
                    if (!sub.isInstallmentActiveAt(nextYear, nextMonth)) return Int.MAX_VALUE
                    diff + daysInMonth(currentYear, currentMonth)
                } else diff
            }
        }
    }

    private fun nextBusinessDay(date: LocalDate, holidays: Set<LocalDate>): LocalDate {
        var result = date
        while (result.dayOfWeek == DayOfWeek.SATURDAY ||
               result.dayOfWeek == DayOfWeek.SUNDAY ||
               result in holidays) {
            result = result.plusDays(1)
        }
        return result
    }

    private fun daysUntilPeriodic(sub: Subscription, intervalMonths: Int): Int {
        val startMonth = sub.billingMonth ?: return Int.MAX_VALUE
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val candidates = mutableListOf<Calendar>()
        repeat(2) { offset ->
            var m = startMonth
            while (m <= 12) {
                candidates.add(Calendar.getInstance().apply {
                    set(year + offset, m - 1, sub.billingDay, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                })
                m += intervalMonths
            }
        }
        val next = candidates.filter { !it.before(now) }.minByOrNull { it.timeInMillis }
            ?: return Int.MAX_VALUE
        return ((next.timeInMillis - now.timeInMillis) / (1000L * 60 * 60 * 24)).toInt()
    }

    private fun daysInMonth(year: Int, month: Int): Int {
        return Calendar.getInstance().apply { set(year, month - 1, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    private fun cycleOrder(cycle: BillingCycle): Int = when (cycle) {
        BillingCycle.MONTHLY -> 0
        BillingCycle.QUARTERLY -> 1
        BillingCycle.SEMI_ANNUAL -> 2
        BillingCycle.YEARLY -> 3
        BillingCycle.INSTALLMENT -> 4
    }

    private fun sortKey(sub: Subscription, currentYear: Int, currentMonth: Int): Int {
        return when (sub.billingCycle) {
            BillingCycle.MONTHLY -> sub.billingDay
            BillingCycle.YEARLY -> {
                val m = sub.billingMonth ?: return Int.MAX_VALUE
                if (m == currentMonth) sub.billingDay
                else 100 + ((m - currentMonth + 12) % 12) * 31 + sub.billingDay
            }
            BillingCycle.QUARTERLY -> periodicSortKey(sub, 3, currentMonth)
            BillingCycle.SEMI_ANNUAL -> periodicSortKey(sub, 6, currentMonth)
            BillingCycle.INSTALLMENT -> Int.MAX_VALUE
        }
    }

    private fun periodicSortKey(sub: Subscription, interval: Int, currentMonth: Int): Int {
        val start = sub.billingMonth ?: return Int.MAX_VALUE
        val monthsFromStart = ((currentMonth - start) % interval + interval) % interval
        return if (monthsFromStart == 0) sub.billingDay
        else 100 + (interval - monthsFromStart) * 31 + sub.billingDay
    }
}
