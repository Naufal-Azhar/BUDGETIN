package com.myduit.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myduit.app.data.Category
import com.myduit.app.data.CategoryTotal
import com.myduit.app.data.DailyTotal
import com.myduit.app.ui.Accent
import com.myduit.app.ui.ChartBlue
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Income
import com.myduit.app.ui.Ink
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.categoryIcon
import com.myduit.app.ui.chartColor
import com.myduit.app.ui.fmtCompactIDR
import com.myduit.app.ui.fmtIDR
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun CategoryProgressList(
    items: List<CategoryTotal>,
    categories: List<Category>,
    hide: Boolean,
    modifier: Modifier = Modifier
) {
    val expenseItems = items
        .filter { it.type == "expense" && it.total > 0 }
        .sortedByDescending { it.total }
    val totalExpense = expenseItems.sumOf { it.total }.coerceAtLeast(1L)
    val top = expenseItems.take(5)

    Column(modifier.fillMaxWidth()) {
        top.forEachIndexed { index, item ->
            val name = categories.firstOrNull { it.id == item.categoryId }?.name ?: "Lainnya"
            val fraction = (item.total.toFloat() / totalExpense.toFloat()).coerceIn(0f, 1f)
            val tint = chartColor(index)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(categoryIcon(name, "expense"), tint, size = 38.dp)
                Spacer(Modifier.width(Space.md))
                Column(Modifier.weight(1f)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            name,
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(Space.sm))
                        Text(
                            fmtIDR(item.total, hide),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    ProgressBar(fraction, tint, height = 6.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${(fraction * 100).roundToInt()}% dari pengeluaran",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
            }
            if (index != top.lastIndex) {
                Spacer(Modifier.height(Space.lg))
            }
        }
    }
}

@Composable
fun SpendingTrendChart(
    daily: List<DailyTotal>,
    month: YearMonth,
    hide: Boolean,
    modifier: Modifier = Modifier
) {
    val days = month.lengthOfMonth()
    val byDay = remember(daily, month) {
        daily.mapNotNull { item ->
            runCatching { LocalDate.parse(item.date).dayOfMonth to item.expense }.getOrNull()
        }.toMap()
    }
    val cumulative = run {
        var running = 0L
        (1..days).map { day ->
            running += byDay[day] ?: 0L
            running
        }
    }
    val total = cumulative.lastOrNull() ?: 0L
    if (total <= 0L) {
        Text(
            "Belum ada pengeluaran bulan ini.",
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            modifier = modifier
        )
        return
    }

    val gridColor = Line
    val lineColor = ChartBlue
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "Tren pengeluaran kumulatif",
                style = MaterialTheme.typography.titleSmall,
                color = Ink
            )
            Text(
                fmtCompactIDR(total, hide),
                style = MaterialTheme.typography.labelSmall,
                color = Muted
            )
        }
        Spacer(Modifier.height(Space.md))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val width = size.width
            val height = size.height
            val stepX = if (days > 1) width / (days - 1) else width
            repeat(4) { index ->
                val y = height * index / 3f
                drawLine(
                    color = gridColor.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            val line = Path()
            cumulative.forEachIndexed { index, value ->
                val x = stepX * index
                val y = height - (value.toFloat() / total.toFloat()) * height
                if (index == 0) line.moveTo(x, y) else line.lineTo(x, y)
            }
            val area = Path().apply {
                addPath(line)
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = area,
                brush = Brush.verticalGradient(
                    listOf(lineColor.copy(alpha = 0.34f), Color.Transparent)
                )
            )
            drawPath(
                path = line,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("1", style = MaterialTheme.typography.labelSmall, color = Muted)
            Text("${(days + 1) / 2}", style = MaterialTheme.typography.labelSmall, color = Muted)
            Text("$days", style = MaterialTheme.typography.labelSmall, color = Muted)
        }
    }
}

