package com.abcworld.submanager.ui.addedit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abcworld.submanager.SubManagerApplication
import com.abcworld.submanager.domain.model.BillingCycle
import com.abcworld.submanager.domain.model.Category
import com.abcworld.submanager.domain.model.Subscription
import com.abcworld.submanager.domain.util.FormulaEvaluator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AddEditUiState(
    val name: String = "",
    val amount: String = "",
    val currency: String = "KRW",
    val exchangeRate: Double? = null,
    val isLoadingRate: Boolean = false,
    val rateError: Boolean = false,
    val billingDay: Int = 1,
    val billingMonth: Int = 1,
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val selectedCategoryId: Long = 0L,
    val categories: List<Category> = emptyList(),
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false,
    val nameError: String? = null,
    val amountError: String? = null,
    val installmentMonths: Int = 12,
    val installmentStartYear: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
    val payOnBusinessDay: Boolean = false,
    val useFormula: Boolean = false,
    val formulaPreview: String? = null  // 수식 계산 결과 미리보기 ("= ₩xxx" 또는 오류 메시지)
)

class AddEditViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SubManagerApplication

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            app.categoryRepository.getAll().collect { categories ->
                _uiState.update {
                    it.copy(
                        categories = categories,
                        selectedCategoryId = if (it.selectedCategoryId == 0L && categories.isNotEmpty())
                            categories.first().id else it.selectedCategoryId
                    )
                }
            }
        }
    }

    fun loadSubscription(id: Long) {
        viewModelScope.launch {
            val sub = app.subscriptionRepository.getById(id) ?: return@launch
            val amountText = sub.formula ?: sub.amount.let { a ->
                if (a == a.toLong().toDouble()) a.toLong().toString()
                else String.format("%.2f", a)
            }
            _uiState.update {
                it.copy(
                    name = sub.name,
                    amount = amountText,
                    currency = sub.currency,
                    exchangeRate = if (sub.currency == "USD") sub.exchangeRateToKrw else null,
                    billingDay = sub.billingDay,
                    billingMonth = sub.billingMonth ?: 1,
                    billingCycle = sub.billingCycle,
                    selectedCategoryId = sub.categoryId,
                    installmentMonths = sub.installmentMonths ?: 12,
                    installmentStartYear = sub.installmentStartYear
                        ?: java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
                    payOnBusinessDay = sub.payOnBusinessDay,
                    useFormula = sub.formula != null,
                    formulaPreview = computeFormulaPreview(amountText)
                )
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null) }

    fun onAmountChange(value: String) {
        val preview = if (_uiState.value.useFormula) computeFormulaPreview(value) else null
        _uiState.update { it.copy(amount = value, amountError = null, formulaPreview = preview) }
    }

    fun onUseFormulaChange(value: Boolean) {
        _uiState.update {
            it.copy(
                useFormula = value,
                formulaPreview = if (value) computeFormulaPreview(it.amount) else null
            )
        }
    }

    private fun computeFormulaPreview(text: String): String? {
        if (!FormulaEvaluator.isFormula(text)) return null
        val now = java.util.Calendar.getInstance()
        val year = now.get(java.util.Calendar.YEAR)
        val month = now.get(java.util.Calendar.MONTH) + 1
        val result = FormulaEvaluator.evaluate(text, year, month) ?: return "수식 오류"
        val formatted = java.text.NumberFormat.getNumberInstance(java.util.Locale.KOREA).format(result.toLong())
        return "= ₩$formatted"
    }
    fun onBillingDayChange(value: Int) = _uiState.update { it.copy(billingDay = value) }
    fun onBillingMonthChange(value: Int) = _uiState.update { it.copy(billingMonth = value) }
    fun onBillingCycleChange(value: BillingCycle) = _uiState.update { it.copy(billingCycle = value) }
    fun onCategoryChange(id: Long) = _uiState.update { it.copy(selectedCategoryId = id) }
    fun onInstallmentMonthsChange(value: Int) = _uiState.update { it.copy(installmentMonths = value) }
    fun onInstallmentStartYearChange(value: Int) = _uiState.update { it.copy(installmentStartYear = value) }
    fun onPayOnBusinessDayChange(value: Boolean) = _uiState.update { it.copy(payOnBusinessDay = value) }

    fun onCurrencyChange(currency: String) {
        _uiState.update { it.copy(currency = currency, rateError = false) }
        if (currency == "USD") fetchExchangeRate()
    }

    fun fetchExchangeRate() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRate = true, rateError = false) }
            app.exchangeRateRepository.getUsdToKrwRate()
                .onSuccess { rate ->
                    _uiState.update { it.copy(exchangeRate = rate, isLoadingRate = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingRate = false, rateError = true) }
                }
        }
    }

    fun addCategory(name: String, colorHex: String) {
        viewModelScope.launch {
            val id = app.categoryRepository.insert(Category(name = name, colorHex = colorHex))
            _uiState.update { it.copy(selectedCategoryId = id) }
        }
    }

    fun updateCategory(id: Long, name: String, colorHex: String) {
        viewModelScope.launch {
            app.categoryRepository.update(Category(id = id, name = name, colorHex = colorHex))
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            app.categoryRepository.delete(category)
            if (_uiState.value.selectedCategoryId == category.id) {
                val remaining = _uiState.value.categories.filterNot { it.id == category.id }
                _uiState.update { it.copy(selectedCategoryId = remaining.firstOrNull()?.id ?: 0L) }
            }
        }
    }

    fun deleteSubscription(id: Long) {
        viewModelScope.launch {
            val sub = app.subscriptionRepository.getById(id) ?: return@launch
            app.subscriptionRepository.delete(sub)
            _uiState.update { it.copy(isDeleted = true) }
        }
    }

    fun save(existingId: Long?) {
        val state = _uiState.value
        val nameError = if (state.name.isBlank()) "이름을 입력해주세요" else null
        val rawText = state.amount.replace(",", "")
        val isFormula = state.useFormula && FormulaEvaluator.isFormula(rawText)
        val now = java.util.Calendar.getInstance()
        val curYear = now.get(java.util.Calendar.YEAR)
        val curMonth = now.get(java.util.Calendar.MONTH) + 1
        val amount: Double?
        val formula: String?
        if (isFormula) {
            val evaluated = FormulaEvaluator.evaluate(rawText, curYear, curMonth)
            amount = evaluated
            formula = rawText
        } else {
            amount = rawText.toDoubleOrNull()
            formula = null
        }
        val amountError = if (amount == null || amount <= 0) "올바른 금액을 입력해주세요" else null

        if (nameError != null || amountError != null) {
            _uiState.update { it.copy(nameError = nameError, amountError = amountError) }
            return
        }

        if (state.currency == "USD" && state.exchangeRate == null) {
            _uiState.update { it.copy(rateError = true) }
            return
        }

        viewModelScope.launch {
            val subscription = Subscription(
                id = existingId ?: 0L,
                name = state.name.trim(),
                amount = amount!!,
                currency = state.currency,
                exchangeRateToKrw = if (state.currency == "USD") state.exchangeRate!! else 1.0,
                billingDay = state.billingDay,
                billingMonth = if (state.billingCycle != BillingCycle.MONTHLY) state.billingMonth else null,
                billingCycle = state.billingCycle,
                categoryId = state.selectedCategoryId,
                installmentMonths = if (state.billingCycle == BillingCycle.INSTALLMENT) state.installmentMonths else null,
                installmentStartYear = if (state.billingCycle == BillingCycle.INSTALLMENT) state.installmentStartYear else null,
                payOnBusinessDay = state.payOnBusinessDay,
                formula = formula
            )
            if (existingId != null) {
                app.subscriptionRepository.update(subscription)
            } else {
                app.subscriptionRepository.insert(subscription)
            }
            _uiState.update { it.copy(isSaved = true) }
        }
    }
}
