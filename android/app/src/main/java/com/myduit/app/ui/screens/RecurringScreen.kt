package com.myduit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.RecurringTemplate
import com.myduit.app.data.Wallet
import com.myduit.app.ui.Accent
import com.myduit.app.ui.Bg
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.ChartBlue
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Income
import com.myduit.app.ui.Ink
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.InputShape
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.OnAccent
import com.myduit.app.ui.PillShape
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.categoryIcon
import com.myduit.app.ui.chartColor
import com.myduit.app.ui.components.ConfirmDialog
import com.myduit.app.ui.components.EmptyState
import com.myduit.app.ui.components.IconBadge
import com.myduit.app.ui.components.MyduitCard
import com.myduit.app.ui.components.MyduitDatePickerDialog
import com.myduit.app.ui.components.PillChip
import com.myduit.app.ui.components.PrimaryButton
import com.myduit.app.ui.components.SectionHeader
import com.myduit.app.ui.fmtDateFull
import com.myduit.app.ui.fmtIDR
import com.myduit.app.ui.formatWithThousands
import com.myduit.app.ui.recurringFrequencyLabel
import com.myduit.app.ui.walletIcon
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun RecurringScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: RecurringViewModel = viewModel(factory = vmFactory(container))
    val templates by vm.templates.collectAsStateWithLifecycle()
    val dueCount = templates.count { it.active && it.nextDue <= LocalDate.now().toString() }
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<RecurringTemplate?>(null) }
    var toDelete by remember { mutableStateOf<RecurringTemplate?>(null) }
    var showRunDue by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }

    val walletNames = remember(wallets) { wallets.associate { it.id to it.name } }
    val activeCount = templates.count { it.active }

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
                    showEditor = true
                },
                containerColor = Accent,
                contentColor = OnAccent,
                shape = RoundedCornerShape(20.dp),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Template") }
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
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            item("header") {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Transaksi berulang",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Ink
                            )
                            Text(
                                "Catat otomatis saat jatuh tempo",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.lg))
                    MyduitCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Filled.EventRepeat, ChartBlue, size = 48.dp)
                            Spacer(Modifier.width(Space.md))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "$activeCount template aktif",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Ink
                                )
                                Text(
                                    if (dueCount > 0) "$dueCount jatuh tempo" else "Semua sudah terkini",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (dueCount > 0) Expense else Muted
                                )
                            }
                        }
                        Spacer(Modifier.height(Space.lg))
                        PrimaryButton(
                            text = if (dueCount > 0) "Jalankan jatuh tempo ($dueCount)" else "Tidak ada yang jatuh tempo",
                            onClick = { showRunDue = true },
                            modifier = Modifier.fillMaxWidth(),
                            loading = running,
                            enabled = dueCount > 0 && !running,
                            icon = Icons.Filled.PlayArrow
                        )
                    }
                }
            }

            item("list-header") {
                SectionHeader(
                    title = "Daftar template",
                    subtitle = "Bisa dijeda kapan saja"
                )
            }

            if (templates.isEmpty()) {
                item("empty") {
                    MyduitCard {
                        EmptyState(
                            icon = Icons.Filled.EventRepeat,
                            title = "Belum ada template",
                            subtitle = "Buat transaksi berulang untuk gaji, tagihan, atau langganan.",
                            actionLabel = "Buat template",
                            onAction = {
                                editing = null
                                showEditor = true
                            }
                        )
                    }
                }
            } else {
                items(templates, key = { it.id }) { template ->
                    RecurringCard(
                        template = template,
                        categoryName = categories.firstOrNull { it.id == template.categoryId }?.name
                            ?: "Lainnya",
                        walletName = template.walletId?.let { walletNames[it] },
                        hide = hide,
                        onToggle = { active ->
                            scope.launch {
                                runCatching { vm.setActive(template.id, active) }
                                    .onFailure { snackbar.showSnackbar(it.message ?: "Gagal mengubah template") }
                            }
                        },
                        onEdit = {
                            editing = template
                            showEditor = true
                        },
                        onDelete = { toDelete = template }
                    )
                }
            }
        }
    }

    if (showEditor) {
        RecurringEditorSheet(
            editing = editing,
            categories = categories,
            wallets = wallets,
            onDismiss = {
                showEditor = false
                editing = null
            },
            onSubmit = { template -> vm.save(template) },
            onSaved = {
                scope.launch {
                    snackbar.showSnackbar(if (editing == null) "Template dibuat" else "Template diperbarui")
                }
            }
        )
    }

    if (showRunDue) {
        ConfirmDialog(
            title = "Jalankan transaksi jatuh tempo?",
            message = "$dueCount template akan dicatat sebagai transaksi hari ini. Jadwal berikutnya otomatis dimajukan.",
            confirmLabel = "Jalankan",
            onDismiss = { showRunDue = false },
            onConfirm = {
                scope.launch {
                    running = true
                    runCatching { vm.runDue() }
                        .onSuccess { count ->
                            running = false
                            snackbar.showSnackbar("$count transaksi dibuat")
                        }
                        .onFailure {
                            running = false
                            snackbar.showSnackbar(it.message ?: "Gagal menjalankan template")
                        }
                }
            }
        )
    }

    toDelete?.let { template ->
        ConfirmDialog(
            title = "Hapus template?",
            message = "Template \"${template.note.ifBlank { "Tanpa catatan" }}\" akan dihapus. Transaksi yang sudah tercipta tetap ada.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { toDelete = null },
            onConfirm = {
                scope.launch {
                    runCatching { vm.delete(template) }
                        .onSuccess { snackbar.showSnackbar("Template dihapus") }
                        .onFailure { snackbar.showSnackbar(it.message ?: "Gagal menghapus template") }
                }
            }
        )
    }
}

