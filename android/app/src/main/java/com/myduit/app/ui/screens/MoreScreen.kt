package com.myduit.app.ui.screens

import android.Manifest
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myduit.app.AppContainer
import com.myduit.app.backup.BackupPreview
import com.myduit.app.data.Category
import com.myduit.app.data.DashboardWidget
import com.myduit.app.ui.Accent
import com.myduit.app.ui.Bg
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.ChartBlue
import com.myduit.app.ui.ChartOrange
import com.myduit.app.ui.ChartPurple
import com.myduit.app.ui.ChartTeal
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
import com.myduit.app.ui.components.CalculatorSheet
import com.myduit.app.ui.components.IconBadge
import com.myduit.app.ui.components.LabelValue
import com.myduit.app.ui.components.MyduitCard
import com.myduit.app.ui.components.PillChip
import com.myduit.app.ui.components.PrimaryButton
import com.myduit.app.ui.components.SecondaryButton
import com.myduit.app.ui.components.SectionHeader
import com.myduit.app.ui.fmtBytes
import com.myduit.app.data.DebtReminderNotifier
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MoreScreen(
    container: AppContainer,
    onOpenWallets: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenDebts: () -> Unit
) {
    val vm: MoreViewModel = viewModel(factory = vmFactory(container))
    val categories by vm.categories.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val debtReminders by container.settings.debtReminders.collectAsStateWithLifecycle(initialValue = true)
    val backup by vm.backup.collectAsStateWithLifecycle()
    val dark by container.dark.collectAsStateWithLifecycle()
    val dashboardOrder by container.settings.dashboardOrder.collectAsStateWithLifecycle(
        initialValue = DashboardWidget.defaultOrder
    )
    val dashboardHidden by container.settings.dashboardHidden.collectAsStateWithLifecycle(
        initialValue = emptySet()
    )
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var reminderPermission by remember { mutableStateOf(DebtReminderNotifier.hasPermission(container.appContext)) }
    val requestReminderPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        reminderPermission = granted
        scope.launch {
            container.settings.setDebtReminders(granted)
            if (granted) DebtReminderNotifier.notifyDue(container.appContext)
            else snackbar.showSnackbar("Izinkan notifikasi Myduit di pengaturan Android.")
        }
    }
    var showSecurity by remember { mutableStateOf(false) }
    val themeMode by container.settings.themeMode.collectAsStateWithLifecycle(initialValue = null)
    val elderly by container.settings.elderMode.collectAsStateWithLifecycle(initialValue = false)
    val lockEnabled by container.appLock.enabled.collectAsStateWithLifecycle(initialValue = false)

    var showAddCategory by remember { mutableStateOf(false) }
    var confirmCsvExport by remember { mutableStateOf(false) }
    var confirmClearReceiptCorrections by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var showEncryptedBackup by remember { mutableStateOf(false) }
    var showEncryptedRestore by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) vm.exportBackup(uri)
    }
    val createCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching { vm.exportCsv(uri) }
                    .onSuccess { snackbar.showSnackbar("CSV berhasil diekspor") }
                    .onFailure { snackbar.showSnackbar(it.message ?: "Gagal mengekspor CSV") }
            }
        }
    }
    val openDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) vm.inspectBackup(uri)
    }

    LaunchedEffect(backup.message, backup.error) {
        val message = backup.error ?: backup.message
        if (message != null) {
            snackbar.showSnackbar(message)
            vm.clearFeedback()
        }
    }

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
                    Text(
                        "Lainnya",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Ink
                    )
                    Text(
                        "Preferensi, kategori, dan keamanan data",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }

            item("settings") {
                MyduitCard(contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.xs)) {
                    FinanceNavRow(
                        icon = Icons.Filled.Shield,
                        tint = ChartBlue,
                        title = if (lockEnabled) "Keamanan & tampilan" else "Aktifkan kunci aplikasi",
                        subtitle = "PIN, biometrik, tema, mode lansia",
                        onClick = { showSecurity = true }
                    )
                    HorizontalDivider(color = Line)
                    SettingSwitchRow(
                        title = "Tema gelap (lama)",
                        subtitle = "Dipakai bila tema baru belum dipilih",
                        checked = dark,
                        onCheckedChange = { container.setDark(it) }
                    )
                    HorizontalDivider(color = Line)
                    SettingSwitchRow(
                        title = "Sembunyikan nominal",
                        subtitle = "Nominal tampil sebagai ••••",
                        checked = hide,
                        onCheckedChange = { value ->
                            scope.launch { vm.setHideNominal(value) }
                        }
                    )
                    HorizontalDivider(color = Line)
                    SettingSwitchRow(
                        title = "Pengingat jatuh tempo",
                        subtitle = "Notifikasi lokal H-3 untuk hutang/piutang, tanpa nominal.",
                        checked = debtReminders && reminderPermission,
                        onCheckedChange = { value ->
                            if (value && !DebtReminderNotifier.hasPermission(container.appContext)) {
                                requestReminderPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else scope.launch {
                                container.settings.setDebtReminders(value)
                                if (value) DebtReminderNotifier.notifyDue(container.appContext)
                            }
                        }
                    )
                    HorizontalDivider(color = Line)
                    FinanceNavRow(
                        icon = Icons.Filled.Shield,
                        tint = ChartPurple,
                        title = "Privasi & data",
                        subtitle = "Keterangan lokal, hapus semua data",
                        onClick = { showPrivacy = true }
                    )
                    HorizontalDivider(color = Line)
                    FinanceNavRow(
                        icon = Icons.Filled.Delete,
                        tint = Expense,
                        title = "Hapus memori koreksi struk",
                        subtitle = "Tidak menghapus transaksi atau rincian barang",
                        onClick = { confirmClearReceiptCorrections = true }
                    )
                }
            }

            item("features") {
                MyduitCard(contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.xs)) {
                    FinanceNavRow(
                        icon = Icons.Filled.AccountBalanceWallet,
                        tint = ChartBlue,
                        title = "Dompet & transfer",
                        subtitle = "Kelola sumber dana",
                        onClick = onOpenWallets
                    )
                    HorizontalDivider(color = Line)
                    FinanceNavRow(
                        icon = Icons.Filled.Savings,
                        tint = ChartOrange,
                        title = "Budget bulanan",
                        subtitle = "Batas pengeluaran per kategori",
                        onClick = onOpenBudgets
                    )
                    HorizontalDivider(color = Line)
                    FinanceNavRow(
                        icon = Icons.Filled.Insights,
                        tint = ChartPurple,
                        title = "Analitik & kalender",
                        subtitle = "Tren, komposisi, perkiraan",
                        onClick = onOpenInsights
                    )
                    HorizontalDivider(color = Line)
                    FinanceNavRow(
                        icon = Icons.Filled.Payments,
                        tint = ChartOrange,
                        title = "Hutang & piutang",
                        subtitle = "Sisa kewajiban, pembayaran, jatuh tempo",
                        onClick = onOpenDebts
                    )
                    HorizontalDivider(color = Line)
                    FinanceNavRow(
                        icon = Icons.Filled.EventRepeat,
                        tint = ChartTeal,
                        title = "Transaksi berulang",
                        subtitle = "Template dan jatuh tempo",
                        onClick = onOpenRecurring
                    )
                    HorizontalDivider(color = Line)
                    FinanceNavRow(
                        icon = Icons.Filled.Subscriptions,
                        tint = ChartPurple,
                        title = "Langganan",
                        subtitle = "Biaya berulang bulanan",
                        onClick = onOpenSubscriptions
                    )
                    HorizontalDivider(color = Line)
                    FinanceNavRow(
                        icon = Icons.Filled.Calculate,
                        tint = ChartTeal,
                        title = "Kalkulator",
                        subtitle = "Diskon, pajak, bagi tagihan, cicilan",
                        onClick = { showCalculator = true }
                    )
                }
            }

            item("dashboard-settings") {
                MyduitCard {
                    SectionHeader(
                        title = "Dashboard",
                        subtitle = "Atur urutan dan widget yang tampil"
                    )
                    Spacer(Modifier.height(Space.md))
                    dashboardOrder.forEachIndexed { index, key ->
                        DashboardWidgetRow(
                            label = dashboardWidgetLabel(key),
                            visible = key !in dashboardHidden,
                            canMoveUp = index > 0,
                            canMoveDown = index < dashboardOrder.lastIndex,
                            onVisibleChange = { visible ->
                                scope.launch {
                                    container.settings.setDashboardWidgetVisible(key, visible)
                                }
                            },
                            onMoveUp = {
                                val list = dashboardOrder.toMutableList()
                                val item = list.removeAt(index)
                                list.add(index - 1, item)
                                scope.launch { container.settings.setDashboardOrder(list) }
                            },
                            onMoveDown = {
                                val list = dashboardOrder.toMutableList()
                                val item = list.removeAt(index)
                                list.add(index + 1, item)
                                scope.launch { container.settings.setDashboardOrder(list) }
                            },
                            onMoveBy = { steps ->
                                val target = (index + steps).coerceIn(0, dashboardOrder.lastIndex)
                                if (target != index) {
                                    val list = dashboardOrder.toMutableList()
                                    val item = list.removeAt(index)
                                    list.add(target, item)
                                    scope.launch { container.settings.setDashboardOrder(list) }
                                }
                            }
                        )
                        if (index != dashboardOrder.lastIndex) HorizontalDivider(color = Line)
                    }
                    Spacer(Modifier.height(Space.md))
                    SecondaryButton(
                        text = "Reset dashboard",
                        onClick = {
                            scope.launch {
                                container.settings.resetDashboard()
                                snackbar.showSnackbar("Dashboard direset")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item("categories-header") {
                SectionHeader(
                    title = "Kategori",
                    subtitle = "Kelola label pemasukan dan pengeluaran",
                    actionLabel = "Tambah",
                    onAction = { showAddCategory = true }
                )
            }

            item("categories") {
                MyduitCard(contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.xs)) {
                    if (categories.isEmpty()) {
                        Text(
                            "Belum ada kategori.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                            modifier = Modifier.padding(vertical = Space.lg)
                        )
                    } else {
                        categories.forEachIndexed { index, category ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = Space.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconBadge(
                                    categoryIcon(category.name, category.type),
                                    chartColor(index),
                                    size = 38.dp
                                )
                                Spacer(Modifier.width(Space.md))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        category.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Ink
                                    )
                                    Text(
                                        if (category.type == "income") "Pemasukan" else "Pengeluaran",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (category.type == "income") Income else Expense
                                    )
                                }
                                IconButton(onClick = { categoryToDelete = category }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Hapus ${category.name}",
                                        tint = Expense
                                    )
                                }
                            }
                            if (index != categories.lastIndex) {
                                HorizontalDivider(color = Line)
                            }
                        }
                    }
                }
            }

            item("backup") {
                MyduitCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.Shield, ChartBlue, size = 48.dp)
                        Spacer(Modifier.width(Space.md))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Backup & restore",
                                style = MaterialTheme.typography.titleLarge,
                                color = Ink
                            )
                            Text(
                                "Pilih sendiri tempat menyimpan backup",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.lg))
                    LabelValue("Format", "ZIP tidak terenkripsi · database + foto")
                    Spacer(Modifier.height(Space.xs))
                    LabelValue("Kategori", "${categories.size}")
                    Spacer(Modifier.height(Space.lg))
                    PrimaryButton(
                        text = "Backup sekarang",
                        onClick = { createDoc.launch("myduit-backup.zip") },
                        modifier = Modifier.fillMaxWidth(),
                        loading = backup.exporting,
                        enabled = !backup.inspecting && !backup.restoring,
                        icon = Icons.Filled.Backup
                    )
                    Spacer(Modifier.height(Space.sm))
                    SecondaryButton(
                        text = "Restore dari backup",
                        onClick = { openDoc.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !backup.exporting && !backup.restoring,
                        icon = Icons.Filled.Restore
                    )
                    Spacer(Modifier.height(Space.sm))
                    SecondaryButton(
                        text = "Backup terenkripsi (disarankan)",
                        onClick = { showEncryptedBackup = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !backup.exporting && !backup.restoring,
                        icon = Icons.Filled.Shield
                    )
                    Spacer(Modifier.height(Space.sm))
                    SecondaryButton(
                        text = "Restore backup terenkripsi",
                        onClick = { showEncryptedRestore = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !backup.exporting && !backup.restoring,
                        icon = Icons.Filled.Restore
                    )
                    Spacer(Modifier.height(Space.sm))
                    SecondaryButton(
                        text = "Ekspor transaksi ke CSV",
                        onClick = { confirmCsvExport = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !backup.exporting && !backup.restoring,
                        icon = Icons.Filled.FileDownload
                    )
                    if (backup.inspecting) {
                        Spacer(Modifier.height(Space.md))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ChartBlue
                            )
                            Spacer(Modifier.width(Space.sm))
                            Text(
                                "Membaca isi backup…",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.md))
                    Text(
                        "Simpan ZIP di lokasi privat. Restore akan mengganti data lokal, jadi buat backup dulu jika perlu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }
        }
    }

    if (showCalculator) {
        CalculatorSheet(
            settings = container.settings,
            onDismiss = { showCalculator = false }
        )
    }

    if (showEncryptedBackup) {
        EncryptedBackupSheet(
            container = container,
            onDismiss = { showEncryptedBackup = false },
            onDone = { message ->
                showEncryptedBackup = false
                scope.launch { snackbar.showSnackbar(message) }
            }
        )
    }

    if (showEncryptedRestore) {
        EncryptedRestoreSheet(
            container = container,
            onDismiss = { showEncryptedRestore = false },
            onDone = { message ->
                showEncryptedRestore = false
                scope.launch { snackbar.showSnackbar(message) }
            }
        )
    }

    if (showSecurity) {
        SecuritySettingsSheet(
            container = container,
            lockEnabled = lockEnabled,
            themeMode = themeMode,
            elderly = elderly,
            onDismiss = { showSecurity = false }
        )
    }

    if (showPrivacy) {
        PrivacySheet(
            container = container,
            onDismiss = { showPrivacy = false },
            onCleared = {
                scope.launch { snackbar.showSnackbar("Data keuangan dihapus") }
            }
        )
    }

    if (confirmClearReceiptCorrections) {
        ConfirmDialog(
            title = "Hapus memori koreksi struk?",
            message = "Saran berikutnya kembali memakai aturan dasar. Transaksi tetap utuh. Backup lama masih dapat memuat koreksi.",
            confirmLabel = "Hapus memori",
            destructive = true,
            onDismiss = { confirmClearReceiptCorrections = false },
            onConfirm = {
                scope.launch {
                    runCatching { vm.clearReceiptCorrections() }
                        .onSuccess { snackbar.showSnackbar("Memori koreksi struk dihapus") }
                        .onFailure { snackbar.showSnackbar("Memori koreksi tidak berhasil dihapus") }
                }
            }
        )
    }

    if (confirmCsvExport) {
        ConfirmDialog(
            title = "Ekspor CSV tanpa enkripsi?",
            message = "File berisi catatan transaksi dan nominal. Siapa pun yang mendapat file dapat membacanya.",
            confirmLabel = "Ekspor CSV",
            onDismiss = { confirmCsvExport = false },
            onConfirm = {
                confirmCsvExport = false
                createCsv.launch("myduit-transaksi.csv")
            }
        )
    }

    if (showAddCategory) {
        AddCategorySheet(
            onDismiss = { showAddCategory = false },
            onAdd = { name, type -> vm.addCategory(name, type) },
            onAdded = {
                showAddCategory = false
                scope.launch { snackbar.showSnackbar("Kategori ditambahkan") }
            }
        )
    }

    categoryToDelete?.let { category ->
        ConfirmDialog(
            title = "Hapus kategori?",
            message = "Kategori \"${category.name}\" akan dihapus. Kategori yang masih dipakai transaksi tidak bisa dihapus.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { categoryToDelete = null },
            onConfirm = {
                scope.launch {
                    runCatching { vm.deleteCategory(category) }
                        .onSuccess { snackbar.showSnackbar("Kategori dihapus") }
                        .onFailure { snackbar.showSnackbar(it.message ?: "Gagal menghapus kategori") }
                }
            }
        )
    }

    backup.preview?.let { preview ->
        BackupPreviewDialog(
            preview = preview,
            restoring = backup.restoring,
            error = backup.error,
            onDismiss = { vm.dismissPreview() },
            onConfirm = { vm.restorePending() }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Spacer(Modifier.width(Space.md))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnAccent,
                checkedTrackColor = Accent,
                checkedBorderColor = Accent,
                uncheckedThumbColor = InkSoft,
                uncheckedTrackColor = SurfaceSoft,
                uncheckedBorderColor = Line
            )
        )
    }
}

