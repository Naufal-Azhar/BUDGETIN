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
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Unarchive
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
import com.myduit.app.data.Transfer
import com.myduit.app.data.Wallet
import com.myduit.app.data.WalletWithBalance
import com.myduit.app.ui.Accent
import com.myduit.app.ui.Bg
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Ink
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.InputShape
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.OnAccent
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.chartColor
import com.myduit.app.ui.components.ConfirmDialog
import com.myduit.app.ui.components.EmptyState
import com.myduit.app.ui.components.IconBadge
import com.myduit.app.ui.components.MyduitCard
import com.myduit.app.ui.components.PillChip
import com.myduit.app.ui.components.PrimaryButton
import com.myduit.app.ui.components.SecondaryButton
import com.myduit.app.ui.components.SectionHeader
import com.myduit.app.ui.fmtDateFull
import com.myduit.app.ui.fmtDateShort
import com.myduit.app.ui.fmtIDR
import com.myduit.app.ui.formatWithThousands
import com.myduit.app.ui.walletIcon
import com.myduit.app.ui.walletTypeLabel
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun WalletsScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: WalletsViewModel = viewModel(factory = vmFactory(container))
    val wallets by vm.wallets.collectAsStateWithLifecycle()
    val transfers by vm.transfers.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var showWalletEditor by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletWithBalance?>(null) }
    var showTransfer by remember { mutableStateOf(false) }
    var walletToDelete by remember { mutableStateOf<WalletWithBalance?>(null) }
    var transferToDelete by remember { mutableStateOf<Transfer?>(null) }

    val activeWallets = wallets.filter { !it.archived }
    val totalBalance = wallets.sumOf { it.balance }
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
                    editingWallet = null
                    showWalletEditor = true
                },
                containerColor = Accent,
                contentColor = OnAccent,
                shape = RoundedCornerShape(20.dp),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Dompet") }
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
                                "Dompet",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Ink
                            )
                            Text(
                                "Kelola sumber dana dan transfer",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.lg))
                    MyduitCard {
                        Text(
                            "Total saldo dompet",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            fmtIDR(totalBalance, hide),
                            style = MaterialTheme.typography.headlineLarge,
                            color = Ink
                        )
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            "${activeWallets.size} dompet aktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                        Spacer(Modifier.height(Space.lg))
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                            PrimaryButton(
                                text = "Transfer",
                                onClick = { showTransfer = true },
                                modifier = Modifier.weight(1f),
                                icon = Icons.Filled.SwapHoriz,
                                enabled = activeWallets.size >= 2
                            )
                            SecondaryButton(
                                text = "Tambah",
                                onClick = {
                                    editingWallet = null
                                    showWalletEditor = true
                                },
                                modifier = Modifier.weight(1f),
                                icon = Icons.Filled.Add
                            )
                        }
                    }
                }
            }

            item("wallets-header") {
                SectionHeader(
                    title = "Daftar dompet",
                    subtitle = "Ketuk untuk mengedit"
                )
            }

            if (wallets.isEmpty()) {
                item("empty-wallets") {
                    MyduitCard {
                        EmptyState(
                            icon = Icons.Filled.Add,
                            title = "Belum ada dompet",
                            subtitle = "Tambahkan dompet pertamamu.",
                            actionLabel = "Tambah dompet",
                            onAction = {
                                editingWallet = null
                                showWalletEditor = true
                            }
                        )
                    }
                }
            } else {
                items(wallets, key = { it.id }) { wallet ->
                    WalletCard(
                        wallet = wallet,
                        hide = hide,
                        onEdit = {
                            editingWallet = wallet
                            showWalletEditor = true
                        },
                        onArchive = {
                            scope.launch {
                                runCatching { vm.setArchived(wallet.id, !wallet.archived) }
                                    .onSuccess {
                                        snackbar.showSnackbar(
                                            if (wallet.archived) "Dompet diaktifkan" else "Dompet diarsipkan"
                                        )
                                    }
                                    .onFailure { snackbar.showSnackbar(it.message ?: "Gagal mengubah dompet") }
                            }
                        },
                        onDelete = { walletToDelete = wallet }
                    )
                }
            }

            item("transfers-header") {
                SectionHeader(
                    title = "Transfer terbaru",
                    subtitle = if (transfers.isEmpty()) "Belum ada transfer" else "${transfers.size} transfer"
                )
            }

            if (transfers.isEmpty()) {
                item("empty-transfers") {
                    MyduitCard {
                        EmptyState(
                            icon = Icons.Filled.SwapHoriz,
                            title = "Belum ada transfer",
                            subtitle = "Pindahkan saldo antar dompet tanpa mengubah pemasukan/pengeluaran.",
                            actionLabel = if (activeWallets.size >= 2) "Buat transfer" else null,
                            onAction = if (activeWallets.size >= 2) {
                                { showTransfer = true }
                            } else null
                        )
                    }
                }
            } else {
                items(transfers.take(20), key = { "transfer-${it.id}" }) { transfer ->
                    TransferRow(
                        transfer = transfer,
                        fromName = walletNames[transfer.fromWalletId] ?: "Dompet",
                        toName = walletNames[transfer.toWalletId] ?: "Dompet",
                        hide = hide,
                        onDelete = { transferToDelete = transfer }
                    )
                }
            }
        }
    }

    if (showWalletEditor) {
        WalletEditorSheet(
            editing = editingWallet,
            onDismiss = {
                showWalletEditor = false
                editingWallet = null
            },
            onSubmit = { name, type, initial, existing ->
                if (existing == null) {
                    vm.addWallet(name, type, initial)
                } else {
                    vm.updateWallet(
                        Wallet(
                            id = existing.id,
                            name = name,
                            type = type,
                            initialBalance = initial,
                            colorIndex = existing.colorIndex,
                            archived = existing.archived,
                            createdAt = existing.createdAt
                        )
                    )
                }
            },
            onSaved = {
                scope.launch {
                    snackbar.showSnackbar(if (editingWallet == null) "Dompet ditambahkan" else "Dompet diperbarui")
                }
            }
        )
    }

    if (showTransfer) {
        TransferSheet(
            wallets = activeWallets,
            onDismiss = { showTransfer = false },
            onSubmit = { fromId, toId, amount, date, note ->
                vm.addTransfer(fromId, toId, amount, date, note)
            },
            onSaved = {
                scope.launch { snackbar.showSnackbar("Transfer berhasil") }
            }
        )
    }

    walletToDelete?.let { wallet ->
        ConfirmDialog(
            title = "Hapus dompet?",
            message = "Dompet \"${wallet.name}\" hanya bisa dihapus jika tidak dipakai transaksi, transfer, atau fitur lain.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { walletToDelete = null },
            onConfirm = {
                scope.launch {
                    runCatching { vm.deleteWallet(wallet.toWallet()) }
                        .onSuccess { snackbar.showSnackbar("Dompet dihapus") }
                        .onFailure { snackbar.showSnackbar(it.message ?: "Gagal menghapus dompet") }
                }
            }
        )
    }

    transferToDelete?.let { transfer ->
        ConfirmDialog(
            title = "Hapus transfer?",
            message = "Transfer ini akan dihapus dan saldo dompet dikembalikan.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { transferToDelete = null },
            onConfirm = {
                scope.launch {
                    runCatching { vm.deleteTransfer(transfer) }
                        .onSuccess { snackbar.showSnackbar("Transfer dihapus") }
                        .onFailure { snackbar.showSnackbar(it.message ?: "Gagal menghapus transfer") }
                }
            }
        )
    }
}

