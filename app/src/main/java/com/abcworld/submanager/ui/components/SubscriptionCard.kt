package com.abcworld.submanager.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.abcworld.submanager.domain.model.BillingCycle
import com.abcworld.submanager.domain.model.Category
import com.abcworld.submanager.domain.model.Subscription
import com.abcworld.submanager.ui.util.formatAmountDisplay
import java.util.Calendar
import androidx.core.graphics.toColorInt

@Composable
fun SubscriptionCard(
    modifier: Modifier = Modifier,
    subscription: Subscription,
    category: Category?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    isCompletedInstallment: Boolean = false,
    dDayLabel: String? = null,
) {
    val now = Calendar.getInstance()
    val curYear = now.get(Calendar.YEAR)
    val curMonth = now.get(Calendar.MONTH) + 1
    val curDay = now.get(Calendar.DAY_OF_MONTH)

    val cycleLabel = when (subscription.billingCycle) {
        BillingCycle.MONTHLY -> "매달 ${subscription.billingDay}일"
        BillingCycle.QUARTERLY ->
            "${nextPeriodicMonth(subscription.billingMonth, 3, curMonth, curDay, subscription.billingDay)}월 ${subscription.billingDay}일 (분기)"
        BillingCycle.SEMI_ANNUAL ->
            "${nextPeriodicMonth(subscription.billingMonth, 6, curMonth, curDay, subscription.billingDay)}월 ${subscription.billingDay}일 (반기)"
        BillingCycle.YEARLY -> "${subscription.billingMonth}월 ${subscription.billingDay}일 (연간)"
        BillingCycle.INSTALLMENT -> {
            val months = subscription.installmentMonths ?: 0
            val startYear = subscription.installmentStartYear ?: curYear
            val startMonth = subscription.billingMonth ?: 1
            val currentRound = (curYear * 12 + curMonth) - (startYear * 12 + startMonth) + 1
            val end = subscription.installmentEndYearMonth()
            if (end != null) {
                val yy = end.first % 100
                val mm = "%02d".format(end.second)
                val dd = "%02d".format(subscription.billingDay)
                val endStr = "~$yy.$mm.$dd"
                if (currentRound <= months) "할부 ${months}개월 (${currentRound}/${months} 회차, $endStr)"
                else "할부 ${months}개월 ($endStr)"
            } else "할부 ${months}개월"
        }
    }

    val contentColor = if (isCompletedInstallment)
        MaterialTheme.colorScheme.outline
    else
        MaterialTheme.colorScheme.onSurface
    val nameDecoration = if (isCompletedInstallment) TextDecoration.LineThrough else TextDecoration.None

    val shape = MaterialTheme.shapes.medium
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = if (isSelected) null else ripple(),
                onClick = onClick,
                onLongClick = { onLongClick?.invoke() }
            ),
        shape = shape,
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                val dotColor = category?.let {
                    runCatching {
                        Color(it.colorHex.toColorInt())
                    }.getOrElse { MaterialTheme.colorScheme.primary }
                } ?: MaterialTheme.colorScheme.surfaceVariant

                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        textDecoration = nameDecoration
                    )
                    if (dDayLabel != null) {
                        SubscriptionDdayBadge(dDayLabel)
                    }
                }
                Text(
                    text = cycleLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (category != null) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = subscription.formatAmountDisplay(curYear, curMonth),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isCompletedInstallment) MaterialTheme.colorScheme.outline
                        else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SubscriptionDdayBadge(label: String) {
    val isUrgent = label == "D-Day" || label == "D-1"
    val (bg, fg) = when {
        isUrgent -> Pair(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
        label == "D-2" || label == "D-3" -> Pair(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        else -> Pair(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
    }
    Surface(shape = MaterialTheme.shapes.extraSmall, color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

// 현재 월 기준으로 가장 가까운 다음 결제 월 반환 (이번 달 포함)
private fun nextPeriodicMonth(startMonth: Int?, interval: Int, currentMonth: Int, currentDay: Int, billingDay: Int): Int {
    val start = startMonth ?: return currentMonth
    val elapsed = ((currentMonth - start) % interval + interval) % interval
    val remaining = when {
        elapsed == 0 && billingDay >= currentDay -> 0  // 이번 달 결제일 아직 안 지남
        elapsed == 0 -> interval                        // 이번 달 결제일 이미 지남 → 다음 회차
        else -> interval - elapsed
    }
    val next = currentMonth + remaining
    return ((next - 1) % 12) + 1
}
