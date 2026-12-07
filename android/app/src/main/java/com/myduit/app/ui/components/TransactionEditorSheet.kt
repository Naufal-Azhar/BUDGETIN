package com.myduit.app.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.myduit.app.data.Category
import com.myduit.app.data.PhotoStore
import com.myduit.app.data.ReceiptOcr
import com.myduit.app.data.ReceiptCorrection
import com.myduit.app.data.SettingsStore
import com.myduit.app.data.Transaction
import com.myduit.app.data.WalletWithBalance
import com.myduit.app.intelligence.classifier.ReceiptClassifier
import com.myduit.app.domain.model.ReceiptDetails
import com.myduit.app.domain.model.ReceiptLearning
import com.myduit.app.ui.Accent
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Ink
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.InputShape
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.Radius
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.categoryIcon
import com.myduit.app.ui.ImageSourceDialog
import com.myduit.app.ui.fmtDateFull
import com.myduit.app.ui.fmtIDR
import com.myduit.app.ui.formatWithThousands
import com.myduit.app.ui.rememberImageSourcePicker
import com.myduit.app.ui.walletIcon
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TrxDraft(
    val id: Long,
    val type: String,
    val amount: Long,
    val categoryId: Long,
    val walletId: Long?,
    val date: LocalDate,
    val note: String,
    val photoPath: String?,
    val newPhoto: Uri?,
    val barcode: String?,
    val createdAt: String,
    val receipt: ReceiptDetails?,
    val learning: ReceiptLearning?
)

data class TransferDraft(
    val fromWalletId: Long,
    val toWalletId: Long,
    val amount: Long,
    val date: LocalDate,
    val note: String
)