@Composable
private fun WalletCard(
    wallet: WalletWithBalance,
    hide: Boolean,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    MyduitCard(onClick = onEdit, contentPadding = PaddingValues(Space.lg)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(walletIcon(wallet.type), chartColor(wallet.colorIndex), size = 44.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        wallet.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (wallet.archived) {
                        Spacer(Modifier.width(Space.sm))
                        Surface(shape = RoundedCornerShape(999.dp), color = SurfaceSoft) {
                            Text(
                                "Arsip",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted,
                                modifier = Modifier.padding(horizontal = Space.sm, vertical = 3.dp)
                            )
                        }
                    }
                }
                val typeLabel = walletTypeLabel(wallet.type)
                if (!typeLabel.equals(wallet.name, ignoreCase = true)) {
                    Text(
                        typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
            }
            Text(
                fmtIDR(wallet.balance, hide),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (wallet.balance < 0) Expense else Ink
            )
        }
        Spacer(Modifier.height(Space.sm))
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit dompet", tint = Muted)
            }
            IconButton(onClick = onArchive) {
                Icon(
                    if (wallet.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                    contentDescription = if (wallet.archived) "Aktifkan dompet" else "Arsipkan dompet",
                    tint = Muted
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus dompet", tint = Expense)
            }
        }
    }
}