@Composable
private fun BackupPreviewDialog(
    preview: BackupPreview,
    restoring: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = { if (!restoring) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, Line)
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(Space.xl)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Pratinjau backup",
                        style = MaterialTheme.typography.titleLarge,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, enabled = !restoring) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = InkSoft)
                    }
                }
                Text(
                    preview.fileName ?: "Berkas backup",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
                Spacer(Modifier.height(Space.lg))
                LabelValue("Ukuran file", fmtBytes(preview.sizeBytes))
                Spacer(Modifier.height(Space.xs))
                LabelValue("Database", fmtBytes(preview.dbBytes))
                Spacer(Modifier.height(Space.xs))
                LabelValue("Dibuat", formatBackupDate(preview.exportedAt) ?: "Tidak tercatat")
                Spacer(Modifier.height(Space.xs))
                LabelValue("Versi format", preview.version.toString())
                Spacer(Modifier.height(Space.md))
                HorizontalDivider(color = Line)
                Spacer(Modifier.height(Space.md))
                LabelValue("Transaksi", preview.transactions.toString())
                if (preview.receipts > 0) {
                    LabelValue("Struk", "${preview.receipts} · ${preview.receiptItems} barang")
                LabelValue("Hutang", preview.debts.toString())
                LabelValue("Pembayaran hutang", preview.debtPayments.toString())
                }
                Spacer(Modifier.height(Space.xs))
                LabelValue("Target", preview.goals.toString())
                Spacer(Modifier.height(Space.xs))
                LabelValue("Setoran", preview.deposits.toString())
                Spacer(Modifier.height(Space.xs))
                LabelValue("Kategori", preview.categories.toString())
                Spacer(Modifier.height(Space.xs))
                LabelValue("Foto", preview.photoCount.toString())
                Spacer(Modifier.height(Space.xs))
                LabelValue("Dompet", preview.wallets.toString())
                Spacer(Modifier.height(Space.xs))
                LabelValue("Budget", preview.budgets.toString())
                Spacer(Modifier.height(Space.xs))
                LabelValue("Transfer", preview.transfers.toString())
                Spacer(Modifier.height(Space.xs))
                LabelValue("Berulang", preview.recurring.toString())
                Spacer(Modifier.height(Space.xs))
                LabelValue("Langganan", preview.subscriptions.toString())
                Spacer(Modifier.height(Space.lg))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Expense.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Expense.copy(alpha = 0.28f))
                ) {
                    Row(Modifier.padding(Space.md)) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = Expense,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(Space.sm))
                        Text(
                            "Backup ini tidak terenkripsi. Lanjutkan hanya jika sumbernya tepercaya. Restore mengganti seluruh data lokal dan tidak bisa dibatalkan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Ink
                        )
                    }
                }
                Spacer(Modifier.height(Space.lg))
                if (error != null) {
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall,
                        color = Expense
                    )
                    Spacer(Modifier.height(Space.sm))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    SecondaryButton(
                        text = "Batal",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        enabled = !restoring
                    )
                    PrimaryButton(
                        text = "Restore",
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        loading = restoring,
                        enabled = !restoring,
                        containerColor = Expense,
                        contentColor = androidx.compose.ui.graphics.Color.White
                    )
                }
            }
        }
    }
}

