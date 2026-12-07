package com.myduit.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.myduit.app.data.Category
import com.myduit.app.data.CategoryTotal
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.data.Transaction
import com.myduit.app.ui.components.CashFlowDonutChart
import com.myduit.app.ui.components.CategoryProgressList
import com.myduit.app.ui.components.GoalCard
import com.myduit.app.ui.components.MetricCard
import com.myduit.app.ui.components.MyduitCard
import com.myduit.app.ui.PillShape
import com.myduit.app.ui.components.SectionHeader
import com.myduit.app.ui.components.TransactionCard
import com.myduit.app.ui.fmtIDR

/**
 * Previews komponen premium untuk Android Studio Design view. Tidak dipakai runtime.
 */
@Preview(name = "Hero & metric cards", showBackground = true, widthDp = 380, heightDp = 420)
@Composable
fun HeroAndMetricPreview() {
    MyduitThemePreview {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            Column(
                Modifier.padding(Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                Surface(
                    shape = CardShape,
                    color = Accent,
                    contentColor = OnAccent,
                    shadowElevation = 16.dp
                ) {
                    Column(Modifier.padding(Space.xxl)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Total Saldo",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnAccent.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(shape = PillShape, color = OnAccent.copy(alpha = 0.1f)) {
                                Text(
                                    "November 2026",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnAccent,
                                    modifier = Modifier.padding(horizontal = Space.md, vertical = 5.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(Space.sm))
                        Text(
                            fmtIDR(24_500_000),
                            style = MaterialTheme.typography.displayMedium,
                            color = OnAccent
                        )
                        Spacer(Modifier.height(Space.xl))
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.xxl)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(
                                    Modifier
                                        .size(7.dp)
                                        .background(Color(0xFF0B6B4F), CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "+Rp 8,5 jt",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OnAccent
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(
                                    Modifier
                                        .size(7.dp)
                                        .background(Color(0xFF9B2C2C), CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "-Rp 1,2 jt",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OnAccent
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                    MetricCard(
                        "Pemasukan",
                        "Rp 8,5 jt",
                        Icons.AutoMirrored.Filled.TrendingUp,
                        Income,
                        Modifier.weight(1f)
                    )
                    MetricCard(
                        "Pengeluaran",
                        "Rp 1,2 jt",
                        Icons.AutoMirrored.Filled.TrendingDown,
                        Expense,
                        Modifier.weight(1f)
                    )
                    MetricCard(
                        "Sisa",
                        "Rp 7,3 jt",
                        Icons.Filled.AccountBalanceWallet,
                        ChartBlue,
                        Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Preview(name = "Chart & category", showBackground = true, widthDp = 380, heightDp = 620)
@Composable
fun ChartAndCategoryPreview() {
    MyduitThemePreview {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            Column(
                Modifier.padding(Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.lg)
            ) {
                MyduitCard {
                    SectionHeader("Arus kas", subtitle = "November 2026")
                    Spacer(Modifier.height(Space.lg))
                    CashFlowDonutChart(
                        income = 8_500_000,
                        expense = 1_250_000,
                        hide = false
                    )
                }
                MyduitCard {
                    SectionHeader("Pengeluaran per kategori", subtitle = "November 2026")
                    Spacer(Modifier.height(Space.lg))
                    CategoryProgressList(sampleBreakdown(), sampleCategories(), hide = false)
                }
            }
        }
    }
}

@Preview(name = "Goal card", showBackground = true, widthDp = 380, heightDp = 260)
@Composable
fun GoalCardPreview() {
    MyduitThemePreview {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            Column(Modifier.padding(Space.xl)) {
                GoalCard(sampleGoal(), hide = false, onClick = {})
            }
        }
    }
}

@Preview(name = "Transaction card", showBackground = true, widthDp = 380, heightDp = 180)
@Composable
fun TransactionCardPreview() {
    MyduitThemePreview {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            Column(Modifier.padding(Space.xl)) {
                TransactionCard(
                    transaction = sampleTransaction(),
                    categoryName = "Makan & Minum",
                    hide = false,
                    onClick = {}
                )
            }
        }
    }
}

private fun sampleCategories() = listOf(
    Category(id = 1, name = "Gaji", type = "income"),
    Category(id = 2, name = "Bonus", type = "income"),
    Category(id = 7, name = "Makan & Minum", type = "expense"),
    Category(id = 8, name = "Transportasi", type = "expense"),
    Category(id = 9, name = "Tagihan", type = "expense"),
    Category(id = 10, name = "Belanja", type = "expense")
)

private fun sampleBreakdown() = listOf(
    CategoryTotal(categoryId = 7, type = "expense", total = 1_250_000),
    CategoryTotal(categoryId = 8, type = "expense", total = 640_000),
    CategoryTotal(categoryId = 9, type = "expense", total = 480_000),
    CategoryTotal(categoryId = 10, type = "expense", total = 320_000)
)

private fun sampleGoal() = GoalWithProgress(
    id = 1,
    title = "Laptop baru",
    targetAmount = 15_000_000,
    period = "yearly",
    deadline = "2026-12-31",
    status = "active",
    photo = null,
    barcode = null,
    createdAt = "",
    deposited = 6_500_000
)

private fun sampleTransaction() = Transaction(
    id = 2,
    type = "expense",
    amount = 35_000,
    categoryId = 7,
    note = "Makan siang",
    date = "2026-11-17"
)
