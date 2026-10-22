package com.myduit.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myduit.app.AppContainer
import com.myduit.app.data.Category
import com.myduit.app.ui.Income
import com.myduit.app.ui.InkSoft
import com.myduit.app.ui.Jago
import com.myduit.app.ui.Surface
import kotlinx.coroutines.launch

@Composable
fun MoreScreen(container: AppContainer, onDatabaseReplaced: () -> Unit) {
    val vm: MoreViewModel = viewModel(factory = vmFactory(container))
    val cats by vm.categories.collectAsStateWithLifecycle()
    val hide by vm.hideNominal.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf<String?>(null) }

    var showAddCat by remember { mutableStateOf(false) }

    // SAF launchers
    val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching { vm.exportBackup(uri); msg = "Backup dibuat" }
                .onFailure { msg = it.message }
        }
    }
    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching { vm.restoreBackup(uri); msg = "Restore selesai. Memuat ulang…" }
                .onFailure { msg = it.message }
            container.reset()
            onDatabaseReplaced()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Lainnya", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = Surface) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Sembunyikan nominal")
                        Text("Tampil nominal jadi ••••", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                    }
                    Switch(checked = hide, onCheckedChange = { v ->
                        scope.launch { vm.setHideNominal(v) }
                    })
                }
            }
        }

        item {
            Text("Kategori", fontWeight = FontWeight.SemiBold)
        }
        items(cats, key = { it.id }) { c ->
            Surface(modifier = Modifier.animateItem(), shape = RoundedCornerShape(12.dp), color = Surface) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(c.name, modifier = Modifier.weight(1f))
                    Text(if (c.type == "income") "Pemasukan" else "Pengeluaran", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                    IconButton(onClick = {
                        scope.launch {
                            runCatching { vm.deleteCategory(c) }
                                .onFailure { msg = it.message }
                        }
                    }) { Icon(Icons.Filled.Delete, null) }
                }
            }
        }
        item {
            OutlinedButton(onClick = { showAddCat = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null); Spacer(Modifier.width(4.dp)); Text("Tambah Kategori")
            }
        }

        item {
            Text("Backup & Data", fontWeight = FontWeight.SemiBold)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { createDoc.launch("myduit-backup.zip") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Backup ke file ZIP")
                }
                OutlinedButton(onClick = { openDoc.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Restore dari backup")
                }
                Text(
                    "Backup berisi database + foto. Restore mengganti semua data lokal.",
                    style = MaterialTheme.typography.bodySmall, color = InkSoft
                )
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }

    if (showAddCat) {
        AddCategoryDialog(
            onDismiss = { showAddCat = false },
            onAdd = { name, type ->
                scope.launch {
                    runCatching { vm.addCategory(name, type) }
                        .onSuccess { showAddCat = false }
                        .onFailure { msg = it.message }
                }
            }
        )
    }

    msg?.let {
        LaunchedEffect(it) {
            Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show()
            msg = null
        }
    }
}

@Composable
private fun AddCategoryDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("expense") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { Button(onClick = { onAdd(name, type) }) { Text("Tambah") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
        title = { Text("Kategori Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama") }, singleLine = true)
                Row {
                    FilterChip(selected = type == "expense", onClick = { type = "expense" }, label = { Text("Pengeluaran") })
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = type == "income", onClick = { type = "income" }, label = { Text("Pemasukan") })
                }
            }
        }
    )
}
