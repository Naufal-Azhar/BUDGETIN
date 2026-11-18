package com.myduit.app.data

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ReceiptScanResult(
    val rawText: String,
    val amount: Long?,
    val date: LocalDate?,
    val merchant: String?
)

/**
 * Fully offline receipt OCR using ML Kit's bundled Latin recognizer.
 * Result is only a suggestion; the user reviews it in the transaction sheet.
 */
object ReceiptOcr {
    private val numberRegex = Regex("""\d[\d.,]{2,}""")
    private val dateRegexes = listOf(
        Regex("""\b\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}\b"""),
        Regex("""\b\d{4}-\d{1,2}-\d{1,2}\b"""),
        Regex("""\b\d{1,2}\s+[A-Za-z]{3,9}\s+\d{4}\b""")
    )
    private val dateFormatters = listOf(
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("d-M-yyyy"),
        DateTimeFormatter.ofPattern("d.M.yyyy"),
        DateTimeFormatter.ofPattern("yyyy-M-d"),
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID")),
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID")),
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    )
    private val amountKeywords = listOf(
        "grand total", "total bayar", "total belanja", "total", "jumlah",
        "amount", "nominal", "subtotal"
    )
    private val dateKeywords = listOf("tanggal", "tgl", "date")
    private val merchantNoise = listOf(
        "total", "subtotal", "rp", "tanggal", "tgl", "date", "kasir", "cashier",
        "invoice", "struk", "receipt", "telp", "tel", "npwp", "jl", "jalan",
        "qty", "item", "harga", "terima kasih", "thank", "cash", "tunai", "kembali"
    )

    suspend fun scan(ctx: Context, uri: Uri): ReceiptScanResult = withContext(Dispatchers.IO) {
        val image = InputImage.fromFilePath(ctx, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val text = Tasks.await(recognizer.process(image)).text
            parse(text)
        } finally {
            recognizer.close()
        }
    }

    internal fun parse(text: String): ReceiptScanResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        return ReceiptScanResult(
            rawText = text,
            amount = parseAmount(lines),
            date = parseDate(lines),
            merchant = parseMerchant(lines)
        )
    }

    private fun parseAmount(lines: List<String>): Long? {
        val candidates = mutableListOf<Pair<Int, Long>>()
        lines.forEach { line ->
            val lower = line.lowercase()
            val priority = when {
                lower.contains("grand total") -> 4
                lower.contains("total") -> 3
                amountKeywords.any { lower.contains(it) } -> 2
                else -> 0
            }
            if (priority > 0) {
                numbersIn(line).forEach { candidates.add(priority to it) }
            }
        }
        candidates.maxWithOrNull(compareBy<Pair<Int, Long>> { it.first }.thenBy { it.second })
            ?.let { return it.second }
        // Fallback: only numbers on lines that mention currency, to avoid picking dates/years.
        val currencyNumbers = lines
            .filter { line ->
                val lower = line.lowercase()
                lower.contains("rp") || lower.contains("idr")
            }
            .flatMap { numbersIn(it) }
        return currencyNumbers.maxOrNull()
    }

    private fun parseDate(lines: List<String>): LocalDate? {
        val prioritized = lines.filter { line ->
            val lower = line.lowercase()
            dateKeywords.any { lower.contains(it) }
        }
        val source = prioritized.ifEmpty { lines }
        source.forEach { line ->
            dateRegexes.forEach { regex ->
                regex.findAll(line).forEach { match ->
                    parseDateToken(match.value)?.let { return it }
                }
            }
        }
        return null
    }

    private fun parseDateToken(token: String): LocalDate? {
        dateFormatters.forEach { formatter ->
            val parsed = runCatching { LocalDate.parse(token, formatter) }.getOrNull()
            if (parsed != null) {
                return if (parsed.year < 100) parsed.withYear(2000 + parsed.year) else parsed
            }
        }
        return null
    }

    private fun parseMerchant(lines: List<String>): String? = lines.firstOrNull { line ->
        val lower = line.lowercase()
        line.length in 3..60 &&
            line.count { it.isLetter() } >= 3 &&
            merchantNoise.none { lower.contains(it) } &&
            !line.matches(Regex("""[\d\s.,:/\\-]+"""))
    }

    private fun numbersIn(line: String): List<Long> =
        numberRegex.findAll(line).mapNotNull { parseNumber(it.value) }.toList()

    private fun parseNumber(raw: String): Long? {
        var value = raw.replace(" ", "")
        if (value.count { it.isDigit() } == 0) return null
        val hasDot = '.' in value
        val hasComma = ',' in value
        value = when {
            hasDot && hasComma -> {
                if (value.lastIndexOf(',') > value.lastIndexOf('.')) {
                    value.replace(".", "").replace(',', '.')
                } else {
                    value.replace(",", "")
                }
            }
            hasComma -> {
                val parts = value.split(',')
                if (parts.size == 2 && parts[1].length == 2) value.replace(',', '.')
                else value.replace(",", "")
            }
            hasDot -> {
                val parts = value.split('.')
                if (parts.size == 2 && parts[1].length <= 2) value
                else value.replace(".", "")
            }
            else -> value
        }
        val digits = value.substringBefore('.').filter { it.isDigit() }
        return digits.toLongOrNull()?.takeIf { it > 0 }
    }
}