private fun formatBackupDate(iso: String?): String? = iso?.let {
    runCatching {
        Instant.parse(it)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.forLanguageTag("id-ID")))
    }.getOrNull()
}

@Composable
private fun FinanceNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, tint, size = 38.dp)
        Spacer(Modifier.width(Space.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
    }
}

@Composable
private fun DashboardWidgetRow(
    label: String,
    visible: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onVisibleChange: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveBy: (Int) -> Unit
) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }

    Row(
        Modifier
            .fillMaxWidth()
            .offset { IntOffset(0, dragOffset.roundToInt()) }
            .zIndex(if (dragOffset != 0f) 1f else 0f)
            .padding(vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.DragHandle,
            contentDescription = "Geser $label",
            tint = Muted,
            modifier = Modifier
                .padding(end = Space.xs)
                .pointerInput(label) {
                    detectDragGesturesAfterLongPress(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragOffset += dragAmount.y
                        },
                        onDragEnd = {
                            val steps = (dragOffset / rowHeightPx).roundToInt()
                            dragOffset = 0f
                            if (steps != 0) onMoveBy(steps)
                        },
                        onDragCancel = { dragOffset = 0f }
                    )
                }
        )
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onMoveUp, enabled = canMoveUp) {
            Icon(
                Icons.Filled.KeyboardArrowUp,
                contentDescription = "Naikkan $label",
                tint = if (canMoveUp) Muted else Line
            )
        }
        IconButton(onClick = onMoveDown, enabled = canMoveDown) {
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = "Turunkan $label",
                tint = if (canMoveDown) Muted else Line
            )
        }
        Switch(
            checked = visible,
            onCheckedChange = onVisibleChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnAccent,
                checkedTrackColor = Accent,
                checkedBorderColor = Accent,
                uncheckedThumbColor = InkSoft,
                uncheckedTrackColor = SurfaceSoft,
                uncheckedBorderColor = Line
            )
        )
    }
}

