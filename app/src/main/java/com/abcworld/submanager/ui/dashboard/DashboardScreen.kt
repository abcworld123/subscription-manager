package com.abcworld.submanager.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abcworld.submanager.domain.model.Category
import com.abcworld.submanager.ui.util.formatAmountDisplay
import java.text.NumberFormat
import java.util.Locale
import androidx.core.graphics.toColorInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: DashboardViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val formatter = NumberFormat.getNumberInstance(Locale.KOREA)
    var showMenu by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    if (showSettingsDialog) {
        DashboardSettingsDialog(
            includeInstallment = uiState.includeInstallment,
            onToggleInstallment = { viewModel.toggleIncludeInstallment() },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showFilterDialog) {
        val allIds = uiState.availableCategories.map { it.id }.toSet()
        CategoryFilterDialog(
            categories = uiState.availableCategories,
            selectedIds = uiState.selectedCategoryIds,
            onToggle = { viewModel.toggleCategoryFilter(it, allIds) },
            onSelectAll = { viewModel.selectAllCategories() },
            onDeselectAll = { viewModel.deselectAllCategories() },
            onDismiss = { showFilterDialog = false }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("대시보드") },
                actions = {
                    val selectedIds = uiState.selectedCategoryIds
                    if (selectedIds != null) {
                        Badge(
                            modifier = Modifier.padding(end = 4.dp),
                            containerColor = MaterialTheme.colorScheme.primary
                        ) {
                            Text("${selectedIds.size}")
                        }
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "더보기")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("카테고리 필터") },
                                onClick = {
                                    showMenu = false
                                    showFilterDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("설정") },
                                onClick = {
                                    showMenu = false
                                    showSettingsDialog = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 월/연간 요약 카드
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryCard(
                        title = "이번 달",
                        amount = "₩${formatter.format(uiState.monthlyTotal.toLong())}",
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "연간 예상",
                        amount = "₩${formatter.format(uiState.yearlyTotal.toLong())}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 이미 지출한 항목
            if (uiState.spentThisMonth.isNotEmpty()) {
                item {
                    MonthlyPaymentSection(
                        title = "이번 달 이미 지출",
                        total = uiState.spentTotal,
                        payments = uiState.spentThisMonth,
                        formatter = formatter,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        totalColor = MaterialTheme.colorScheme.error
                    )
                }
            }

            // 남은 지출 항목
            if (uiState.remainingThisMonth.isNotEmpty()) {
                item {
                    MonthlyPaymentSection(
                        title = "이번 달 남은 지출",
                        total = uiState.remainingTotal,
                        payments = uiState.remainingThisMonth,
                        formatter = formatter,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        totalColor = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // 카테고리별 지출
            if (uiState.categorySpending.isNotEmpty()) {
                item {
                    Text(
                        text = "카테고리별 월 지출",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                item {
                    Card(elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val maxAmount = uiState.categorySpending.maxOf { it.monthlyAmount }
                            uiState.categorySpending.forEach { item ->
                                CategorySpendingRow(item = item, maxAmount = maxAmount, formatter = formatter)
                            }
                        }
                    }
                }
            }

            if (uiState.monthlyTotal == 0.0 && uiState.categorySpending.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillParentMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "구독을 추가하면 통계가 표시됩니다",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun MonthlyPaymentSection(
    title: String,
    total: Double,
    payments: List<MonthlyPayment>,
    formatter: NumberFormat,
    containerColor: Color,
    totalColor: Color,
) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "₩${formatter.format(total.toLong())}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = totalColor
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            payments.forEach { payment ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val dotColor = payment.category?.let {
                        runCatching {
                            Color(it.colorHex.toColorInt())
                        }.getOrElse { MaterialTheme.colorScheme.primary }
                    } ?: MaterialTheme.colorScheme.surfaceVariant

                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                append(payment.subscription.name)
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.outline)) {
                                    append(" (${payment.subscription.billingDay}일)")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (payment.daysUntilBilling != null) {
                            DdayBadge(payment.daysUntilBilling)
                        }
                    }
                    Text(
                        text = payment.subscription.formatAmountDisplay(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, amount: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun DdayBadge(days: Int) {
    val (bg, fg) = when {
        days <= 1 -> Pair(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
        days <= 3 -> Pair(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        else -> Pair(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
    }
    Surface(shape = MaterialTheme.shapes.extraSmall, color = bg) {
        Text(
            text = if (days == 0) "D-Day" else "D-$days",
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun DashboardSettingsDialog(
    includeInstallment: Boolean,
    onToggleInstallment: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("설정") },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("할부 포함", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = includeInstallment, onCheckedChange = { onToggleInstallment() })
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("확인") }
        }
    )
}

@Composable
private fun CategoryFilterDialog(
    categories: List<Category>,
    selectedIds: Set<Long>?,  // null=전체선택, emptySet=전체해제
    onToggle: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("카테고리 필터") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (categories.isEmpty()) {
                    Text(
                        text = "카테고리가 없습니다",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    categories.forEach { category ->
                        val checked = selectedIds == null || category.id in selectedIds
                        val dotColor = runCatching {
                            Color(category.colorHex.toColorInt())
                        }.getOrElse { MaterialTheme.colorScheme.primary }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggle(category.id) }
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = category.name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("확인") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onSelectAll) { Text("전체 선택") }
                TextButton(onClick = onDeselectAll) { Text("전체 해제") }
            }
        }
    )
}

@Composable
private fun CategorySpendingRow(
    item: CategorySpending,
    maxAmount: Double,
    formatter: NumberFormat,
    modifier: Modifier = Modifier,
) {
    val color = runCatching {
        Color(item.category.colorHex.toColorInt())
    }.getOrElse { MaterialTheme.colorScheme.primary }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(text = item.category.name, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                text = "₩${formatter.format(item.monthlyAmount.toLong())}/월",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(MaterialTheme.shapes.small)
                .background(color.copy(alpha = 0.15f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((item.monthlyAmount / maxAmount).toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(MaterialTheme.shapes.small)
                    .background(color)
            )
        }
    }
}
