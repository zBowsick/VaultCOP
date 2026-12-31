package com.vaultcop.app.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import com.vaultcop.app.domain.usecase.LoanCalculatorUseCase
import com.vaultcop.app.presentation.theme.LocalVaultColors

data class ChartSlice(
    val label: String,
    val amountCop: Long,
    val color: Color
)

data class MonthlyBarPoint(
    val label: String,
    val incomeCop: Long,
    val expenseCop: Long
)

@Composable
fun CategoryDonutChart(
    slices: List<ChartSlice>,
    selectedLabel: String?,
    hideBalances: Boolean,
    onSelectSlice: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVaultColors.current
    val total = slices.sumOf { it.amountCop }.coerceAtLeast(0L)

    if (slices.isEmpty() || total == 0L) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sin gastos en este periodo para graficar.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(160.dp)) {
                var startAngle = -90f
                val strokeWidth = 28.dp.toPx()
                slices.forEach { slice ->
                    val sweep = (slice.amountCop.toFloat() / total.toFloat()) * 360f
                    val isDimmed = selectedLabel != null && selectedLabel != slice.label

                    // Arc slice
                    drawArc(
                        color = if (isDimmed) slice.color.copy(alpha = 0.25f) else slice.color,
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )

                    // Thin separator in #0E1318 between slices
                    drawArc(
                        color = Color(0xFF0E1318),
                        startAngle = startAngle + sweep - 2f,
                        sweepAngle = 2f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )

                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = selectedLabel ?: "Total mes",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                val centerVal = if (selectedLabel == null) {
                    total
                } else {
                    slices.firstOrNull { it.label == selectedLabel }?.amountCop ?: 0L
                }
                CurrencyText(
                    amountCop = centerVal,
                    hidden = hideBalances,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.textPrimary
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.forEach { slice ->
                val pct = ((slice.amountCop * 100.0) / total).toInt()
                val isSelected = selectedLabel == slice.label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) slice.color.copy(alpha = 0.18f) else Color.Transparent)
                        .border(
                            width = if (isSelected) 1.5.dp else 0.dp,
                            color = if (isSelected) colors.primaryAccent else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            onSelectSlice(if (isSelected) null else slice.label)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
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
                                .background(slice.color)
                        )
                        Text(
                            text = "${slice.label} ($pct%)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                    CurrencyText(
                        amountCop = slice.amountCop,
                        hidden = hideBalances,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyComparisonBarChart(
    points: List<MonthlyBarPoint>,
    hideBalances: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalVaultColors.current
    val maxVal = points.maxOfOrNull { maxOf(it.incomeCop, it.expenseCop) }?.coerceAtLeast(1L) ?: 1L

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(colors.incomeColor))
                Spacer(Modifier.width(6.dp))
                Text("Ingresos", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(colors.expenseColor))
                Spacer(Modifier.width(6.dp))
                Text("Gastos", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                // Subtle horizontal guidelines in #94A3B8 with low opacity (20%)
                val lines = 4
                for (i in 0..lines) {
                    val y = (size.height / lines) * i
                    drawLine(
                        color = Color(0xFF94A3B8).copy(alpha = 0.2f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val groupWidth = size.width / points.size.coerceAtLeast(1)
                val barWidth = (groupWidth * 0.28f).coerceAtLeast(6.dp.toPx())
                val gap = 3.dp.toPx()
                val maxHeight = size.height - 12.dp.toPx()

                points.forEachIndexed { index, pt ->
                    val centerX = groupWidth * index + groupWidth / 2f
                    val incH = (pt.incomeCop.toFloat() / maxVal.toFloat()) * maxHeight
                    val expH = (pt.expenseCop.toFloat() / maxVal.toFloat()) * maxHeight

                    // Income bar (#34D399)
                    drawRoundRect(
                        color = colors.incomeColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incH.coerceAtLeast(3f)),
                        size = Size(barWidth, incH.coerceAtLeast(3f)),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Expense bar (#FB7185)
                    drawRoundRect(
                        color = colors.expenseColor,
                        topLeft = Offset(centerX + gap / 2f, size.height - expH.coerceAtLeast(3f)),
                        size = Size(barWidth, expH.coerceAtLeast(3f)),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        val last = points.lastOrNull()
        if (last != null) {
            val sep = com.vaultcop.app.presentation.theme.LocalThousandsSeparator.current
            Text(
                text = if (hideBalances) {
                    "Mes actual: ••••••"
                } else {
                    "Mes actual · Ing: ${LoanCalculatorUseCase.formatCop(last.incomeCop, sep)} | Gas: ${LoanCalculatorUseCase.formatCop(last.expenseCop, sep)}"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun AccountDistributionBars(
    slices: List<ChartSlice>,
    selectedAccount: String?,
    hideBalances: Boolean,
    onSelectAccount: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVaultColors.current
    val total = slices.sumOf { it.amountCop }.coerceAtLeast(0L)

    if (slices.isEmpty() || total == 0L) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sin movimientos registrados por medio de pago.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        slices.forEach { slice ->
            val ratio = (slice.amountCop.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            val pct = (ratio * 100).toInt()
            val isSelected = selectedAccount == slice.label
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) slice.color.copy(alpha = 0.16f) else Color.Transparent)
                    .border(
                        width = if (isSelected) 1.5.dp else 0.dp,
                        color = if (isSelected) colors.primaryAccent else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectAccount(if (isSelected) null else slice.label) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Text(
                            text = "${slice.label} ($pct%)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textPrimary
                        )
                    }
                    CurrencyText(
                        amountCop = slice.amountCop,
                        hidden = hideBalances,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.cardBorder.copy(alpha = 0.4f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio.coerceAtLeast(0.03f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(slice.color)
                    )
                }
            }
        }
    }
}
