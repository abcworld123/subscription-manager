package com.abcworld.submanager.ui.addedit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abcworld.submanager.domain.model.BillingCycle
import com.abcworld.submanager.domain.model.Category
import com.abcworld.submanager.domain.util.FormulaEvaluator
import java.text.NumberFormat
import java.util.Locale
import androidx.core.graphics.toColorInt

private val CATEGORY_COLORS = listOf(
    "#F44336", "#E91E63", "#9C27B0", "#673AB7",
    "#3F51B5", "#2196F3", "#03A9F4", "#00BCD4",
    "#009688", "#4CAF50", "#8BC34A", "#CDDC39",
    "#FFC107", "#FF9800", "#FF5722", "#795548"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditSubscriptionScreen(
    subscriptionId: Long?,
    onBack: () -> Unit,
    viewModel: AddEditViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showManageDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deletingCategory by remember { mutableStateOf<Category?>(null) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var cycleExpanded by remember { mutableStateOf(false) }
    var currencyExpanded by remember { mutableStateOf(false) }
    var dayExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }
    var installmentMonthsExpanded by remember { mutableStateOf(false) }
    var installmentYearExpanded by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var amountFieldValue by remember { mutableStateOf(TextFieldValue("")) }

    // loadSubscription 완료 후 TextFieldValue 동기화
    LaunchedEffect(uiState.amount) {
        if (amountFieldValue.text != uiState.amount) {
            amountFieldValue = TextFieldValue(uiState.amount, TextRange(uiState.amount.length))
        }
    }

    LaunchedEffect(subscriptionId) {
        subscriptionId?.let { viewModel.loadSubscription(it) }
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onBack()
    }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onBack()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(if (subscriptionId != null) "구독 수정" else "구독 추가") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    if (subscriptionId != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "삭제",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    TextButton(onClick = { viewModel.save(subscriptionId) }) {
                        Text("저장")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                label = { Text("서비스 이름") },
                placeholder = { Text("예: 넷플릭스") },
                isError = uiState.nameError != null,
                supportingText = uiState.nameError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // 금액 + 통화 선택
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val isFormulaMode = uiState.useFormula
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = amountFieldValue,
                        onValueChange = { newValue ->
                            amountFieldValue = newValue
                            viewModel.onAmountChange(newValue.text)
                        },
                        label = { Text("결제 금액") },
                        placeholder = {
                            Text(
                                if (isFormulaMode) "예: 1 + 1"
                                else if (uiState.currency == "USD") "예: 9.99"
                                else "예: 17000"
                            )
                        },
                        isError = uiState.amountError != null,
                        supportingText = uiState.amountError?.let { { Text(it) } },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (isFormulaMode) KeyboardType.Text else KeyboardType.Decimal
                        ),
                        prefix = if (!isFormulaMode) { { Text(if (uiState.currency == "USD") "$" else "₩") } } else null,
                        singleLine = true
                    )

                    ExposedDropdownMenuBox(
                        expanded = currencyExpanded,
                        onExpandedChange = { currencyExpanded = it },
                        modifier = Modifier.width(120.dp)
                    ) {
                        OutlinedTextField(
                            value = if (uiState.currency == "USD") "달러 ($)" else "원 (₩)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("통화") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            singleLine = true
                        )
                        ExposedDropdownMenu(
                            expanded = currencyExpanded,
                            onDismissRequest = { currencyExpanded = false }
                        ) {
                            DropdownMenuItem(text = { Text("원 (₩)") }, onClick = {
                                viewModel.onCurrencyChange("KRW")
                                currencyExpanded = false
                            })
                            DropdownMenuItem(text = { Text("달러 ($)") }, onClick = {
                                viewModel.onCurrencyChange("USD")
                                currencyExpanded = false
                            })
                        }
                    }
                }

                // 수식 미리보기 + 힌트 칩 (수식 모드일 때만)
                if (isFormulaMode) {
                    val formulaPreview = uiState.formulaPreview
                    if (formulaPreview != null) {
                        val isError = formulaPreview == "수식 오류"
                        Text(
                            text = formulaPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FormulaEvaluator.VARIABLES.forEach { varName ->
                                SuggestionChip(
                                    onClick = {
                                        val cursor = amountFieldValue.selection.end
                                        val text = amountFieldValue.text
                                        val newText = text.substring(0, cursor) + varName + text.substring(cursor)
                                        val newCursor = cursor + varName.length
                                        amountFieldValue = TextFieldValue(newText, TextRange(newCursor))
                                        viewModel.onAmountChange(newText)
                                    },
                                    label = { Text(varName, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("round", "roundup", "rounddown", "prevMonthDays").forEach { funcName ->
                                val insert = "$funcName()"
                                SuggestionChip(
                                    onClick = {
                                        val cursor = amountFieldValue.selection.end
                                        val text = amountFieldValue.text
                                        val newText = text.substring(0, cursor) + insert + text.substring(cursor)
                                        val newCursor = cursor + insert.length - 1
                                        amountFieldValue = TextFieldValue(newText, TextRange(newCursor))
                                        viewModel.onAmountChange(newText)
                                    },
                                    label = { Text(insert, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                // 환율 상태 표시 (달러 선택 시)
                if (uiState.currency == "USD") {
                    if (uiState.isLoadingRate) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text(
                                "환율 조회 중...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val exchangeRate = uiState.exchangeRate
                            when {
                                uiState.rateError -> Text(
                                    "환율 조회 실패.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                exchangeRate != null -> Text(
                                    "1$ = ₩${NumberFormat.getNumberInstance(Locale.KOREA).format(exchangeRate.toLong())}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { viewModel.fetchExchangeRate() },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("환율 갱신", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = cycleExpanded,
                onExpandedChange = { cycleExpanded = it }
            ) {
                OutlinedTextField(
                    value = when (uiState.billingCycle) {
                        BillingCycle.MONTHLY -> "매달"
                        BillingCycle.QUARTERLY -> "분기 (3개월)"
                        BillingCycle.SEMI_ANNUAL -> "반기 (6개월)"
                        BillingCycle.YEARLY -> "매년"
                        BillingCycle.INSTALLMENT -> "할부"
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("결제 주기") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cycleExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = cycleExpanded, onDismissRequest = { cycleExpanded = false }) {
                    DropdownMenuItem(text = { Text("매달") }, onClick = {
                        viewModel.onBillingCycleChange(BillingCycle.MONTHLY)
                        cycleExpanded = false
                    })
                    DropdownMenuItem(text = { Text("분기 (3개월)") }, onClick = {
                        viewModel.onBillingCycleChange(BillingCycle.QUARTERLY)
                        cycleExpanded = false
                    })
                    DropdownMenuItem(text = { Text("반기 (6개월)") }, onClick = {
                        viewModel.onBillingCycleChange(BillingCycle.SEMI_ANNUAL)
                        cycleExpanded = false
                    })
                    DropdownMenuItem(text = { Text("매년") }, onClick = {
                        viewModel.onBillingCycleChange(BillingCycle.YEARLY)
                        cycleExpanded = false
                    })
                    DropdownMenuItem(text = { Text("할부") }, onClick = {
                        viewModel.onBillingCycleChange(BillingCycle.INSTALLMENT)
                        cycleExpanded = false
                    })
                }
            }

            if (uiState.billingCycle != BillingCycle.MONTHLY && uiState.billingCycle != BillingCycle.INSTALLMENT) {
                ExposedDropdownMenuBox(
                    expanded = monthExpanded,
                    onExpandedChange = { monthExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "${uiState.billingMonth}월",
                        onValueChange = {},
                        readOnly = true,
                        label = {
                            Text(when (uiState.billingCycle) {
                                BillingCycle.YEARLY -> "결제 월"
                                else -> "시작 월"
                            })
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
                        (1..12).forEach { month ->
                            DropdownMenuItem(text = { Text("${month}월") }, onClick = {
                                viewModel.onBillingMonthChange(month)
                                monthExpanded = false
                            })
                        }
                    }
                }
            }

            // 할부 전용 UI
            if (uiState.billingCycle == BillingCycle.INSTALLMENT) {
                val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)

                // 할부 개월 수
                ExposedDropdownMenuBox(
                    expanded = installmentMonthsExpanded,
                    onExpandedChange = { installmentMonthsExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "${uiState.installmentMonths}개월",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("할부 개월 수") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = installmentMonthsExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = installmentMonthsExpanded,
                        onDismissRequest = { installmentMonthsExpanded = false }
                    ) {
                        ((2..24).toList() + listOf(36, 48, 60)).forEach { m ->
                            DropdownMenuItem(text = { Text("${m}개월") }, onClick = {
                                viewModel.onInstallmentMonthsChange(m)
                                installmentMonthsExpanded = false
                            })
                        }
                    }
                }

                // 시작 연도 + 월 + 일
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExposedDropdownMenuBox(
                        expanded = installmentYearExpanded,
                        onExpandedChange = { installmentYearExpanded = it },
                        modifier = Modifier.weight(1.2f)
                    ) {
                        OutlinedTextField(
                            value = "${uiState.installmentStartYear}년",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("시작 연도") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = installmentYearExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            singleLine = true
                        )
                        ExposedDropdownMenu(
                            expanded = installmentYearExpanded,
                            onDismissRequest = { installmentYearExpanded = false }
                        ) {
                            (currentYear - 1..currentYear + 3).forEach { year ->
                                DropdownMenuItem(text = { Text("${year}년") }, onClick = {
                                    viewModel.onInstallmentStartYearChange(year)
                                    installmentYearExpanded = false
                                })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = monthExpanded,
                        onExpandedChange = { monthExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = "${uiState.billingMonth}월",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("시작 월") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            singleLine = true
                        )
                        ExposedDropdownMenu(
                            expanded = monthExpanded,
                            onDismissRequest = { monthExpanded = false }
                        ) {
                            (1..12).forEach { month ->
                                DropdownMenuItem(text = { Text("${month}월") }, onClick = {
                                    viewModel.onBillingMonthChange(month)
                                    monthExpanded = false
                                })
                            }
                        }
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = dayExpanded,
                onExpandedChange = { dayExpanded = it }
            ) {
                OutlinedTextField(
                    value = "${uiState.billingDay}일",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("결제일") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dayExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = dayExpanded, onDismissRequest = { dayExpanded = false }) {
                    (1..31).forEach { day ->
                        DropdownMenuItem(text = { Text("${day}일") }, onClick = {
                            viewModel.onBillingDayChange(day)
                            dayExpanded = false
                        })
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    val selectedCategory = uiState.categories.find { it.id == uiState.selectedCategoryId }
                    OutlinedTextField(
                        value = selectedCategory?.name ?: "카테고리 선택",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("카테고리") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        uiState.categories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.name) },
                                onClick = {
                                    viewModel.onCategoryChange(category.id)
                                    categoryExpanded = false
                                },
                                leadingIcon = {
                                    val color = runCatching {
                                        Color(category.colorHex.toColorInt())
                                    }.getOrElse { MaterialTheme.colorScheme.primary }
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = { showManageDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "카테고리 관리")
                }
            }

            // 고급 설정 (접기/펼치기)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvanced = !showAdvanced }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("고급 설정", style = MaterialTheme.typography.bodyMedium)
                        Icon(
                            imageVector = if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showAdvanced) {
                        HorizontalDivider()
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 수식 입력 토글
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("수식 입력", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "사칙연산과 변수(days 등)로 금액 계산",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.useFormula,
                                    onCheckedChange = { viewModel.onUseFormulaChange(it) }
                                )
                            }
                            // 영업일 결제 토글
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("영업일 결제", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "주말·공휴일이면 다음 영업일 기준",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.payOnBusinessDay,
                                    onCheckedChange = { viewModel.onPayOnBusinessDayChange(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 구독 삭제 확인
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("구독 삭제") },
            text = { Text("이 구독을 삭제하시겠습니까?") },
            confirmButton = {
                TextButton(onClick = {
                    subscriptionId?.let { viewModel.deleteSubscription(it) }
                    showDeleteDialog = false
                }) {
                    Text("삭제", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("취소") }
            }
        )
    }

    // 카테고리 관리
    if (showManageDialog) {
        CategoryManagementDialog(
            categories = uiState.categories,
            onDismiss = { showManageDialog = false },
            onAddClick = { showAddCategoryDialog = true },
            onEditClick = { cat -> editingCategory = cat },
            onDeleteClick = { cat -> deletingCategory = cat }
        )
    }

    if (showAddCategoryDialog) {
        CategoryFormDialog(
            title = "카테고리 추가",
            initialName = "",
            initialColor = CATEGORY_COLORS.first(),
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { name, color ->
                viewModel.addCategory(name, color)
                showAddCategoryDialog = false
            }
        )
    }

    editingCategory?.let { cat ->
        CategoryFormDialog(
            title = "카테고리 수정",
            initialName = cat.name,
            initialColor = cat.colorHex,
            onDismiss = { editingCategory = null },
            onConfirm = { name, color ->
                viewModel.updateCategory(cat.id, name, color)
                editingCategory = null
            }
        )
    }

    deletingCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text("카테고리 삭제") },
            text = { Text("'${cat.name}' 카테고리를 삭제하시겠습니까?\n해당 카테고리의 구독 항목은 카테고리 없음으로 표시됩니다.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(cat)
                    deletingCategory = null
                }) {
                    Text("삭제", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) { Text("취소") }
            }
        )
    }
}

@Composable
private fun CategoryManagementDialog(
    categories: List<Category>,
    onDismiss: () -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Category) -> Unit,
    onDeleteClick: (Category) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("카테고리 관리") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (categories.isEmpty()) {
                    Text(
                        text = "카테고리가 없습니다",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    categories.forEach { category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val color = runCatching {
                                Color(category.colorHex.toColorInt())
                            }.getOrElse { MaterialTheme.colorScheme.primary }
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = category.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            IconButton(onClick = { onEditClick(category) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = "수정",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onDeleteClick(category) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "삭제",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                TextButton(onClick = onAddClick, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("카테고리 추가")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("닫기") }
        }
    )
}

@Composable
private fun CategoryFormDialog(
    title: String,
    initialName: String,
    initialColor: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedColor by remember { mutableStateOf(initialColor.ifBlank { CATEGORY_COLORS.first() }) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = null },
                    label = { Text("카테고리 이름") },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("색상 선택", style = MaterialTheme.typography.labelMedium)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    modifier = Modifier.height(80.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(CATEGORY_COLORS) { colorHex ->
                        val color = runCatching {
                            Color(colorHex.toColorInt())
                        }.getOrElse { Color.Gray }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selectedColor == colorHex) 2.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = colorHex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) { nameError = "이름을 입력해주세요"; return@TextButton }
                onConfirm(name.trim(), selectedColor)
            }) { Text("확인") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}
