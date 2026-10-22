package com.myduit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.CategoryTotal
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.data.TrxTotals
import com.myduit.app.ui.*
import androidx.compose.ui.platform.LocalContext

@Composable
fun DashboardScreen(container: AppContainer) {
    val vm: DashboardViewModel = viewModel(factory = vmFactory(container))
    val totals by vm.totals.collectAsStateWithLifecycle()
    val breakdown by vm.breakdown.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    DashboardContent(totals, breakdown, categories, goals, hide)
}

@Composable
fun DashboardContent(
    totals: TrxTotals,
    breakdown: List<CategoryTotal>,
    categories: List<Category>,
    goals: List<GoalWithProgress>,
    hide: Boolean
) {
    // LazyColumn (bukan Column + verticalScroll) agar hanya item terlihat yang dikompos.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("title") {
            Text("Myduit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        // Hero saldo bulan ini
        item("hero") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Dim.card))
                    .background(Brush.linearGradient(listOf(Jago, JagoDark)))
                    .padding(20.dp)
            ) {
                Column {
                    Text("Sisa bulan ini", color = Ink, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        fmtIDR(totals.income - totals.expense, hide),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeroChip("Masuk", fmtIDR(totals.income, hide))
                        HeroChip("Keluar", fmtIDR(totals.expense, hide))
                    }
                }
            }
        }

        // Ringkasan tahun
        item("year") { YearCard(breakdown, categories, hide) }

        // Bar kategori
        val expense = breakdown.filter { it.type == "expense" }
        if (expense.isNotEmpty()) {
            val max = (expense.maxOfOrNull { it.total } ?: 1L).coerceAtLeast(1)
            item("cat-header") {
                Text("Pengeluaran per kategori", fontWeight = FontWeight.SemiBold)
            }
            items(expense, key = { "cat-${it.categoryId}" }) { ct ->
                val cat = categories.firstOrNull { it.id == ct.categoryId }
                CategoryBar(cat?.name ?: "?", ct.total, max, hide, Modifier.animateItem())
            }
        }

        // Target aktif mini
        val active = goals.filter { it.status == "active" }.take(3)
        if (active.isNotEmpty()) {
            item("goal-header") {
                Text("Target aktif", fontWeight = FontWeight.SemiBold)
            }
            items(active, key = { "goal-${it.id}" }) { g ->
                GoalMiniCard(g, hide, Modifier.animateItem())
            }
        }
        item("bottom-space") { Spacer(Modifier.height(80.dp)) }
    }
}

/** Stub for AS Preview — wraps DashboardContent with sample data. */
@Composable
fun DashboardPreviewContent(
    totals: TrxTotals,
    categories: List<Category>,
    goals: List<GoalWithProgress>,
    hide: Boolean
) {
    val breakdown = listOf<CategoryTotal>()
    DashboardContent(totals, breakdown, categories, goals, hide)
}

@Composable
private fun HeroChip(label: String, value: String) {
    Surface(color = Color.White.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Ink)
            Text(value, fontWeight = FontWeight.SemiBold, color = Ink)
        }
    }
}

@Composable
private fun YearCard(
    breakdown: List<com.myduit.app.data.CategoryTotal>,
    categories: List<com.myduit.app.data.Category>,
    hide: Boolean
) {
    val yearIn = breakdown.filter { it.type == "income" }.sumOf { it.total }
    val yearOut = breakdown.filter { it.type == "expense" }.sumOf { it.total }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dim.card),
        color = Surface
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Tahun ini", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Pemasukan", color = InkSoft)
                Text(fmtIDR(yearIn, hide), fontWeight = FontWeight.SemiBold, color = Income)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Pengeluaran", color = InkSoft)
                Text(fmtIDR(yearOut, hide), fontWeight = FontWeight.SemiBold, color = Expense)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Selisih", color = InkSoft)
                Text(fmtIDR(yearIn - yearOut, hide), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CategoryBar(name: String, total: Long, max: Long, hide: Boolean, modifier: Modifier = Modifier) {
    val pct = (total.toFloat() / max).coerceIn(0f, 1f)
    Column(modifier.padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodyMedium)
            Text(fmtIDR(total, hide), style = MaterialTheme.typography.bodySmall, color = InkSoft)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(PillBg)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(pct)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(JagoDark)
            )
        }
    }
}

@Composable
private fun GoalMiniCard(g: GoalWithProgress, hide: Boolean, modifier: Modifier = Modifier) {
    val pct = (g.deposited.toFloat() / g.targetAmount.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Surface
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emojiForGoal(g.title), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(8.dp))
                Text(g.title, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text("${(pct * 100).toInt()}%", color = JagoDark, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(PillBg)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(pct)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Jago)
                )
            }
            Text("${fmtIDR(g.deposited, hide)} / ${fmtIDR(g.targetAmount, hide)}", style = MaterialTheme.typography.bodySmall, color = InkSoft)
        }
    }
}
