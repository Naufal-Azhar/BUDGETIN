package com.myduit.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.myduit.app.AppContainer
import com.myduit.app.data.Goal
import com.myduit.app.data.GoalDeposit
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.data.PhotoStore
import com.myduit.app.ui.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(container: AppContainer) {
    val vm: GoalsViewModel = viewModel(factory = vmFactory(container))
    val goals by vm.goals.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var err by remember { mutableStateOf<String?>(null) }

    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<GoalWithProgress?>(null) }
    var detailGoal by remember { mutableStateOf<GoalWithProgress?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showForm = true
            }, containerColor = Jago) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah")
            }
        }
    ) { inner ->
        GoalsBody(inner = inner, goals = goals, hide = hide, onGoalClick = { detailGoal = it })
    }

    if (showForm) {
        GoalFormDialog(
            container = container,
            editing = editing,
            onDismiss = { showForm = false },
            onSaved = { showForm = false }
        )
    }

    detailGoal?.let { g ->
        GoalDetailSheet(
            goal = g,
            vm = vm,
            hide = hide,
            onDismiss = { detailGoal = null },
            onEdit = {
                detailGoal = null
                editing = g
                showForm = true
            },
            onMarkDone = {
                scope.launch {
                    runCatching { vm.markDone(g.id) }
                        .onFailure { err = it.message }
                    detailGoal = null
                }
            },
            onDelete = {
                scope.launch {
                    runCatching { vm.delete(Goal(g.id, g.title, g.targetAmount, g.period, g.deadline, g.status, g.photo, g.barcode, g.createdAt)) }
                        .onFailure { err = it.message }
                    detailGoal = null
                }
            },
            err = err
        )
    }
}

@Composable
private fun GoalsBody(
    inner: PaddingValues,
    goals: List<GoalWithProgress>,
    hide: Boolean,
    onGoalClick: (GoalWithProgress) -> Unit
) {
    if (goals.isEmpty()) {
        Box(Modifier.padding(inner).fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Belum ada target", color = InkSoft)
        }
    } else {
        LazyColumn(
            modifier = Modifier.padding(inner),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(goals, key = { it.id }) { g ->
                GoalCard(g, hide, onClick = { onGoalClick(g) }, modifier = Modifier.animateItem())
            }
        }
    }
}

/** Stub for AS Preview. */
@Composable
fun GoalsPreviewContent(goals: List<GoalWithProgress>, hide: Boolean) {
    Scaffold { inner ->
        GoalsBody(inner = inner, goals = goals, hide = hide, onGoalClick = {})
    }
}

