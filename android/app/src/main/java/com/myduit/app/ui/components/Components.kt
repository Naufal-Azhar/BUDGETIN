package com.myduit.app.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalMinimumInteractiveComponentSize

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.data.Transaction
import com.myduit.app.data.WalletWithBalance
import com.myduit.app.ui.Accent
import com.myduit.app.ui.CardShape
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Income
import com.myduit.app.ui.Ink
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.OnAccent
import com.myduit.app.ui.PillShape
import com.myduit.app.ui.Radius
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.categoryIcon
import com.myduit.app.ui.chartColor
import com.myduit.app.ui.daysUntil
import com.myduit.app.ui.fmtDateFull
import com.myduit.app.ui.fmtDateShort
import com.myduit.app.ui.fmtIDR
import com.myduit.app.ui.goalIcon
import com.myduit.app.ui.monthShortName
import com.myduit.app.ui.walletIcon
import com.myduit.app.ui.walletTypeLabel
import com.myduit.app.ui.yearMonthLabel
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.math.abs

@Composable
fun MyduitCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = CardShape,
    color: Color = CardSurface,
    border: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(Space.xl),
    content: @Composable ColumnScope.() -> Unit
) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier.then(clickModifier),
        shape = shape,
        color = color,
        border = if (border) BorderStroke(1.dp, Line) else null
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = Ink)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    MyduitCard(
        modifier = modifier,
        contentPadding = PaddingValues(Space.lg)
    ) {
        IconBadge(icon, tint, size = 34.dp)
        Spacer(Modifier.height(Space.sm))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Muted, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MonthSelector(
    period: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier,
    canGoNext: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = "Bulan sebelumnya", tint = InkSoft)
        }
        Surface(
            modifier = Modifier.clickable(onClick = onOpenPicker),
            shape = PillShape,
            color = SurfaceSoft,
            border = BorderStroke(1.dp, Line)
        ) {
            Row(
                Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(Space.sm))
                Text(yearMonthLabel(period), style = MaterialTheme.typography.labelLarge, color = Ink)
            }
        }
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = "Bulan berikutnya",
                tint = if (canGoNext) InkSoft else Muted.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
