package com.myduit.app.backup

import android.content.Context
import android.net.Uri
import com.myduit.app.data.Category
import com.myduit.app.data.ReceiptSplit
import com.myduit.app.data.Transaction
import com.myduit.app.data.Wallet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Exports all transactions as a UTF-8 CSV that opens cleanly in Excel/Sheets. */
internal object CsvExporter {
    data class Snapshot(
        val transactions: List<Transaction>,
        val categories: List<Category>,
        val wallets: List<Wallet>,
        val splits: List<ReceiptSplit>
    )

    suspend fun export(
        ctx: Context,
        snapshot: Snapshot,
        target: Uri
    ) = withContext(Dispatchers.IO) {
        val categoryNames = snapshot.categories.associate { it.id to it.name }
        val walletNames = snapshot.wallets.associate { it.id to it.name }
        val receiptSplits = snapshot.splits.groupBy(ReceiptSplit::transactionId)
        ctx.contentResolver.openOutputStream(target, "wt").use { out ->
            requireNotNull(out) { "Tidak bisa menulis file CSV" }
            out.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write("\uFEFF")
                writer.write("id,type,amount,category,wallet,note,date,photo,barcode,created_at,flow_kind,category_allocation\n")
                snapshot.transactions.forEach { trx ->
                    writer.write(
                        listOf(
                            trx.id.toString(),
                            trx.type,
                            trx.amount.toString(),
                            escape(categoryNames[trx.categoryId] ?: ""),
                            escape(trx.walletId?.let { walletNames[it] } ?: ""),
                            escape(trx.note),
                            trx.date,
                            escape(trx.photo ?: ""),
                            escape(trx.barcode ?: ""),
                            escape(trx.createdAt),
                            trx.flowKind,
                            escape(receiptSplits[trx.id].orEmpty().joinToString(" | ") {
                                "${categoryNames[it.categoryId] ?: it.categoryId}: ${it.amount}"
                            })
                        ).joinToString(",")
                    )
                    writer.write("\n")
                }
            }
        }
    }

    private fun escape(value: String): String {
        // Quoting alone does not stop spreadsheet formula execution. Prefix
        // user-controlled fields that start with a formula trigger.
        val safe = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