private data class ScanReview(
    val message: String,
    val details: ReceiptDetails,
    val form: ReceiptForm,
    val corrections: Map<String, ReceiptCorrection>,
    val replace: Boolean
)
private data class PendingTransaction(val draft: TrxDraft, val keepOpen: Boolean)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    categories: List<Category>,
    wallets: List<WalletWithBalance>,
    editing: Transaction?,
    hide: Boolean = false,
    settings: SettingsStore,
    onDismiss: () -> Unit,
    onCheckDuplicate: suspend (Long, String, Long, Long?, LocalDate) -> Boolean,
    onLoadReceipt: suspend (Long) -> ReceiptDetails?,
    onFindCorrections: suspend (List<String>) -> Map<String, ReceiptCorrection>,
    onSubmit: suspend (TrxDraft) -> Unit,
    onSubmitTransfer: suspend (TransferDraft) -> Unit = {},
    onDelete: suspend (Transaction) -> Unit = {},
    onDeleted: () -> Unit = {},
    onSaved: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val amountFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val activeWallets = wallets.filter { !it.archived }
    var entryType by remember(editing?.id) { mutableStateOf(editing?.type ?: "expense") }
    var amount by remember(editing?.id) {
        mutableStateOf(editing?.amount?.toString()?.let(::formatWithThousands) ?: "")
    }
    var categoryId by remember(editing?.id) {
        mutableLongStateOf(
            editing?.categoryId
                ?: categories.firstOrNull { it.type == entryType }?.id
                ?: 0L
        )
    }
    var walletId by remember(editing?.id) {
        mutableStateOf(if (editing == null) activeWallets.firstOrNull()?.id else editing.walletId)
    }
    var fromWalletId by remember { mutableLongStateOf(activeWallets.firstOrNull()?.id ?: 0L) }
    var toWalletId by remember {
        mutableLongStateOf(activeWallets.firstOrNull { it.id != (activeWallets.firstOrNull()?.id ?: 0L) }?.id ?: 0L)
    }
    var date by remember(editing?.id) {
        mutableStateOf(
            editing?.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.now()
        )
    }
    var note by remember(editing?.id) { mutableStateOf(editing?.note ?: "") }
    var photoPath by remember(editing?.id) { mutableStateOf(editing?.photo) }
    var photoUri by remember(editing?.id) { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var asNew by remember(editing?.id) { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var scanReview by remember(editing?.id) { mutableStateOf<ScanReview?>(null) }
    var receiptForm by remember(editing?.id) { mutableStateOf<ReceiptForm?>(null) }
    var receiptChanged by remember(editing?.id) { mutableStateOf(false) }
    var receiptExpanded by remember(editing?.id) { mutableStateOf(false) }
    var receiptReady by remember(editing?.id) { mutableStateOf(editing == null) }
    var rememberCorrections by remember(editing?.id) { mutableStateOf(false) }
    var categoryChosenAfterScan by remember(editing?.id) { mutableStateOf(false) }
    var possibleDuplicate by remember { mutableStateOf<PendingTransaction?>(null) }
    var scanAfterPick by remember { mutableStateOf(false) }
    var showPhotoSource by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }

    val effectiveEditing = editing.takeUnless { asNew }

    LaunchedEffect(effectiveEditing?.id) {
        if (effectiveEditing != null) {
            try {
                receiptForm = onLoadReceipt(effectiveEditing.id)?.let(::ReceiptForm)
                receiptReady = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "Rincian struk gagal dibuka. Data lama tidak akan diubah jika transaksi disimpan."
            }
        }
    }

    fun editReceipt(form: ReceiptForm) {
        receiptForm = form
        receiptChanged = true
    }

    fun scanReceipt(uri: Uri) {
        scope.launch {
            scanning = true
            scanReview = null
            categoryChosenAfterScan = false
            error = null
            runCatching {
                val result = ReceiptOcr.scan(ctx, uri)
                result to onFindCorrections(result.items.map { it.name })
            }.onSuccess { (result, corrections) ->
                    val filled = mutableListOf<String>()
                    result.amount?.let {
                        amount = formatWithThousands(it.toString())
                        filled += "nominal"
                    }
                    result.date?.let {
                        date = it
                        filled += "tanggal"
                    }
                    if (note.isBlank() && !result.merchant.isNullOrBlank()) {
                        note = result.merchant
                        filled += "catatan"
                    }
                    val message = buildList {
                        if (filled.isNotEmpty()) {
                            add("Terisi dari struk: ${filled.joinToString(", ")}. Periksa sebelum menyimpan.")
                        }
                        addAll(result.warnings)
                    }.joinToString("\n")
                    val details = ReceiptDetails(result.merchant, result.items)
                    val form = ReceiptForm(
                        details.copy(items = ReceiptClassifier.applyCorrections(details.items, corrections)), details.items
                    )
                    val replace = receiptForm != null
                    if (!replace && (details.merchant != null || details.items.isNotEmpty())) {
                        editReceipt(form)
                    }
                    scanReview = ScanReview(message, details, form, corrections, replace)
                }
                .onFailure {
                    if (it is CancellationException) throw it
                    error = it.message ?: "Gagal memindai struk"
                }
            scanning = false
        }
    }

    val photoPicker = rememberImageSourcePicker(
        onPicked = { uri ->
            if (uri == null) {
                scanAfterPick = false
            } else {
                photoUri = uri
                scanReview = null
                if (scanAfterPick) {
                    scanAfterPick = false
                    scanReceipt(uri)
                }
            }
        },
        onError = { message ->
            error = message
            if (scanAfterPick) scanAfterPick = false
        }
    )
    val availableCategories = categories.filter { it.type == entryType }
    val isTransfer = entryType == "transfer"

    LaunchedEffect(activeWallets, effectiveEditing?.id) {
        if (effectiveEditing == null && activeWallets.none { it.id == walletId }) {
            walletId = activeWallets.firstOrNull()?.id
        }
        if (fromWalletId == 0L || activeWallets.none { it.id == fromWalletId }) {
            fromWalletId = activeWallets.firstOrNull()?.id ?: 0L
        }
        if (toWalletId == 0L || toWalletId == fromWalletId || activeWallets.none { it.id == toWalletId }) {
            toWalletId = activeWallets.firstOrNull { it.id != fromWalletId }?.id ?: 0L
        }
    }

    LaunchedEffect(editing?.id) {
        if (editing == null) {
            delay(220)
            amountFocus.requestFocus()
            keyboard?.show()
        }
    }

    fun saveTransaction(pending: PendingTransaction, checkDuplicate: Boolean) {
        if (saving) return
        saving = true
        error = null
        scope.launch {
            val draft = pending.draft
            try {
                if (checkDuplicate && onCheckDuplicate(draft.id, draft.type, draft.amount, draft.walletId, draft.date)) {
                    possibleDuplicate = pending
                    return@launch
                }
                onSubmit(draft)
                onSaved()
                if (pending.keepOpen) {
                    amount = ""
                    note = ""
                    photoUri = null
                    scanReview = null
                    receiptForm = null
                    receiptChanged = false
                    receiptExpanded = false
                    rememberCorrections = false
                    categoryChosenAfterScan = false
                    photoPath = null
                    amountFocus.requestFocus()
                } else {
                    onDismiss()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Gagal menyimpan transaksi"
            } finally {
                saving = false
            }
        }
    }

    fun submit(keepOpen: Boolean) {
        val parsed = amount.filter { it.isDigit() }.toLongOrNull() ?: 0L
        if (parsed <= 0L) {
            error = "Nominal harus lebih dari 0"
            return
        }
        if (isTransfer) {
            if (fromWalletId == 0L || toWalletId == 0L) {
                error = "Pilih dompet asal dan tujuan"
                return
            }
            if (fromWalletId == toWalletId) {
                error = "Dompet asal dan tujuan harus berbeda"
                return
            }
            scope.launch {
                saving = true
                error = null
                runCatching {
                    onSubmitTransfer(
                        TransferDraft(
                            fromWalletId = fromWalletId,
                            toWalletId = toWalletId,
                            amount = parsed,
                            date = date,
                            note = note.trim()
                        )
                    )
                }.onSuccess {
                    saving = false
                    onSaved()
                    if (keepOpen) {
                        amount = ""
                        note = ""
                        amountFocus.requestFocus()
                    } else {
                        onDismiss()
                    }
                }.onFailure {
                    saving = false
                    error = it.message ?: "Gagal menyimpan transfer"
                }
            }
            return
        }

        if (categoryId <= 0L) {
            error = "Pilih kategori terlebih dahulu"
            return
        }
        val receipt = if (receiptChanged) try {
            receiptForm?.details()?.let { if (entryType == "expense") it else it.copy(allocateCategories = false) }
        } catch (e: IllegalArgumentException) {
            receiptExpanded = true
            error = e.message
            return
        } else null
        val draft = TrxDraft(
            id = effectiveEditing?.id ?: 0L,
            type = entryType,
            amount = parsed,
            categoryId = categoryId,
            walletId = walletId,
            date = date,
            note = note.trim(),
            photoPath = photoPath,
            newPhoto = photoUri,
            barcode = effectiveEditing?.barcode,
            createdAt = effectiveEditing?.createdAt.orEmpty(),
            receipt = receipt,
            learning = if (rememberCorrections && receipt != null && scanReview?.replace == false) {
                receiptForm?.learning(categoryChosenAfterScan && entryType == "expense" && !receipt.allocateCategories)
                    ?.takeIf { it.names.isNotEmpty() || it.categoryProduct != null }
            } else null
        )
        saveTransaction(PendingTransaction(draft, keepOpen), checkDuplicate = scanReview != null)
    }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        containerColor = CardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Surface(
                modifier = Modifier.padding(top = Space.md).size(width = 42.dp, height = 4.dp),
                shape = RoundedCornerShape(999.dp),
                color = Line
            ) {}
        }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            effectiveEditing != null -> "Edit Transaksi"
                            isTransfer -> "Transfer Dompet"
                            else -> "Catat Transaksi"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ink
                    )
                    Text(
                        if (isTransfer) "Pindahkan saldo antar dompet" else "Cepat, jelas, dan tersimpan lokal",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
                IconButton(onClick = onDismiss, enabled = !saving) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = InkSoft)
                }
            }

            Spacer(Modifier.height(Space.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                PillChip(
                    text = "Pengeluaran",
                    selected = entryType == "expense",
                    onClick = {
                        entryType = "expense"
                        categoryId = categories.firstOrNull { it.type == "expense" }?.id ?: 0L
                        categoryChosenAfterScan = false
                    }
                )
                PillChip(
                    text = "Pemasukan",
                    selected = entryType == "income",
                    onClick = {
                        entryType = "income"
                        categoryId = categories.firstOrNull { it.type == "income" }?.id ?: 0L
                        categoryChosenAfterScan = false
                    }
                )
                if (editing == null && activeWallets.size >= 2) {
                    PillChip(
                        text = "Transfer",
                        selected = isTransfer,
                        onClick = { entryType = "transfer" }
                    )
                }
            }

            Spacer(Modifier.height(Space.lg))
            Text(
                if (isTransfer) "Nominal transfer" else "Nominal",
                style = MaterialTheme.typography.labelLarge,
                color = InkSoft
            )
            Spacer(Modifier.height(Space.sm))
            OutlinedTextField(
                value = amount,
                onValueChange = { value ->
                    amount = if (value.isBlank()) "" else formatWithThousands(value)
                    error = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(amountFocus),
                placeholder = { Text("0", color = Muted) },
                leadingIcon = {
                    Text("Rp", style = MaterialTheme.typography.titleMedium, color = InkSoft)
                },
                textStyle = MaterialTheme.typography.displaySmall,
                singleLine = true,
                shape = InputShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors()
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { showCalculator = true },
                    enabled = !saving && !scanning
                ) {
                    Icon(
                        Icons.Filled.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(Space.sm))
                    Text("Kalkulator", color = MaterialTheme.colorScheme.secondary)
                }
            }
            Spacer(Modifier.height(Space.lg))
            Text("Tanggal", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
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

            if (isTransfer) {
                Spacer(Modifier.height(Space.lg))
                WalletChips(
                    title = "Dari dompet",
                    wallets = activeWallets,
                    selectedId = fromWalletId,
                    onSelect = {
                        fromWalletId = it
                        if (toWalletId == it) {
                            toWalletId = activeWallets.firstOrNull { w -> w.id != it }?.id ?: 0L
                        }
                    },
                    hide = hide
                )
                Spacer(Modifier.height(Space.md))
                WalletChips(
                    title = "Ke dompet",
                    wallets = activeWallets,
                    selectedId = toWalletId,
                    onSelect = { toWalletId = it },
                    hide = hide
                )
            } else {
                Spacer(Modifier.height(Space.lg))
                Text("Kategori", style = MaterialTheme.typography.labelLarge, color = InkSoft)
                Spacer(Modifier.height(Space.sm))
                if (availableCategories.isEmpty()) {
                    Text(
                        "Belum ada kategori untuk jenis ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                        verticalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        availableCategories.forEach { category ->
                            PillChip(
                                text = category.name,
                                selected = categoryId == category.id,
                                onClick = {
                                    categoryId = category.id
                                    categoryChosenAfterScan = true
                                },
                                icon = categoryIcon(category.name, category.type)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(Space.lg))
                WalletChips(
                    title = "Dompet",
                    wallets = wallets.filter { !it.archived || it.id == effectiveEditing?.walletId },
                    selectedId = walletId,
                    onSelect = { walletId = it },
                    hide = hide
                )
                if (effectiveEditing != null) {
                    TextButton(onClick = { walletId = null }, enabled = walletId != null) {
                        Text(if (walletId == null) "Tanpa dompet" else "Jadikan tanpa dompet")
                    }
                }
            }

            Spacer(Modifier.height(Space.lg))
            Text("Catatan", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(if (isTransfer) "Opsional, mis. pindah dana" else "Opsional, mis. makan siang", color = Muted)
                },
                singleLine = true,
                shape = InputShape,
                colors = fieldColors()
            )

            if (!isTransfer) {
                Spacer(Modifier.height(Space.lg))
                val preview = photoUri ?: PhotoStore.fileForPath(ctx, photoPath)
                    ?.takeIf { it.exists() }
                    ?.let { Uri.fromFile(it) }
                if (preview != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = preview,
                            contentDescription = "Foto bukti",
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(Radius.inner))
                        )
                        Spacer(Modifier.width(Space.md))
                        Column(Modifier.weight(1f)) {
                            Text("Foto terlampir", style = MaterialTheme.typography.titleSmall, color = Ink)
                            TextButton(
                                enabled = !scanning && !saving,
                                onClick = {
                                    photoPath = null
                                    photoUri = null
                                    scanReview = null
                                }
                            ) {
                                Text("Hapus foto", color = Expense)
                            }
                        }
                    }
                } else {
                    SecondaryButton(
                        text = "Lampirkan foto",
                        onClick = {
                            scanAfterPick = false
                            showPhotoSource = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Filled.PhotoCamera
                    )
                }
                Spacer(Modifier.height(Space.md))
                SecondaryButton(
                    text = if (scanning) "Memindai struk…" else "Scan struk (offline)",
                    onClick = {
                        val uri = photoUri ?: PhotoStore.fileForPath(ctx, photoPath)
                            ?.takeIf { it.exists() }
                            ?.let { Uri.fromFile(it) }
                        if (uri != null) {
                            scanReceipt(uri)
                        } else {
                            scanAfterPick = true
                            showPhotoSource = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !scanning && !saving && receiptReady,
                    icon = Icons.Filled.DocumentScanner
                )
                Text(
                    "OCR berjalan di perangkat. Nominal, tanggal, dan catatan hanya usulan—periksa sebelum menyimpan.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted
                )
                scanReview?.let { review ->
                    Spacer(Modifier.height(Space.xs))
                    Text(
                        review.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (review.details.items.isNotEmpty()) {
                        val suggested = remember(review, categories) {
                            ReceiptClassifier.suggestExpenseCategory(review.details.items, categories, review.corrections)
                        }
                        if (entryType == "expense" && suggested != null && suggested.id != categoryId) {
                            TextButton(onClick = { categoryId = suggested.id }) {
                                Text("Pakai saran kategori: ${suggested.name}")
                            }
                        }
                    }
                    if (review.replace && (review.details.items.isNotEmpty() || review.details.merchant != null)) {
                        TextButton(enabled = !saving && !scanning, onClick = {
                            editReceipt(review.form)
                            receiptExpanded = true
                            scanReview = review.copy(replace = false)
                        }) { Text("Ganti rincian dengan hasil scan baru") }
                    }
                }
                val form = receiptForm
                if (form != null) {
                    TextButton(onClick = { receiptExpanded = !receiptExpanded }) {
                        Text(if (receiptExpanded) "Tutup rincian struk" else "Tinjau rincian struk (${form.items.size} barang)")
                    }
                    if (receiptExpanded) ReceiptEditor(
                        form, enabled = !saving && !scanning,
                        expenseCategories = if (entryType == "expense") availableCategories else emptyList(),
                        amount = amount.filter { it.isDigit() }.toLongOrNull(), hide = hide, onChange = ::editReceipt
                    )
                    if (scanReview?.replace == false && form.items.any { it.sourceKey != null }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().toggleable(
                                value = rememberCorrections,
                                enabled = !saving && !scanning,
                                role = Role.Checkbox,
                                onValueChange = { rememberCorrections = it }
                            ).minimumInteractiveComponentSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = rememberCorrections,
                                enabled = !saving && !scanning,
                                onCheckedChange = null
                            )
                            Spacer(Modifier.width(Space.sm))
                            Text("Ingat nama yang dikoreksi dan kategori yang dipilih untuk satu produk.")
                        }
                    }
                } else if (receiptReady) {
                    TextButton(enabled = !saving && !scanning, onClick = {
                        editReceipt(ReceiptForm("", emptyList()))
                        receiptExpanded = true
                    }) { Text("Tambah rincian struk") }
                }
            }

            if (error != null) {
                Spacer(Modifier.height(Space.md))
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = Expense)
            }

            Spacer(Modifier.height(Space.xl))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                PrimaryButton(
                    text = when {
                        effectiveEditing != null -> "Simpan perubahan"
                        isTransfer -> "Transfer"
                        else -> "Simpan"
                    },
                    onClick = { submit(false) },
                    modifier = Modifier.weight(1f),
                    loading = saving,
                    enabled = !saving && !scanning
                )
                if (effectiveEditing == null) {
                    SecondaryButton(
                        text = "Simpan lagi",
                        onClick = { submit(true) },
                        modifier = Modifier.weight(1f),
                        enabled = !saving && !scanning
                    )
                }
            }
            if (editing != null && !asNew) {
                Spacer(Modifier.height(Space.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    TextButton(
                        onClick = {
                            asNew = true
                            date = LocalDate.now()
                            photoPath = null
                            photoUri = null
                            scanReview = null
                            receiptForm = null
                            receiptChanged = false
                            receiptExpanded = false
                            receiptReady = true
                            rememberCorrections = false
                            categoryChosenAfterScan = false
                            error = null
                        },
                        enabled = !saving && !scanning,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(Space.sm))
                        Text("Duplikat", color = MaterialTheme.colorScheme.secondary)
                    }
                    TextButton(
                        onClick = { showDelete = true },
                        enabled = !saving,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = Expense)
                        Spacer(Modifier.width(Space.sm))
                        Text("Hapus transaksi", color = Expense)
                    }
                }
            }
            Spacer(Modifier.height(Space.md))
        }
    }

    if (showCalculator) {
        CalculatorSheet(
            settings = settings,
            onDismiss = { showCalculator = false },
            onUseAmount = { result ->
                amount = formatWithThousands(result.toString())
                error = null
            }
        )
    }

    if (showPhotoSource) {
        ImageSourceDialog(
            title = if (scanAfterPick) "Scan struk" else "Lampirkan foto",
            onDismiss = {
                showPhotoSource = false
                scanAfterPick = false
            },
            onCamera = {
                showPhotoSource = false
                photoPicker.openCamera()
            },
            onGallery = {
                showPhotoSource = false
                photoPicker.openGallery()
            }
        )
    }

    if (showDatePicker) {
        MyduitDatePickerDialog(
            initial = date,
            onDismiss = { showDatePicker = false },
            onSelect = { date = it }
        )
    }

    possibleDuplicate?.let { pending ->
        ConfirmDialog(
            title = "Transaksi mungkin duplikat",
            message = "Sudah ada transaksi dengan tanggal, jenis, nominal, dan dompet yang sama. Periksa sebelum mencatatnya lagi.",
            confirmLabel = "Tetap simpan",
            onDismiss = { possibleDuplicate = null },
            onConfirm = { saveTransaction(pending, checkDuplicate = false) }
        )
    }

    if (showDelete && editing != null) {
        val target = editing
        ConfirmDialog(
            title = "Hapus transaksi?",
            message = "Transaksi ini akan dihapus permanen, termasuk fotonya. Tindakan ini tidak bisa dibatalkan.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { showDelete = false },
            onConfirm = {
                scope.launch {
                    saving = true
                    runCatching { onDelete(target) }
                        .onSuccess {
                            saving = false
                            onDeleted()
                            onDismiss()
                        }
                        .onFailure {
                            saving = false
                            error = it.message ?: "Gagal menghapus transaksi"
                        }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletChips(
    title: String,
    wallets: List<WalletWithBalance>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    hide: Boolean
) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = InkSoft)
    Spacer(Modifier.height(Space.sm))
    if (wallets.isEmpty()) {
        Text(
            "Belum ada dompet. Tambahkan dompet di halaman Lainnya.",
            style = MaterialTheme.typography.bodySmall,
            color = Muted
        )
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        wallets.forEach { wallet ->
            PillChip(
                text = wallet.name,
                selected = selectedId == wallet.id,
                onClick = { onSelect(wallet.id) },
                icon = walletIcon(wallet.type)
            )
        }
    }
    wallets.firstOrNull { it.id == selectedId }?.let { wallet ->
        Spacer(Modifier.height(Space.xs))
        Text(
            "Saldo ${fmtIDR(wallet.balance, hide)}",
            style = MaterialTheme.typography.labelSmall,
            color = Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
