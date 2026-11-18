package com.myduit.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myduit.app.AppContainer
import com.myduit.app.data.Goal
import com.myduit.app.data.GoalDeposit
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.ui.Accent
import com.myduit.app.ui.Bg
import com.myduit.app.ui.ChartBlue
import com.myduit.app.ui.Ink
import com.myduit.app.ui.Muted
import com.myduit.app.ui.OnAccent
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.components.EmptyState
import com.myduit.app.ui.components.GoalCard
import com.myduit.app.ui.components.GoalDetailSheet
import com.myduit.app.ui.components.GoalFormSheet
import com.myduit.app.ui.components.IconBadge
import com.myduit.app.ui.components.MyduitCard
import com.myduit.app.ui.components.PillChip
import com.myduit.app.ui.components.ProgressBar
import com.myduit.app.ui.fmtIDR
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun GoalsScreen(container: AppContainer) {
    val vm: GoalsViewModel = viewModel(factory = vmFactory(container))
    val goals by vm.goals.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var filter by remember { mutableStateOf("all") }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<GoalWithProgress?>(null) }
    var detail by remember { mutableStateOf<GoalWithProgress?>(null) }

    val depositsFlow: Flow<List<GoalDeposit>> = remember(detail?.id) {
        detail?.let { vm.deposits(it.id) } ?: flowOf(emptyList())
    }
    val deposits by depositsFlow.collectAsStateWithLifecycle(emptyList())

    val filtered = when (filter) {
        "active" -> goals.filter { it.status == "active" }
        "done" -> goals.filter { it.status == "done" }
        else -> goals
    }

    val totalSaved = goals.sumOf { it.deposited }
    val totalTarget = goals.sumOf { it.targetAmount }
    val overallFraction = if (totalTarget > 0) {
        (totalSaved.toFloat() / totalTarget).coerceIn(0f, 1f)
    } else {
        0f
    }
    val activeCount = goals.count { it.status == "active" }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceSoft,
                    contentColor = Ink,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editing = null
                    showForm = true
                },
                containerColor = Accent,
                contentColor = OnAccent,
                shape = RoundedCornerShape(20.dp),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Target") }
            )
        }
    ) { inner ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(
                start = Space.xl,
                end = Space.xl,
                top = Space.lg,
                bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            item("header") {
                Column {
                    Text(
                        "Target",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Ink
                    )
                    Text(
                        "Wujudkan rencanamu, satu setoran setiap kali",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }

            item("summary") {
                MyduitCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Total tabungan",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted
                            )
                            Spacer(Modifier.height(Space.xs))
                            Text(
                                fmtIDR(totalSaved, hide),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Ink
                            )
                            Text(
                                "dari ${fmtIDR(totalTarget, hide)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                        IconBadge(Icons.Filled.Savings, ChartBlue, size = 50.dp)
                    }
                    Spacer(Modifier.height(Space.lg))
                    ProgressBar(overallFraction, Accent, height = 10.dp)
                    Spacer(Modifier.height(Space.sm))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "$activeCount target aktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                        Text(
                            "${(overallFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            item("filters") {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    PillChip("Semua", filter == "all", { filter = "all" })
                    PillChip("Aktif", filter == "active", { filter = "active" })
                    PillChip("Selesai", filter == "done", { filter = "done" })
                }
            }

            if (filtered.isEmpty()) {
                item("empty") {
                    MyduitCard {
                        EmptyState(
                            icon = Icons.Filled.Flag,
                            title = if (goals.isEmpty()) "Belum ada target" else "Tidak ada target di filter ini",
                            subtitle = if (goals.isEmpty()) {
                                "Buat target pertamamu dan mulai menabung sedikit demi sedikit."
                            } else {
                                "Coba tampilkan semua target."
                            },
                            actionLabel = if (goals.isEmpty()) "Buat target" else "Tampilkan semua",
                            onAction = {
                                if (goals.isEmpty()) {
                                    editing = null
                                    showForm = true
                                } else {
                                    filter = "all"
                                }
                            }
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { goal ->
                    GoalCard(
                        goal = goal,
                        hide = hide,
                        onClick = { detail = goal },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    if (showForm) {
        GoalFormSheet(
            editing = editing,
            onDismiss = {
                showForm = false
                editing = null
            },
            onSubmit = { draft ->
                vm.save(
                    id = draft.id,
                    title = draft.title,
                    targetAmount = draft.targetAmount,
                    period = draft.period,
                    deadline = draft.deadline,
                    photoPath = draft.photoPath,
                    newPhoto = draft.newPhoto,
                    status = draft.status,
                    barcode = draft.barcode,
                    createdAt = draft.createdAt
                )
            },
            onSaved = {
                scope.launch {
                    snackbar.showSnackbar(
                        if (editing == null) "Target dibuat" else "Target diperbarui"
                    )
                }
            }
        )
    }

    detail?.let { goal ->
        GoalDetailSheet(
            goal = goal,
            deposits = deposits,
            hide = hide,
            onDismiss = { detail = null },
            onEdit = {
                detail = null
                editing = goal
                showForm = true
            },
            onMarkDone = {
                scope.launch {
                    runCatching { vm.markDone(goal.id) }
                        .onSuccess {
                            detail = null
                            snackbar.showSnackbar("Target ditandai selesai")
                        }
                        .onFailure { snackbar.showSnackbar(it.message ?: "Gagal menandai target") }
                }
            },
            onDelete = {
                scope.launch {
                    runCatching { vm.delete(goal.toGoal()) }
                        .onSuccess {
                            detail = null
                            snackbar.showSnackbar("Target dihapus")
                        }
                        .onFailure { snackbar.showSnackbar(it.message ?: "Gagal menghapus target") }
                }
            },
            onAddDeposit = { amount, date, note ->
                vm.addDeposit(goal.id, amount, date, note)
            },
            onDeleteDeposit = { deposit -> vm.deleteDeposit(deposit) },
            onMessage = { message ->
                scope.launch { snackbar.showSnackbar(message) }
            }
        )
    }
}

private fun GoalWithProgress.toGoal(): Goal = Goal(
    id = id,
    title = title,
    targetAmount = targetAmount,
    period = period,
    deadline = deadline,
    status = status,
    photo = photo,
    barcode = barcode,
    createdAt = createdAt
)