@Composable
private fun TransferRow(
    transfer: Transfer,
    fromName: String,
    toName: String,
    hide: Boolean,
    onDelete: () -> Unit
) {
    MyduitCard(contentPadding = PaddingValues(Space.lg)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Filled.SwapHoriz, MaterialTheme.colorScheme.secondary, size = 40.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(
                    "$fromName → $toName",
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${fmtDateShort(transfer.date)}${if (transfer.note.isBlank()) "" else " · ${transfer.note}"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                fmtIDR(transfer.amount, hide),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus transfer", tint = Expense)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletEditorSheet(
    editing: WalletWithBalance?,
    onDismiss: () -> Unit,
    onSubmit: suspend (String, String, Long, WalletWithBalance?) -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var type by remember(editing?.id) { mutableStateOf(editing?.type ?: "cash") }
    var initial by remember(editing?.id) {
        mutableStateOf(editing?.initialBalance?.toString()?.let(::formatWithThousands) ?: "")
    }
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
                if (editing == null) "Dompet baru" else "Edit dompet",
                style = MaterialTheme.typography.headlineSmall,
                color = Ink
            )
            Text(
                "Pisahkan uang tunai, bank, dan e-wallet",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
            Spacer(Modifier.height(Space.lg))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Nama dompet", color = Muted) },
                singleLine = true,
                shape = InputShape,
                colors = fieldColors()
            )
            Spacer(Modifier.height(Space.md))
            Text("Jenis dompet", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                listOf("cash" to "Tunai", "bank" to "Bank", "ewallet" to "E-wallet", "savings" to "Tabungan")
                    .forEach { (value, label) ->
                        PillChip(
                            text = label,
                            selected = type == value,
                            onClick = { type = value }
                        )
                    }
            }
            Spacer(Modifier.height(Space.lg))
            Text("Saldo awal", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            OutlinedTextField(
                value = initial,
                onValueChange = { value ->
                    initial = if (value.isBlank()) "" else formatWithThousands(value)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("0", color = Muted) },
                leadingIcon = {
                    Text("Rp", style = MaterialTheme.typography.titleMedium, color = InkSoft)
                },
                singleLine = true,
                shape = InputShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors()
            )
            if (error != null) {
                Spacer(Modifier.height(Space.md))
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = Expense)
            }
            Spacer(Modifier.height(Space.xl))
            PrimaryButton(
                text = "Simpan dompet",
                onClick = {
                    val parsed = initial.filter { it.isDigit() }.toLongOrNull() ?: 0L
                    if (name.isBlank()) {
                        error = "Nama dompet wajib diisi"
                    } else {
                        scope.launch {
                            saving = true
                            error = null
                            runCatching { onSubmit(name.trim(), type, parsed, editing) }
                                .onSuccess {
                                    saving = false
                                    onSaved()
                                    onDismiss()
                                }
                                .onFailure {
                                    saving = false
                                    error = it.message ?: "Gagal menyimpan dompet"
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
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TransferSheet(
    wallets: List<WalletWithBalance>,
    onDismiss: () -> Unit,
    onSubmit: suspend (Long, Long, Long, LocalDate, String) -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fromId by remember { mutableLongStateOf(wallets.firstOrNull()?.id ?: 0L) }
    var toId by remember {
        mutableLongStateOf(wallets.firstOrNull { it.id != (wallets.firstOrNull()?.id ?: 0L) }?.id ?: 0L)
    }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }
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
            Text("Transfer dompet", style = MaterialTheme.typography.headlineSmall, color = Ink)
            Text(
                "Tidak dihitung sebagai pemasukan atau pengeluaran",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
            Spacer(Modifier.height(Space.lg))
            Text("Dari", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                wallets.forEach { wallet ->
                    PillChip(
                        text = wallet.name,
                        selected = fromId == wallet.id,
                        onClick = {
                            fromId = wallet.id
                            if (toId == wallet.id) {
                                toId = wallets.firstOrNull { it.id != wallet.id }?.id ?: 0L
                            }
                        },
                        icon = walletIcon(wallet.type)
                    )
                }
            }
            Spacer(Modifier.height(Space.md))
            Text("Ke", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                wallets.forEach { wallet ->
                    PillChip(
                        text = wallet.name,
                        selected = toId == wallet.id,
                        onClick = { toId = wallet.id },
                        icon = walletIcon(wallet.type)
                    )
                }
            }
            Spacer(Modifier.height(Space.lg))
            OutlinedTextField(
                value = amount,
                onValueChange = { value ->
                    amount = if (value.isBlank()) "" else formatWithThousands(value)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Nominal transfer", color = Muted) },
                leadingIcon = {
                    Text("Rp", style = MaterialTheme.typography.titleMedium, color = InkSoft)
                },
                singleLine = true,
                shape = InputShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors()
            )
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
                    Icon(
                        Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(Space.md))
                    Text(
                        fmtDateFull(date.toString()),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                }
            }
            Spacer(Modifier.height(Space.md))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Catatan (opsional)", color = Muted) },
                singleLine = true,
                shape = InputShape,
                colors = fieldColors()
            )
            if (error != null) {
                Spacer(Modifier.height(Space.md))
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = Expense)
            }
            Spacer(Modifier.height(Space.xl))
            PrimaryButton(
                text = "Transfer",
                onClick = {
                    val parsed = amount.filter { it.isDigit() }.toLongOrNull() ?: 0L
                    when {
                        parsed <= 0L -> error = "Nominal harus > 0"
                        fromId == 0L || toId == 0L -> error = "Pilih dompet asal dan tujuan"
                        fromId == toId -> error = "Dompet asal dan tujuan harus berbeda"
                        else -> scope.launch {
                            saving = true
                            error = null
                            runCatching { onSubmit(fromId, toId, parsed, date, note.trim()) }
                                .onSuccess {
                                    saving = false
                                    onSaved()
                                    onDismiss()
                                }
                                .onFailure {
                                    saving = false
                                    error = it.message ?: "Gagal transfer"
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
        com.myduit.app.ui.components.MyduitDatePickerDialog(
            initial = date,
            onDismiss = { showDatePicker = false },
            onSelect = { date = it }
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

private fun WalletWithBalance.toWallet(): Wallet = Wallet(
    id = id,
    name = name,
    type = type,
    initialBalance = initialBalance,
    colorIndex = colorIndex,
    archived = archived,
    createdAt = createdAt
)
