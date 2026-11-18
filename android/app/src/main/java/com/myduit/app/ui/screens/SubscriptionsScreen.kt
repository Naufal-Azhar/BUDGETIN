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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Subscriptions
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
import androidx.compose.material3.TextButton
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
import com.myduit.app.data.Subscription
import com.myduit.app.data.Wallet
import com.myduit.app.ui.Accent
import com.myduit.app.ui.Bg
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.ChartPurple
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Income
import com.myduit.app.ui.Ink
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.InputShape
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.OnAccent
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
import com.myduit.app.ui.monthlySubscriptionEquivalent
import com.myduit.app.ui.subscriptionCycleLabel
import com.myduit.app.ui.walletIcon
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SubscriptionsScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: SubscriptionsViewModel = viewModel(factory = vmFactory(container))
    val subscriptions by vm.subscriptions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Subscription?>(null) }
    var toDelete by remember { mutableStateOf<Subscription?>(null) }
    var toPay by remember { mutableStateOf<Subscription?>(null) }
    var paying by remember { mutableStateOf(false) }

    val active = subscriptions.filter { it.active }
    val monthlyEquivalent = active.sumOf { monthlySubscriptionEquivalent(it.amount, it.cycle) }
    val walletNames = remember(wallets) { wallets.associate { it.id to it.name } }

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
                text = { Text("Langganan") }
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
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Langganan",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Ink
                            )
                            Text(
                                "Pantau biaya berulang bulanan",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.lg))
                    MyduitCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Setara per bulan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Muted
                                )
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    fmtIDR(monthlyEquivalent, hide),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = Ink
                                )
                                Text(
                                    "${active.size} langganan aktif",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Muted
                                )
                            }
                            IconBadge(Icons.Filled.Subscriptions, ChartPurple, size = 48.dp)
                        }
                    }
                }
            }

            item("list-header") {
                SectionHeader(
                    title = "Daftar langganan",
                    subtitle = "Tandai dibayar untuk mencatat transaksi"
                )
            }

            if (subscriptions.isEmpty()) {
                item("empty") {
                    MyduitCard {
                        EmptyState(
                            icon = Icons.Filled.Subscriptions,
                            title = "Belum ada langganan",
                            subtitle = "Tambahkan layanan berulang agar biayanya mudah dipantau.",
                            actionLabel = "Tambah langganan",
                            onAction = {
                                editing = null
                                showEditor = true
                            }
                        )
                    }
                }
            } else {
                items(subscriptions, key = { it.id }) { subscription ->
                    SubscriptionCard(
                        subscription = subscription,
                        walletName = subscription.walletId?.let { walletNames[it] },
                        hide = hide,
                        onToggle = { checked ->
                            scope.launch {
                                runCatching { vm.setActive(subscription.id, checked) }
                                    .onFailure { snackbar.showSnackbar(it.message ?: "Gagal mengubah langganan") }
                            }
                        },
                        onPay = { toPay = subscription },
                        onEdit = {
                            editing = subscription
                            showEditor = true
                        },
                        onDelete = { toDelete = subscription }
                    )
                }
            }
        }
    }

    if (showEditor) {
        SubscriptionEditorSheet(
            editing = editing,
            categories = categories.filter { it.type == "expense" },
            wallets = wallets,
            onDismiss = {
                showEditor = false
                editing = null
            },
            onSubmit = { subscription -> vm.save(subscription) },
            onSaved = {
                scope.launch {
                    snackbar.showSnackbar(if (editing == null) "Langganan ditambahkan" else "Langganan diperbarui")
                }
            }
        )
    }

    toPay?.let { subscription ->
        ConfirmDialog(
            title = "Tandai dibayar?",
            message = "Transaksi pengeluaran ${fmtIDR(subscription.amount, hide)} akan dicatat dan jadwal berikutnya dimajukan.",
            confirmLabel = "Tandai dibayar",
            onDismiss = { toPay = null },
            onConfirm = {
                scope.launch {
                    paying = true
                    runCatching { vm.markPaid(subscription) }
                        .onSuccess {
                            paying = false
                            snackbar.showSnackbar("Pembayaran dicatat")
                        }
                        .onFailure {
                            paying = false
                            snackbar.showSnackbar(it.message ?: "Gagal mencatat pembayaran")
                        }
                }
            }
        )
    }

    toDelete?.let { subscription ->
        ConfirmDialog(
            title = "Hapus langganan?",
            message = "Langganan \"${subscription.name}\" akan dihapus. Transaksi yang sudah tercatat tetap ada.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { toDelete = null },
            onConfirm = {
                scope.launch {
                    runCatching { vm.delete(subscription) }
                        .onSuccess { snackbar.showSnackbar("Langganan dihapus") }
                        .onFailure { snackbar.showSnackbar(it.message ?: "Gagal menghapus langganan") }
                }
            }
        )
    }
}