@Composable
private fun GoalCard(g: GoalWithProgress, hide: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pct = (g.deposited.toFloat() / g.targetAmount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val ctx = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(Dim.card),
        color = Surface
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val photoUri = PhotoStore.fileForPath(ctx, g.photo)?.let { Uri.fromFile(it) }
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Text(emojiForGoal(g.title), style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(8.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(g.title, fontWeight = FontWeight.Medium)
                    Text(fmtDateFull(g.deadline), style = MaterialTheme.typography.bodySmall, color = InkSoft)
                }
                if (g.status == "done") {
                    AssistChip(onClick = {}, label = { Text("Selesai") }, leadingIcon = { Icon(Icons.Filled.Check, null) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("${fmtIDR(g.deposited, hide)} / ${fmtIDR(g.targetAmount, hide)}", style = MaterialTheme.typography.bodyMedium)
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
                        .background(Jago)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalFormDialog(
    container: AppContainer,
    editing: GoalWithProgress?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val vm: GoalsViewModel = viewModel(factory = vmFactory(container))
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var err by remember { mutableStateOf<String?>(null) }

    var title by remember { mutableStateOf(editing?.title ?: "") }
    var target by remember { mutableStateOf(editing?.targetAmount?.toString() ?: "") }
    var period by remember { mutableStateOf(editing?.period ?: "monthly") }
    var deadline by remember { mutableStateOf(editing?.deadline ?: defaultDeadline(period)) }
    var photoPath by remember { mutableStateOf(editing?.photo) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberPhotoPicker { uri -> photoUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = {
                scope.launch {
                    runCatching {
                        val amt = target.replace("[^0-9]".toRegex(), "").toLongOrNull() ?: 0L
                        require(amt > 0) { "Target harus > 0" }
                        require(title.isNotBlank()) { "Judul wajib" }
                        val path = if (photoUri != null) vm.savePhoto(photoUri!!) else photoPath
                        vm.save(
                            id = editing?.id ?: 0L,
                            title = title, targetAmount = amt, period = period,
                            deadline = deadline, photoPath = path
                        )
                    }.onSuccess { onSaved() }
                        .onFailure { err = it.message ?: "Gagal" }
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
        title = { Text(if (editing == null) "Target Baru" else "Edit Target") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama barang") }, singleLine = true)
                OutlinedTextField(
                    value = target,
                    onValueChange = { s ->
                        target = if (s.isBlank()) "" else formatWithThousands(s)
                    },
                    label = { Text("Harga target (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row {
                    FilterChip(selected = period == "monthly", onClick = { period = "monthly"; deadline = defaultDeadline("monthly") }, label = { Text("Bulanan") })
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = period == "yearly", onClick = { period = "yearly"; deadline = defaultDeadline("yearly") }, label = { Text("Tahunan") })
                }
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("Tenggat (YYYY-MM-DD)") },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { picker.launch(imageOnlyRequest()) }) {
                        Icon(Icons.Filled.CameraAlt, null); Spacer(Modifier.width(4.dp)); Text("Foto")
                    }
                    Spacer(Modifier.width(8.dp))
                    val preview = photoUri ?: PhotoStore.fileForPath(ctx, photoPath)?.let { Uri.fromFile(it) }
                    if (preview != null) {
                        AsyncImage(model = preview, contentDescription = null, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)))
                    }
                }
                err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalDetailSheet(
    goal: GoalWithProgress,
    vm: GoalsViewModel,
    hide: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onMarkDone: () -> Unit,
    onDelete: () -> Unit,
    err: String?
) {
    val deposits by vm.deposits(goal.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var showDeposit by remember { mutableStateOf(false) }
    var depAmt by remember { mutableStateOf("") }
    var depNote by remember { mutableStateOf("") }
    var depErr by remember { mutableStateOf<String?>(null) }

    val pct = (goal.deposited.toFloat() / goal.targetAmount.coerceAtLeast(1)).coerceIn(0f, 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Row {
                TextButton(onClick = onMarkDone) { Text("Sudah Dibeli") }
                TextButton(onClick = onEdit) { Text("Edit") }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Icon(Icons.Filled.Delete, null) }
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        },
        title = { Text(goal.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val photoUri = PhotoStore.fileForPath(ctx, goal.photo)?.let { Uri.fromFile(it) }
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
                Text("Terkumpul: ${fmtIDR(goal.deposited, hide)} / ${fmtIDR(goal.targetAmount, hide)}", fontWeight = FontWeight.SemiBold)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(PillBg)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(pct)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Jago)
                    )
                }
                Text("Tenggat: ${fmtDateFull(goal.deadline)}", style = MaterialTheme.typography.bodySmall, color = InkSoft)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { showDeposit = !showDeposit }) {
                        Icon(Icons.Filled.Add, null); Spacer(Modifier.width(4.dp)); Text("Setor")
                    }
                }
                if (showDeposit) {
                    OutlinedTextField(
                        value = depAmt,
                        onValueChange = { s ->
                            depAmt = if (s.isBlank()) "" else formatWithThousands(s)
                        },
                        label = { Text("Nominal setor (Rp)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(value = depNote, onValueChange = { depNote = it }, label = { Text("Catatan") }, singleLine = true)
                    Button(onClick = {
                        scope.launch {
                            runCatching {
                                val amt = depAmt.replace("[^0-9]".toRegex(), "").toLongOrNull() ?: 0L
                                require(amt > 0) { "Setoran harus > 0" }
                                vm.addDeposit(goal.id, amt, todayIso(), depNote)
                                depAmt = ""; depNote = ""; showDeposit = false
                            }.onFailure { depErr = it.message }
                        }
                    }) { Text("Tambah Setor") }
                    depErr?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }

                Text("Riwayat setoran", fontWeight = FontWeight.SemiBold)
                if (deposits.isEmpty()) {
                    Text("Belum ada setoran", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                } else {
                    deposits.forEach { d ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(fmtIDR(d.amount, hide))
                                Text("${fmtDateShort(d.date)} ${d.note}", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                            }
                            IconButton(onClick = {
                                scope.launch { vm.deleteDeposit(d) }
                            }) { Icon(Icons.Filled.Delete, null) }
                        }
                    }
                }
                err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    )
}