@Composable
fun CategoryDonutChart(
    items: List<CategoryTotal>,
    categories: List<Category>,
    hide: Boolean,
    modifier: Modifier = Modifier
) {
    val allExpense = items.filter { it.type == "expense" && it.total > 0 }
    val total = allExpense.sumOf { it.total }
    val top = allExpense.sortedByDescending { it.total }.take(5)
    val remainder = total - top.sumOf { it.total }
    val slices = if (remainder > 0L) {
        top + CategoryTotal(categoryId = -1L, type = "expense", total = remainder)
    } else {
        top
    }
    if (slices.isEmpty() || total <= 0L) {
        Text(
            "Belum ada data kategori.",
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            modifier = modifier
        )
        return
    }

    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(148.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                var startAngle = -90f
                slices.forEachIndexed { index, slice ->
                    val sweep = slice.total.toFloat() / total.toFloat() * 360f
                    drawArc(
                        color = chartColor(index),
                        startAngle = startAngle + 1.5f,
                        sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                        useCenter = false,
                        style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Total", style = MaterialTheme.typography.labelSmall, color = Muted)
                Text(
                    fmtCompactIDR(total, hide),
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.width(Space.lg))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            slices.forEachIndexed { index, slice ->
                val name = categories.firstOrNull { it.id == slice.categoryId }?.name ?: "Lainnya"
                val percent = (slice.total.toFloat() / total.toFloat() * 100).roundToInt()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(chartColor(index))
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        name,
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "$percent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
            }
        }
    }
}

@Composable
fun CashFlowDonutChart(
    income: Long,
    expense: Long,
    hide: Boolean,
    modifier: Modifier = Modifier
) {
    val total = income + expense
    if (total <= 0L) {
        Text(
            "Belum ada data arus kas.",
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            modifier = modifier
        )
        return
    }

    val incomeColor = Income
    val expenseColor = Expense
    val net = income - expense
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(156.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 20.dp.toPx()
                val gap = if (income > 0L && expense > 0L) 3f else 0f
                var start = -90f
                if (income > 0L) {
                    val sweep = income.toFloat() / total.toFloat() * 360f
                    drawArc(
                        color = incomeColor,
                        startAngle = start + gap / 2f,
                        sweepAngle = (sweep - gap).coerceAtLeast(1f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    start += sweep
                }
                if (expense > 0L) {
                    val sweep = expense.toFloat() / total.toFloat() * 360f
                    drawArc(
                        color = expenseColor,
                        startAngle = start + gap / 2f,
                        sweepAngle = (sweep - gap).coerceAtLeast(1f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Sisa", style = MaterialTheme.typography.labelSmall, color = Muted)
                Text(
                    fmtCompactIDR(net, hide),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (net >= 0) Income else Expense,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.width(Space.xl))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            DonutLegend(incomeColor, "Pemasukan", fmtIDR(income, hide))
            DonutLegend(expenseColor, "Pengeluaran", fmtIDR(expense, hide))
            Text(
                "Total ${fmtIDR(total, hide)}",
                style = MaterialTheme.typography.labelSmall,
                color = Muted
            )
        }
    }
}

@Composable
private fun DonutLegend(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(Space.sm))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun CalendarHeatmap(
    daily: List<DailyTotal>,
    month: YearMonth,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val byDay = remember(daily, month) {
        daily.mapNotNull { item ->
            runCatching { LocalDate.parse(item.date).dayOfMonth to item.expense }.getOrNull()
        }.toMap()
    }
    val days = month.lengthOfMonth()
    val leading = month.atDay(1).dayOfWeek.value % 7
    val cells = leading + days
    val rows = ceil(cells / 7.0).toInt()
    val peak = (daily.maxOfOrNull { it.expense } ?: 1L).coerceAtLeast(1L)
    val labels = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            labels.forEach { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(Space.sm))
        repeat(rows) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { column ->
                    val index = row * 7 + column - leading
                    if (index in 0 until days) {
                        val day = index + 1
                        val expense = byDay[day] ?: 0L
                        val intensity = (expense.toFloat() / peak.toFloat()).coerceIn(0f, 1f)
                        val date = month.atDay(day)
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(3.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (expense <= 0L) SurfaceSoft
                                    else Expense.copy(alpha = 0.16f + 0.68f * intensity)
                                )
                                .clickable { onDayClick(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                day.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Ink
                            )
                        }
                    } else {
                        Spacer(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Space.sm))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Sedikit", style = MaterialTheme.typography.labelSmall, color = Muted)
            Spacer(Modifier.width(Space.sm))
            listOf(0.2f, 0.45f, 0.7f, 1f).forEach { intensity ->
                Box(
                    Modifier
                        .padding(horizontal = 2.dp)
                        .size(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Expense.copy(alpha = 0.16f + 0.68f * intensity))
                )
            }
            Spacer(Modifier.width(Space.sm))
            Text("Banyak", style = MaterialTheme.typography.labelSmall, color = Muted)
        }
    }
}

data class DayCashFlow(
    val income: Long = 0L,
    val expense: Long = 0L
)

@Composable
fun TransactionCalendarHeatmap(
    month: YearMonth,
    days: Map<Int, DayCashFlow>,
    selectedDate: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val daysInMonth = month.lengthOfMonth()
    val leading = month.atDay(1).dayOfWeek.value % 7
    val cells = leading + daysInMonth
    val rows = ceil(cells / 7.0).toInt()
    val peakIncome = (days.values.maxOfOrNull { it.income } ?: 1L).coerceAtLeast(1L)
    val peakExpense = (days.values.maxOfOrNull { it.expense } ?: 1L).coerceAtLeast(1L)
    val labels = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            labels.forEach { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(Space.sm))
        repeat(rows) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { column ->
                    val index = row * 7 + column - leading
                    if (index in 0 until daysInMonth) {
                        val day = index + 1
                        val flow = days[day] ?: DayCashFlow()
                        val date = month.atDay(day)
                        val selected = selectedDate == date
                        val shape = RoundedCornerShape(9.dp)
                        val incomeAlpha = 0.2f + 0.6f * (flow.income.toFloat() / peakIncome.toFloat())
                        val expenseAlpha = 0.2f + 0.6f * (flow.expense.toFloat() / peakExpense.toFloat())
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(shape)
                                .then(
                                    if (selected) Modifier.border(2.dp, Accent, shape)
                                    else Modifier
                                )
                                .clickable { onDayClick(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                flow.income > 0L && flow.expense > 0L -> Row(Modifier.fillMaxSize()) {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(Income.copy(alpha = incomeAlpha))
                                    )
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(Expense.copy(alpha = expenseAlpha))
                                    )
                                }
                                flow.income > 0L -> Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(Income.copy(alpha = incomeAlpha))
                                )
                                flow.expense > 0L -> Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(Expense.copy(alpha = expenseAlpha))
                                )
                                else -> Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(SurfaceSoft)
                                )
                            }
                            Text(
                                day.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (flow.income > 0L || flow.expense > 0L) Ink else Muted
                            )
                        }
                    } else {
                        Spacer(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Space.sm))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CalendarLegendDot(Income, "Pemasukan")
            Spacer(Modifier.width(Space.lg))
            CalendarLegendDot(Expense, "Pengeluaran")
            Spacer(Modifier.weight(1f))
            Text(
                "Lebih pekat = lebih besar",
                style = MaterialTheme.typography.labelSmall,
                color = Muted
            )
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
    }
}
