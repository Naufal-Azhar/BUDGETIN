package com.myduit.app.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.myduit.app.data.GoalDeposit
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.data.PhotoStore
import com.myduit.app.ui.Accent
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.Expense
import com.myduit.app.ui.Income
import com.myduit.app.ui.Ink
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.InputShape
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.PillShape
import com.myduit.app.ui.Radius
import com.myduit.app.ui.Space
import com.myduit.app.ui.SurfaceSoft
import com.myduit.app.ui.ImageSourceDialog
import com.myduit.app.ui.defaultDeadline
import com.myduit.app.ui.fmtDateFull
import com.myduit.app.ui.fmtDateShort
import com.myduit.app.ui.fmtIDR
import com.myduit.app.ui.formatWithThousands
import com.myduit.app.ui.goalIcon
import com.myduit.app.ui.monthlySavingNeeded
import com.myduit.app.ui.rememberImageSourcePicker
import kotlinx.coroutines.launch
import java.time.LocalDate

data class GoalDraft(
    val id: Long,
    val title: String,
    val targetAmount: Long,
    val period: String,
    val deadline: LocalDate,
    val photoPath: String?,
    val newPhoto: Uri?,
    val status: String,
    val barcode: String?,
    val createdAt: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalFormSheet(
    editing: GoalWithProgress?,
    onDismiss: () -> Unit,
    onSubmit: suspend (GoalDraft) -> Unit,
    onSaved: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(editing?.id) { mutableStateOf(editing?.title ?: "") }
    var target by remember(editing?.id) {
        mutableStateOf(editing?.targetAmount?.toString()?.let(::formatWithThousands) ?: "")
    }
    var period by remember(editing?.id) { mutableStateOf(editing?.period ?: "monthly") }
    var deadline by remember(editing?.id) {
        mutableStateOf(
            editing?.deadline?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.parse(defaultDeadline(period))
        )
    }
    var photoPath by remember(editing?.id) { mutableStateOf(editing?.photo) }
    var photoUri by remember(editing?.id) { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showPhotoSource by remember { mutableStateOf(false) }

    val picker = rememberImageSourcePicker(
        onPicked = { photoUri = it },
        onError = { error = it }
    )

    fun submit() {
        val parsed = target.filter { it.isDigit() }.toLongOrNull() ?: 0L
        if (title.isBlank()) {
            error = "Nama target wajib diisi"
            return
        }
        if (parsed <= 0L) {
            error = "Target harus lebih dari 0"
            return
        }
        scope.launch {
            saving = true
            error = null
            runCatching {
                onSubmit(
                    GoalDraft(
                        id = editing?.id ?: 0L,
                        title = title.trim(),
                        targetAmount = parsed,
                        period = period,
                        deadline = deadline,
                        photoPath = photoPath,
                        newPhoto = photoUri,
                        status = editing?.status ?: "active",
                        barcode = editing?.barcode,
                        createdAt = editing?.createdAt ?: ""
                    )
                )
            }.onSuccess {
                saving = false
                onSaved()
                onDismiss()
            }.onFailure {
                saving = false
                error = it.message ?: "Gagal menyimpan target"
            }
        }
    }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (editing == null) "Target Baru" else "Edit Target",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ink
                    )
                    Text(
                        "Tetapkan tujuan, lalu menabung bertahap",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
                IconButton(onClick = onDismiss, enabled = !saving) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = InkSoft)
                }
            }

            Spacer(Modifier.height(Space.lg))
            Text("Nama target", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Mis. Laptop baru", color = Muted) },
                singleLine = true,
                shape = InputShape,
                colors = fieldColors()
            )

            Spacer(Modifier.height(Space.lg))
            Text("Harga target", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            OutlinedTextField(
                value = target,
                onValueChange = { value ->
                    target = if (value.isBlank()) "" else formatWithThousands(value)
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

            Spacer(Modifier.height(Space.lg))
            Text("Periode", style = MaterialTheme.typography.labelLarge, color = InkSoft)
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                PillChip(
                    text = "Bulanan",
                    selected = period == "monthly",
                    onClick = {
                        period = "monthly"
                        deadline = LocalDate.parse(defaultDeadline("monthly"))
                    }
                )
                PillChip(
                    text = "Tahunan",
                    selected = period == "yearly",
                    onClick = {
                        period = "yearly"
                        deadline = LocalDate.parse(defaultDeadline("yearly"))
                    }
                )
            }

            Spacer(Modifier.height(Space.lg))
            Text("Tenggat", style = MaterialTheme.typography.labelLarge, color = InkSoft)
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
                        fmtDateFull(deadline.toString()),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                }
            }

            Spacer(Modifier.height(Space.lg))
            val preview = photoUri ?: PhotoStore.fileForPath(ctx, photoPath)
                ?.takeIf { it.exists() }
                ?.let { Uri.fromFile(it) }
            if (preview != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = preview,
                        contentDescription = "Foto target",
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(Radius.inner))
                    )
                    Spacer(Modifier.width(Space.md))
                    Column(Modifier.weight(1f)) {
                        Text("Foto target", style = MaterialTheme.typography.titleSmall, color = Ink)
                        TextButton(onClick = { photoPath = null; photoUri = null }) {
                            Text("Hapus foto", color = Expense)
                        }
                    }
                }
            } else {
                SecondaryButton(
                    text = "Lampirkan foto",
                    onClick = { showPhotoSource = true },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Filled.PhotoCamera
                )
            }

            if (error != null) {
                Spacer(Modifier.height(Space.md))
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = Expense)
            }

            Spacer(Modifier.height(Space.xl))
            PrimaryButton(
                text = if (editing == null) "Simpan target" else "Simpan perubahan",
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
                loading = saving,
                enabled = !saving
            )
            Spacer(Modifier.height(Space.md))
        }
    }

    if (showPhotoSource) {
        ImageSourceDialog(
            title = "Lampirkan foto",
            onDismiss = { showPhotoSource = false },
            onCamera = {
                showPhotoSource = false
                picker.openCamera()
            },
            onGallery = {
                showPhotoSource = false
                picker.openGallery()
            }
        )
    }

    if (showDatePicker) {
        MyduitDatePickerDialog(
            initial = deadline,
            onDismiss = { showDatePicker = false },
            onSelect = { deadline = it }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailSheet(
    goal: GoalWithProgress,
    deposits: List<GoalDeposit>,
    hide: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onMarkDone: () -> Unit,
    onDelete: () -> Unit,
    onAddDeposit: suspend (amount: Long, date: LocalDate, note: String) -> Unit,
    onDeleteDeposit: suspend (GoalDeposit) -> Unit,
    onMessage: (String) -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showDeposit by remember { mutableStateOf(false) }
    var depAmount by remember { mutableStateOf("") }
    var depNote by remember { mutableStateOf("") }
    var depDate by remember { mutableStateOf(LocalDate.now()) }
    var showDepDatePicker by remember { mutableStateOf(false) }
    var savingDeposit by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDeleteGoal by remember { mutableStateOf(false) }
    var showDeleteDeposit by remember { mutableStateOf<GoalDeposit?>(null) }
    var showMarkDone by remember { mutableStateOf(false) }

    val target = goal.targetAmount.coerceAtLeast(1)
    val fraction = (goal.deposited.toFloat() / target).coerceIn(0f, 1f)
    val percent = (fraction * 100).toInt()
    val remaining = (goal.targetAmount - goal.deposited).coerceAtLeast(0)
    val done = goal.status == "done"
    val photo = PhotoStore.fileForPath(ctx, goal.photo)
        ?.takeIf { it.exists() }
        ?.let { Uri.fromFile(it) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Detail Target",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = InkSoft)
                }
            }

            Spacer(Modifier.height(Space.md))
            if (photo != null) {
                AsyncImage(
                    model = photo,
                    contentDescription = "Foto target",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Spacer(Modifier.height(Space.lg))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    goalIcon(goal.title),
                    MaterialTheme.colorScheme.secondary,
                    size = 52.dp
                )
                Spacer(Modifier.width(Space.md))
                Column(Modifier.weight(1f)) {
                    Text(
                        goal.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Tenggat ${fmtDateFull(goal.deadline)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
                Surface(
                    shape = PillShape,
                    color = if (done) Income.copy(alpha = 0.16f) else SurfaceSoft,
                    border = if (done) null else BorderStroke(1.dp, Line)
                ) {
                    Text(
                        if (done) "Selesai" else "Aktif",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (done) Income else Ink,
                        modifier = Modifier.padding(horizontal = Space.md, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(Space.lg))
            MyduitCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Space.lg)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "$percent%",
                        style = MaterialTheme.typography.displaySmall,
                        color = Ink
                    )
                    Spacer(Modifier.width(Space.sm))
                    Text(
                        "terkumpul",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Spacer(Modifier.height(Space.sm))
                Text(
                    "${fmtIDR(goal.deposited, hide)} / ${fmtIDR(goal.targetAmount, hide)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink
                )
                Spacer(Modifier.height(Space.md))
                ProgressBar(fraction, if (done) Income else MaterialTheme.colorScheme.secondary, height = 10.dp)
                Spacer(Modifier.height(Space.sm))
                Text(
                    if (remaining > 0) "Kurang ${fmtIDR(remaining, hide)} lagi"
                    else "Target sudah tercapai",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (remaining > 0) Muted else Income
                )
            }

            if (!done && remaining > 0) {
                Spacer(Modifier.height(Space.md))
                MyduitCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Space.lg)) {
                    Text(
                        "Agar tercapai tepat waktu",
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink
                    )
                    Spacer(Modifier.height(Space.xs))
                    Text(
                        "Sisihkan sekitar ${fmtIDR(monthlySavingNeeded(remaining, goal.deadline), hide)} per bulan sampai ${fmtDateFull(goal.deadline)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }

            Spacer(Modifier.height(Space.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                PrimaryButton(
                    text = "Setor",
                    onClick = { showDeposit = !showDeposit },
                    modifier = Modifier.weight(1f),
                    enabled = !done
                )
                SecondaryButton(
                    text = "Edit",
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Edit
                )
            }
            if (!done) {
                TextButton(
                    onClick = { showMarkDone = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tandai sudah dibeli", color = Income)
                }
            }

            if (showDeposit && !done) {
                Spacer(Modifier.height(Space.md))
                MyduitCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Space.lg)) {
                    Text("Tambah setoran", style = MaterialTheme.typography.titleSmall, color = Ink)
                    Spacer(Modifier.height(Space.sm))
                    OutlinedTextField(
                        value = depAmount,
                        onValueChange = { value ->
                            depAmount = if (value.isBlank()) "" else formatWithThousands(value)
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Nominal setoran", color = Muted) },
                        leadingIcon = {
                            Text("Rp", style = MaterialTheme.typography.titleMedium, color = InkSoft)
                        },
                        singleLine = true,
                        shape = InputShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors()
                    )
                    Spacer(Modifier.height(Space.sm))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDepDatePicker = true },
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
                                fmtDateFull(depDate.toString()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.sm))
                    OutlinedTextField(
                        value = depNote,
                        onValueChange = { depNote = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Catatan (opsional)", color = Muted) },
                        singleLine = true,
                        shape = InputShape,
                        colors = fieldColors()
                    )
                    Spacer(Modifier.height(Space.md))
                    PrimaryButton(
                        text = "Tambah setoran",
                        onClick = {
                            val amount = depAmount.filter { it.isDigit() }.toLongOrNull() ?: 0L
                            if (amount <= 0L) {
                                error = "Setoran harus lebih dari 0"
                            } else {
                                scope.launch {
                                    savingDeposit = true
                                    error = null
                                    runCatching { onAddDeposit(amount, depDate, depNote.trim()) }
                                        .onSuccess {
                                            savingDeposit = false
                                            depAmount = ""
                                            depNote = ""
                                            depDate = LocalDate.now()
                                            onMessage("Setoran ditambahkan")
                                        }
                                        .onFailure {
                                            savingDeposit = false
                                            error = it.message ?: "Gagal menambah setoran"
                                        }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        loading = savingDeposit,
                        enabled = !savingDeposit
                    )
                    if (error != null) {
                        Spacer(Modifier.height(Space.sm))
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = Expense)
                    }
                }
            }

            Spacer(Modifier.height(Space.xl))
            Text("Riwayat setoran", style = MaterialTheme.typography.titleMedium, color = Ink)
            Spacer(Modifier.height(Space.sm))
            if (deposits.isEmpty()) {
                Text(
                    "Belum ada setoran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            } else {
                deposits.forEach { deposit ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = Space.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                fmtIDR(deposit.amount, hide),
                                style = MaterialTheme.typography.titleSmall,
                                color = Ink
                            )
                            Text(
                                "${fmtDateShort(deposit.date)}${if (deposit.note.isBlank()) "" else " · ${deposit.note}"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                        }
                        IconButton(onClick = { showDeleteDeposit = deposit }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus setoran", tint = Expense)
                        }
                    }
                    HorizontalDivider(color = Line)
                }
            }

            Spacer(Modifier.height(Space.lg))
            TextButton(
                onClick = { showDeleteGoal = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = Expense)
                Spacer(Modifier.width(Space.sm))
                Text("Hapus target", color = Expense)
            }
            Spacer(Modifier.height(Space.md))
        }
    }

    if (showDepDatePicker) {
        MyduitDatePickerDialog(
            initial = depDate,
            onDismiss = { showDepDatePicker = false },
            onSelect = { depDate = it }
        )
    }
    if (showMarkDone) {
        ConfirmDialog(
            title = "Tandai sudah dibeli?",
            message = "Target ini akan ditandai selesai. Riwayat setoran tetap tersimpan.",
            confirmLabel = "Tandai selesai",
            onDismiss = { showMarkDone = false },
            onConfirm = {
                onMarkDone()
            }
        )
    }
    if (showDeleteGoal) {
        ConfirmDialog(
            title = "Hapus target?",
            message = "Target dan seluruh riwayat setorannya akan dihapus permanen.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { showDeleteGoal = false },
            onConfirm = {
                onDelete()
                onDismiss()
            }
        )
    }
    showDeleteDeposit?.let { deposit ->
        ConfirmDialog(
            title = "Hapus setoran?",
            message = "Setoran ${fmtIDR(deposit.amount, hide)} akan dihapus dari riwayat.",
            confirmLabel = "Hapus",
            destructive = true,
            onDismiss = { showDeleteDeposit = null },
            onConfirm = {
                scope.launch {
                    runCatching { onDeleteDeposit(deposit) }
                        .onSuccess { onMessage("Setoran dihapus") }
                        .onFailure { onMessage(it.message ?: "Gagal menghapus setoran") }
                }
            }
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