fun MonthYearPickerDialog(
    period: YearMonth,
    onDismiss: () -> Unit,
    onSelect: (YearMonth) -> Unit
) {
    var year by remember { mutableIntStateOf(period.year) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, Line)
        ) {
            Column(Modifier.padding(Space.xl)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Pilih periode",
                        style = MaterialTheme.typography.titleLarge,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = InkSoft)
                    }
                }
                Spacer(Modifier.height(Space.md))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { year = (year - 1).coerceAtLeast(1970) }) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Tahun sebelumnya", tint = InkSoft)
                    }
                    Text(
                        year.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ink
                    )
                    IconButton(onClick = { year = (year + 1).coerceAtMost(2100) }) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Tahun berikutnya", tint = InkSoft)
                    }
                }
                Spacer(Modifier.height(Space.sm))
                (1..12).toList().chunked(3).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        row.forEach { m ->
                            val selected = year == period.year && m == period.monthValue
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clickable { onSelect(YearMonth.of(year, m)) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) Accent else SurfaceSoft,
                                border = if (selected) null else BorderStroke(1.dp, Line)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        monthShortName(m),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) OnAccent else Ink
                                    )
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(Space.sm))
                }
                Spacer(Modifier.height(Space.sm))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        val now = YearMonth.now()
                        onSelect(now)
                    }) {
                        Text("Bulan ini", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyduitDatePickerDialog(
    initial: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onSelect(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }) {
                Text("Pilih", color = MaterialTheme.colorScheme.secondary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = InkSoft)
            }
        },
        colors = DatePickerDefaults.colors(containerColor = CardSurface)
    ) {
        DatePicker(
            state = state,
            showModeToggle = false,
            colors = DatePickerDefaults.colors(containerColor = CardSurface)
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Ya",
    destructive: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                if (destructive) Icons.Filled.Delete else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (destructive) Expense else MaterialTheme.colorScheme.secondary
            )
        },
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = Ink) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = InkSoft) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) {
                Text(
                    confirmLabel,
                    color = if (destructive) Expense else MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = InkSoft)
            }
        }
    )
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Space.xxl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBadge(icon, MaterialTheme.colorScheme.secondary, size = 58.dp)
        Spacer(Modifier.height(Space.md))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = Ink,
            textAlign = TextAlign.Center
        )
        if (subtitle != null) {
            Spacer(Modifier.height(Space.xs))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                textAlign = TextAlign.Center
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Space.md))
            TextButton(onClick = onAction) {
                Text(actionLabel, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = PillShape,
        color = if (selected) Accent else SurfaceSoft,
        contentColor = if (selected) OnAccent else Ink,
        border = if (selected) null else BorderStroke(1.dp, Line)
    ) {
        Row(
            Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        label = "progress"
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(SurfaceSoft)
    ) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun TransactionRow(
    transaction: Transaction,
    categoryName: String,
    hide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    walletName: String? = null,
    tint: Color = chartColor(abs(categoryName.hashCode()))
) {
    val positive = transaction.type == "income"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(categoryIcon(categoryName, transaction.type), tint, size = 44.dp)
        Spacer(Modifier.width(Space.md))
        Column(Modifier.weight(1f)) {
            Text(
                categoryName,
                style = MaterialTheme.typography.titleMedium,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    transaction.note.ifBlank { "Tanpa catatan" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!transaction.photo.isNullOrBlank()) {
                    Spacer(Modifier.width(Space.xs))
                    Icon(
                        Icons.Filled.PhotoCamera,
                        contentDescription = "Ada foto",
                        tint = Muted,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    " · ${fmtDateShort(transaction.date)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
                if (!walletName.isNullOrBlank()) {
                    Text(
                        " · $walletName",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.width(Space.md))
        Text(
            (if (positive) "+" else "-") + fmtIDR(transaction.amount, hide),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (positive) Income else Expense,
            maxLines = 1
        )
    }
}

@Composable
fun TransactionCard(
    transaction: Transaction,
    categoryName: String,
    hide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    walletName: String? = null,
    tint: Color = chartColor(abs(categoryName.hashCode()))
) {
    MyduitCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.xs)
    ) {
        TransactionRow(
            transaction = transaction,
            categoryName = categoryName,
            hide = hide,
            onClick = onClick,
            walletName = walletName,
            tint = tint
        )
    }
}

@Composable
fun WalletMiniCard(
    wallet: WalletWithBalance,
    hide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MyduitCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(Space.lg)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                walletIcon(wallet.type),
                chartColor(wallet.colorIndex),
                size = 38.dp
            )
            Spacer(Modifier.width(Space.sm))
            Column(Modifier.weight(1f)) {
                Text(
                    wallet.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val typeLabel = walletTypeLabel(wallet.type)
                if (!typeLabel.equals(wallet.name, ignoreCase = true)) {
                    Text(
                        typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
            }
            if (wallet.archived) {
                Surface(
                    shape = PillShape,
                    color = SurfaceSoft
                ) {
                    Text(
                        "Arsip",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                        modifier = Modifier.padding(horizontal = Space.sm, vertical = 3.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(Space.md))
        Text(
            fmtIDR(wallet.balance, hide),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Ink
        )
    }
}

@Composable
fun GoalCard(
    goal: GoalWithProgress,
    hide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val target = goal.targetAmount.coerceAtLeast(1)
    val fraction = (goal.deposited.toFloat() / target).coerceIn(0f, 1f)
    val percent = (fraction * 100).toInt()
    val remaining = (goal.targetAmount - goal.deposited).coerceAtLeast(0)
    val done = goal.status == "done"
    val days = daysUntil(goal.deadline)
    val tint = chartColor(abs(goal.title.hashCode()))

    MyduitCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(Space.lg)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(goalIcon(goal.title), tint, size = 46.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(
                    goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    when {
                        done -> "Target tercapai"
                        days < 0 -> "Lewat tenggat"
                        days == 0L -> "Jatuh tempo hari ini"
                        else -> "${fmtDateFull(goal.deadline)} · $days hari lagi"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (!done && days < 0) Expense else Muted,
                    maxLines = 1
                )
            }
            Surface(
                shape = PillShape,
                color = if (done) Income.copy(alpha = 0.16f) else SurfaceSoft,
                border = if (done) null else BorderStroke(1.dp, Line)
            ) {
                Text(
                    if (done) "Selesai" else "$percent%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (done) Income else Ink,
                    modifier = Modifier.padding(horizontal = Space.sm, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(Space.md))
        Text(
            "${fmtIDR(goal.deposited, hide)} / ${fmtIDR(goal.targetAmount, hide)}",
            style = MaterialTheme.typography.titleSmall,
            color = Ink
        )
        Spacer(Modifier.height(Space.sm))
        ProgressBar(fraction, if (done) Income else tint)
        if (!compact) {
            Spacer(Modifier.height(Space.sm))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (remaining > 0) "Kurang ${fmtIDR(remaining, hide)}" else "Sudah terkumpul",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
                Text(
                    "${(fraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = tint
                )
            }
        }
    }
}

@Composable
fun CategoryOptionRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) SurfaceSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = Space.md, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, MaterialTheme.colorScheme.secondary, size = 34.dp)
        Spacer(Modifier.width(Space.md))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = Ink,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Accent)
        }
    }
}

@Composable
fun LabelValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Ink
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Muted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = Accent,
    contentColor: Color = OnAccent
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = maxOf(52.dp, LocalMinimumInteractiveComponentSize.current)),
        enabled = enabled && !loading,
        shape = RoundedCornerShape(Radius.input),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Space.sm))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentColor: Color = Ink
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = maxOf(52.dp, LocalMinimumInteractiveComponentSize.current)),
        enabled = enabled,
        shape = RoundedCornerShape(Radius.input),
        border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Space.sm))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
