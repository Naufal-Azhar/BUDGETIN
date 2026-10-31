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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.data.PhotoStore
import com.myduit.app.data.Transaction
import com.myduit.app.ui.*
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(container: AppContainer) {
    val vm: TransactionsViewModel = viewModel(factory = vmFactory(container))
    val trx by vm.transactions.collectAsStateWithLifecycle()
    val cats by vm.categories.collectAsStateWithLifecycle()
    val type by vm.type.collectAsStateWithLifecycle()
    val catId by vm.categoryId.collectAsStateWithLifecycle()
    val query by vm.q.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var snackbar by remember { mutableStateOf<String?>(null) }

    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Transaction?>(null) }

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
        TransactionsBody(
            inner = inner,
            trx = trx,
            cats = cats,
            type = type,
            catId = catId,
            query = query,
            onQueryChange = vm::setQuery,
            onTypeChange = vm::setType,
            onTrxClick = { editing = it; showForm = true }
        )
    }

    if (showForm) {
        TrxFormDialog(
            container = container,
            editing = editing,
            categories = cats,
            onDismiss = { showForm = false },
            onSaved = { showForm = false },
            onDelete = { t ->
                scope.launch {
                    runCatching { vm.delete(t) }.onFailure { snackbar = it.message }
                    showForm = false
                }
            }
        )
    }

    snackbar?.let {
        LaunchedEffect(it) {
            Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show()
            snackbar = null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionsBody(
    inner: PaddingValues,
    trx: List<Transaction>,
    cats: List<Category>,
    type: String?,
    catId: Long?,
    query: String,
    onQueryChange: (String) -> Unit,
    onTypeChange: (String?) -> Unit,
    onTrxClick: (Transaction) -> Unit
) {
    Column(Modifier.padding(inner).fillMaxSize()) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Cari catatan…") },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Filled.Close, null) }
                }
            }
        )
        Row(
            Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = type == null, onClick = { onTypeChange(null) }, label = { Text("Semua") })
            FilterChip(selected = type == "income", onClick = { onTypeChange("income") }, label = { Text("Masuk") })
            FilterChip(selected = type == "expense", onClick = { onTypeChange("expense") }, label = { Text("Keluar") })
        }

        if (trx.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada transaksi", color = InkSoft)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(trx, key = { it.id }) { t ->
                    val cat = cats.firstOrNull { it.id == t.categoryId }
                    TrxCard(
                        t = t,
                        emoji = emojiForCategory(cat?.name ?: "?", t.type),
                        catName = cat?.name ?: "?",
                        onClick = { onTrxClick(t) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

/** Stub for AS Preview. Uses sample transactions. */
@Composable
fun TransactionsPreviewContent(categories: List<Category>) {
    val sample = listOf(
        Transaction(id = 1, type = "income", amount = 8_000_000, categoryId = 1,
            note = "Gaji bulan ini", date = "2026-10-01"),
        Transaction(id = 2, type = "expense", amount = 35_000, categoryId = 7,
            note = "Makan siang", date = "2026-10-20"),
        Transaction(id = 3, type = "expense", amount = 250_000, categoryId = 9,
            note = "Listrik", date = "2026-10-15")
    )
    Scaffold { inner ->
        TransactionsBody(
            inner = inner, trx = sample, cats = categories,
            type = null, catId = null, query = "",
            onQueryChange = {}, onTypeChange = {}, onTrxClick = {}
        )
    }
}

@Composable
private fun TrxCard(t: Transaction, emoji: String, catName: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Surface
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(catName, fontWeight = FontWeight.Medium)
                if (t.note.isNotBlank()) {
                    Text(t.note, style = MaterialTheme.typography.bodySmall, color = InkSoft, maxLines = 1)
                }
                Text(fmtDateShort(t.date), style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
            Text(
                fmtIDR(t.amount),
                color = if (t.type == "income") Income else Expense,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrxFormDialog(
    container: AppContainer,
    editing: Transaction?,
    categories: List<com.myduit.app.data.Category>,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    onDelete: (Transaction) -> Unit
) {
    val vm: TransactionsViewModel = viewModel(factory = vmFactory(container))
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var err by remember { mutableStateOf<String?>(null) }

    var type by remember { mutableStateOf(editing?.type ?: "expense") }
    var amount by remember { mutableStateOf(editing?.amount?.toString() ?: "") }
    var categoryId by remember { mutableStateOf(editing?.categoryId ?: categories.firstOrNull { it.type == type }?.id ?: 0L) }
    var date by remember { mutableStateOf(editing?.date ?: todayIso()) }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var photoPath by remember { mutableStateOf(editing?.photo) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberPhotoPicker { uri -> photoUri = uri }
    val availCats = categories.filter { it.type == type }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = {
                scope.launch {
                    runCatching {
                        val amt = amount.replace("[^0-9]".toRegex(), "").toLongOrNull() ?: 0L
                        require(amt > 0) { "Nominal harus > 0" }
                        require(categoryId > 0) { "Pilih kategori" }
                        val path = if (photoUri != null) {
                            vm.savePhoto(photoUri!!)
                        } else photoPath
                        vm.save(
                            id = editing?.id ?: 0L,
                            type = type, amount = amt, categoryId = categoryId,
                            date = date, note = note, photoPath = path
                        )
                    }.onSuccess { onSaved() }
                        .onFailure { err = it.message ?: "Gagal menyimpan" }
                }
            }) { Text("Simpan") }
        },
        dismissButton = {
            Row {
                if (editing != null) {
                    TextButton(onClick = { onDelete(editing) }) {
                        Icon(Icons.Filled.Delete, null); Spacer(Modifier.width(4.dp)); Text("Hapus")
                    }
                }
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        },
        title = { Text(if (editing == null) "Catat Transaksi" else "Edit Transaksi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Type toggle
                Row {
                    FilterChip(
                        selected = type == "expense",
                        onClick = {
                            type = "expense"
                            categoryId = availCats.firstOrNull()?.id ?: 0L
                        },
                        label = { Text("Pengeluaran") }
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = type == "income",
                        onClick = {
                            type = "income"
                            categoryId = availCats.firstOrNull()?.id ?: 0L
                        },
                        label = { Text("Pemasukan") }
                    )
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { s ->
                        // Strip non-digit, lalu format pakai titik ribuan (id-ID).
                        amount = if (s.isBlank()) "" else formatWithThousands(s)
                    },
                    label = { Text("Nominal (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                var catExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    OutlinedTextField(
                        value = availCats.firstOrNull { it.id == categoryId }?.name ?: "Pilih kategori",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        availCats.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = {
                                categoryId = c.id
                                catExpanded = false
                            })
                        }
                    }
                }
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Tanggal (YYYY-MM-DD)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan") },
                    singleLine = true
                )

                // Photo
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { picker.launch(imageOnlyRequest()) }) {
                        Icon(Icons.Filled.CameraAlt, null); Spacer(Modifier.width(4.dp)); Text("Foto")
                    }
                    Spacer(Modifier.width(8.dp))
                    val previewPath = photoUri ?: PhotoStore.fileForPath(ctx, photoPath)?.let { Uri.fromFile(it) }
                    if (previewPath != null) {
                        AsyncImage(
                            model = previewPath,
                            contentDescription = "Bukti",
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
                if (photoPath != null || photoUri != null) {
                    TextButton(onClick = { photoPath = null; photoUri = null }) { Text("Hapus foto") }
                }
                err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    )
}