@Composable
private fun SubscriptionCard(
    subscription: Subscription,
    walletName: String?,
    hide: Boolean,
    onToggle: (Boolean) -> Unit,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MyduitCard(onClick = onEdit, contentPadding = PaddingValues(Space.lg)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Filled.Subscriptions, ChartPurple, size = 42.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(
                    subscription.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    buildString {
                        append(subscriptionCycleLabel(subscription.cycle))
                        append(" · ")
                        append(fmtDateFull(subscription.nextDue))
                        if (!walletName.isNullOrBlank()) append(" · $walletName")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                fmtIDR(subscription.amount, hide),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
        }
        Spacer(Modifier.height(Space.sm))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = subscription.active,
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
                if (subscription.active) "Aktif" else "Nonaktif",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onPay, enabled = subscription.active) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Income)
                Spacer(Modifier.width(Space.xs))
                Text("Dibayar", color = Income)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus langganan", tint = Expense)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionEditorSheet(
    editing: Subscription?,
    categories: List<Category>,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onSubmit: suspend (Subscription) -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var amount by remember(editing?.id) {
        mutableStateOf(editing?.amount?.toString()?.let(::formatWithThousands) ?: "")
    }
    var cycle by remember(editing?.id) { mutableStateOf(editing?.cycle ?: "monthly") }
    var categoryId by remember(editing?.id) {
        mutableLongStateOf(editing?.categoryId ?: categories.firstOrNull()?.id ?: 0L)
    }
    var walletId by remember(editing?.id) { mutableStateOf(editing?.walletId) }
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
                if (editing == null) "Langganan baru" else "Edit langganan",
                style = MaterialTheme.typography.headlineSmall,
                color = Ink
            )
            Text(
                "Biaya berulang tetap terkendali",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
            Spacer(Modifier.height(Space.lg))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Nama layanan", color = Muted) },
                singleLine = true,
                shape = InputShape,
                colors = fieldColors()
            )
            Spacer(Modifier.height(Space.md))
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
            Text("Siklus", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                listOf("weekly" to "Mingguan", "monthly" to "Bulanan", "yearly" to "Tahunan")
                    .forEach { (value, label) ->
                        PillChip(text = label, selected = cycle == value, onClick = { cycle = value })
                    }
            }
            Spacer(Modifier.height(Space.md))
            Text("Kategori", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                categories.forEach { category ->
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
                    if (active) "Langganan aktif" else "Langganan nonaktif",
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
                text = "Simpan langganan",
                onClick = {
                    val parsed = amount.filter { it.isDigit() }.toLongOrNull() ?: 0L
                    when {
                        name.isBlank() -> error = "Nama layanan wajib diisi"
                        parsed <= 0L -> error = "Nominal harus > 0"
                        categoryId <= 0L -> error = "Pilih kategori"
                        else -> scope.launch {
                            saving = true
                            error = null
                            runCatching {
                                onSubmit(
                                    Subscription(
                                        id = editing?.id ?: 0L,
                                        name = name.trim(),
                                        amount = parsed,
                                        cycle = cycle,
                                        nextDue = nextDue.toString(),
                                        categoryId = categoryId,
                                        walletId = walletId,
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
                                error = it.message ?: "Gagal menyimpan langganan"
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