@Composable
private fun RecurringCard(
    template: RecurringTemplate,
    categoryName: String,
    walletName: String?,
    hide: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MyduitCard(onClick = onEdit, contentPadding = PaddingValues(Space.lg)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                categoryIcon(categoryName, template.type),
                chartColor(template.categoryId.toInt()),
                size = 42.dp
            )
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(
                    categoryName,
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    buildString {
                        append(recurringFrequencyLabel(template.frequency))
                        append(" · ")
                        append(fmtDateFull(template.nextDue))
                        if (!walletName.isNullOrBlank()) append(" · $walletName")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                (if (template.type == "income") "+" else "-") + fmtIDR(template.amount, hide),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (template.type == "income") Income else Expense
            )
        }
        if (template.note.isNotBlank()) {
            Spacer(Modifier.height(Space.sm))
            Text(
                template.note,
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(Space.sm))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = template.active,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnAccent,
                    checkedTrackColor = Accent,
                    checkedBorderColor = Accent,
                    uncheckedThumbColor = InkSoft,
                    uncheckedTrackColor = SurfaceSoft,
                    uncheckedBorderColor = Line
                )
            )
            Spacer(Modifier.width(Space.sm))
            Text(
                if (template.active) "Aktif" else "Dijeda",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus template", tint = Expense)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecurringEditorSheet(
    editing: RecurringTemplate?,
    categories: List<Category>,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onSubmit: suspend (RecurringTemplate) -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember(editing?.id) { mutableStateOf(editing?.type ?: "expense") }
    var amount by remember(editing?.id) {
        mutableStateOf(editing?.amount?.toString()?.let(::formatWithThousands) ?: "")
    }
    var categoryId by remember(editing?.id) {
        mutableLongStateOf(
            editing?.categoryId
                ?: categories.firstOrNull { it.type == type }?.id
                ?: 0L
        )
    }
    var walletId by remember(editing?.id) { mutableStateOf(editing?.walletId) }
    var note by remember(editing?.id) { mutableStateOf(editing?.note ?: "") }
    var frequency by remember(editing?.id) { mutableStateOf(editing?.frequency ?: "monthly") }
    var nextDue by remember(editing?.id) {
        mutableStateOf(
            editing?.nextDue?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.now()
        )
    }
    var active by remember(editing?.id) { mutableStateOf(editing?.active ?: true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val availableCategories = categories.filter { it.type == type }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        containerColor = CardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = Space.xl)
                .padding(bottom = Space.xl)
        ) {
            Text(
                if (editing == null) "Template baru" else "Edit template",
                style = MaterialTheme.typography.headlineSmall,
                color = Ink
            )
            Text(
                "Transaksi dicatat saat kamu menekan jalankan",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
            Spacer(Modifier.height(Space.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                PillChip(
                    text = "Pengeluaran",
                    selected = type == "expense",
                    onClick = {
                        type = "expense"
                        categoryId = categories.firstOrNull { it.type == "expense" }?.id ?: 0L
                    }
                )
                PillChip(
                    text = "Pemasukan",
                    selected = type == "income",
                    onClick = {
                        type = "income"
                        categoryId = categories.firstOrNull { it.type == "income" }?.id ?: 0L
                    }
                )
            }
            Spacer(Modifier.height(Space.lg))
            OutlinedTextField(
                value = amount,
                onValueChange = { value ->
                    amount = if (value.isBlank()) "" else formatWithThousands(value)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Nominal", color = Muted) },
                leadingIcon = {
                    Text("Rp", style = MaterialTheme.typography.titleMedium, color = InkSoft)
                },
                singleLine = true,
                shape = InputShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors()
            )
            Spacer(Modifier.height(Space.md))
            Text("Kategori", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                availableCategories.forEach { category ->
                    PillChip(
                        text = category.name,
                        selected = categoryId == category.id,
                        onClick = { categoryId = category.id },
                        icon = categoryIcon(category.name, category.type)
                    )
                }
            }
            Spacer(Modifier.height(Space.md))
            Text("Dompet", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                PillChip(
                    text = "Tanpa dompet",
                    selected = walletId == null,
                    onClick = { walletId = null }
                )
                wallets.filter { !it.archived }.forEach { wallet ->
                    PillChip(
                        text = wallet.name,
                        selected = walletId == wallet.id,
                        onClick = { walletId = wallet.id },
                        icon = walletIcon(wallet.type)
                    )
                }
            }
            Spacer(Modifier.height(Space.md))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Catatan", color = Muted) },
                singleLine = true,
                shape = InputShape,
                colors = fieldColors()
            )
            Spacer(Modifier.height(Space.md))
            Text("Frekuensi", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                listOf("daily" to "Harian", "weekly" to "Mingguan", "monthly" to "Bulanan")
                    .forEach { (value, label) ->
                        PillChip(text = label, selected = frequency == value, onClick = { frequency = value })
                    }
            }
            Spacer(Modifier.height(Space.md))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
                shape = InputShape,
                color = SurfaceSoft,
                border = BorderStroke(1.dp, Line)
            ) {
                Row(
                    Modifier.padding(horizontal = Space.lg, vertical = Space.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Jatuh tempo ${fmtDateFull(nextDue.toString())}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Ubah",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Spacer(Modifier.height(Space.md))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = active,
                    onCheckedChange = { active = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnAccent,
                        checkedTrackColor = Accent,
                        checkedBorderColor = Accent
                    )
                )
                Spacer(Modifier.width(Space.sm))
                Text(
                    if (active) "Template aktif" else "Template dijeda",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink
                )
            }
            if (error != null) {
                Spacer(Modifier.height(Space.md))
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = Expense)
            }
            Spacer(Modifier.height(Space.xl))
            PrimaryButton(
                text = "Simpan template",
                onClick = {
                    val parsed = amount.filter { it.isDigit() }.toLongOrNull() ?: 0L
                    when {
                        parsed <= 0L -> error = "Nominal harus > 0"
                        categoryId <= 0L -> error = "Pilih kategori"
                        else -> scope.launch {
                            saving = true
                            error = null
                            runCatching {
                                onSubmit(
                                    RecurringTemplate(
                                        id = editing?.id ?: 0L,
                                        type = type,
                                        amount = parsed,
                                        categoryId = categoryId,
                                        walletId = walletId,
                                        note = note.trim(),
                                        frequency = frequency,
                                        nextDue = nextDue.toString(),
                                        active = active,
                                        createdAt = editing?.createdAt ?: ""
                                    )
                                )
                            }.onSuccess {
                                saving = false
                                onSaved()
                                onDismiss()
                            }.onFailure {
                                saving = false
                                error = it.message ?: "Gagal menyimpan template"
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                loading = saving,
                enabled = !saving
            )
            Spacer(Modifier.height(Space.md))
        }
    }

    if (showDatePicker) {
        MyduitDatePickerDialog(
            initial = nextDue,
            onDismiss = { showDatePicker = false },
            onSelect = { nextDue = it }
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SurfaceSoft,
    unfocusedContainerColor = SurfaceSoft,
    focusedBorderColor = Accent,
    unfocusedBorderColor = Line,
    cursorColor = Accent
)