private fun dashboardWidgetLabel(key: String): String = when (key) {
    DashboardWidget.HERO -> "Saldo utama"
    DashboardWidget.WALLETS -> "Dompet"
    DashboardWidget.METRICS -> "Metrik bulan ini"
    DashboardWidget.CHART -> "Grafik arus kas"
    DashboardWidget.FORECAST -> "Perkiraan akhir bulan"
    DashboardWidget.BUDGET -> "Budget bulan ini"
    DashboardWidget.CATEGORIES -> "Kategori"
    DashboardWidget.GOALS -> "Target"
    DashboardWidget.DEBTS -> "Hutang & piutang"
    DashboardWidget.RECENT -> "Transaksi terbaru"
    else -> key
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCategorySheet(
    onDismiss: () -> Unit,
    onAdd: suspend (String, String) -> Unit,
    onAdded: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("expense") }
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
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = Space.xl)
                .padding(bottom = Space.xl)
        ) {
            Text(
                "Kategori baru",
                style = MaterialTheme.typography.headlineSmall,
                color = Ink
            )
            Text(
                "Gunakan nama yang mudah dikenali",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
            Spacer(Modifier.height(Space.lg))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Nama kategori", color = Muted) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words
                ),
                shape = InputShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceSoft,
                    unfocusedContainerColor = SurfaceSoft,
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = Line,
                    cursorColor = Accent
                )
            )
            Spacer(Modifier.height(Space.md))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                PillChip(
                    text = "Pengeluaran",
                    selected = type == "expense",
                    onClick = { type = "expense" }
                )
                PillChip(
                    text = "Pemasukan",
                    selected = type == "income",
                    onClick = { type = "income" }
                )
            }
            if (error != null) {
                Spacer(Modifier.height(Space.md))
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = Expense)
            }
            Spacer(Modifier.height(Space.xl))
            PrimaryButton(
                text = "Tambah kategori",
                onClick = {
                    if (name.isBlank()) {
                        error = "Nama kategori wajib diisi"
                    } else {
                        scope.launch {
                            saving = true
                            error = null
                            runCatching { onAdd(name.trim(), type) }
                                .onSuccess {
                                    saving = false
                                    onAdded()
                                }
                                .onFailure {
                                    saving = false
                                    error = it.message ?: "Gagal menambah kategori"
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
