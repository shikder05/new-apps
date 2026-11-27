package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.state.AccountTypeSlice
import com.example.ui.state.ChartPeriodBar
import com.example.ui.theme.*
import com.example.util.Formatters
import com.example.util.LocaleHelper

@Composable
fun IncomeExpenseBarChart(
    bars: List<ChartPeriodBar>,
    language: String,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val incomeColor = financeColors.income
    val expenseColor = financeColors.expense
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = incomeColor, label = stringResource(R.string.ie_income))
            LegendDot(color = expenseColor, label = stringResource(R.string.ie_expense))
        }
        Spacer(modifier = Modifier.height(14.dp))

        val maxVal = bars.maxOfOrNull { maxOf(it.incomePoisha, it.expensePoisha) }?.coerceAtLeast(1L) ?: 1L
        val hasAnyData = bars.any { it.incomePoisha > 0L || it.expensePoisha > 0L }

        if (!hasAnyData) {
            EmptyStateView(message = stringResource(R.string.no_data))
            return
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Subtle horizontal baseline & midlines
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (bars.isNotEmpty()) {
                    val slotW = w / bars.size
                    val barW = (slotW * 0.26f).coerceIn(8.dp.toPx(), 18.dp.toPx())
                    val gap = 4.dp.toPx()
                    bars.forEachIndexed { idx, bar ->
                        val centerX = slotW * idx + slotW / 2f
                        val incHeight = (bar.incomePoisha.toFloat() / maxVal.toFloat()) * (h - 8.dp.toPx())
                        val expHeight = (bar.expensePoisha.toFloat() / maxVal.toFloat()) * (h - 8.dp.toPx())

                        if (incHeight > 0f) {
                            drawRoundRect(
                                color = incomeColor,
                                topLeft = Offset(centerX - barW - gap / 2f, h - incHeight),
                                size = Size(barW, incHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                        if (expHeight > 0f) {
                            drawRoundRect(
                                color = expenseColor,
                                topLeft = Offset(centerX + gap / 2f, h - expHeight),
                                size = Size(barW, expHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            bars.forEach { bar ->
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AccountBalanceBreakdownChart(
    slices: List<AccountTypeSlice>,
    language: String,
    modifier: Modifier = Modifier
) {
    if (slices.isEmpty()) {
        EmptyStateView(message = stringResource(R.string.no_data))
        return
    }

    val total = slices.sumOf { it.totalPoisha }.coerceAtLeast(1L)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 18.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                var startAngle = -90f
                slices.forEach { slice ->
                    val sweep = (slice.totalPoisha.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        color = accountTypeColor(slice.typeCode),
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += sweep
                }
            }
            Text(
                text = Formatters.formatPoisha(total, language),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEach { slice ->
                val pct = ((slice.totalPoisha * 100) / total).toInt()
                val color = accountTypeColor(slice.typeCode)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = stringResource(LocaleHelper.accountTypeLabelRes(slice.typeCode)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${Formatters.formatPoisha(slice.totalPoisha, language)} (${Formatters.localizeDigits("$pct%", language)})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun accountTypeColor(typeCode: String): Color = when (typeCode) {
    "CASH" -> ChartCash
    "BANK" -> ChartBank
    "BKASH" -> ChartBkash
    "NAGAD" -> ChartNagad
    "ROCKET" -> ChartRocket
    else -> ChartOther
}
