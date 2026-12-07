package com.myduit.app.ui

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

private val idLocale = Locale.forLanguageTag("id-ID")
private val rupiah = NumberFormat.getInstance(idLocale)
private val dateFull = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
private val dateShort = DateTimeFormatter.ofPattern("d MMM", idLocale)

fun fmtIDR(v: Long): String = "Rp ${rupiah.format(v)}"

/** Compact amounts for charts and mini cards. */
fun fmtCompactIDR(v: Long, hide: Boolean = false): String {
    if (hide) return "Rp ••••"
    val sign = if (v < 0) "-" else ""
    val absolute = abs(v)
    val body = when {
        absolute >= 1_000_000_000 -> "${oneDecimal(absolute / 1_000_000_000.0)} M"
        absolute >= 1_000_000 -> "${oneDecimal(absolute / 1_000_000.0)} jt"
        absolute >= 1_000 -> "${oneDecimal(absolute / 1_000.0)} rb"
        else -> absolute.toString()
    }
    return "${sign}Rp $body"
}

private fun oneDecimal(x: Double): String {
    val rounded = round(x * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString()
    else String.format(idLocale, "%.1f", rounded)
}

/** Sisipkan '.' tiap 3 digit dari kanan. "50000" → "50.000". */
fun formatWithThousands(input: String): String {
    val digits = input.filter { it.isDigit() }
    if (digits.isEmpty()) return ""
    return digits.reversed().chunked(3).joinToString(".").reversed()
}

/** Hide nominal as "Rp ••••" when hideNominal is true. */
fun fmtIDR(v: Long, hide: Boolean): String =
    if (hide) "Rp ••••" else fmtIDR(v)

fun fmtDateFull(iso: String): String =
    runCatching { LocalDate.parse(iso).format(dateFull) }.getOrDefault(iso)

fun fmtDateShort(iso: String): String =
    runCatching { LocalDate.parse(iso).format(dateShort) }.getOrDefault(iso)

fun fmtBytes(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return "Tidak diketahui"
    return when {
        bytes >= 1L shl 30 -> String.format(idLocale, "%.1f GB", bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> String.format(idLocale, "%.1f MB", bytes / (1L shl 20).toDouble())
        bytes >= 1L shl 10 -> String.format(idLocale, "%.1f KB", bytes / (1L shl 10).toDouble())
        else -> "$bytes B"
    }
}

private val monthNames = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

private val monthShortNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
)

fun monthName(month: Int): String = monthNames[(month - 1).coerceIn(0, 11)]

fun monthShortName(month: Int): String = monthShortNames[(month - 1).coerceIn(0, 11)]

fun yearMonthLabel(period: YearMonth): String = "${monthName(period.monthValue)} ${period.year}"

fun chartMonthLabel(isoMonth: String): String =
    runCatching {
        val ym = YearMonth.parse(isoMonth)
        "${monthShortName(ym.monthValue)} ${ym.year.toString().takeLast(2)}"
    }.getOrDefault(isoMonth)

/** Default deadline: end of current month for monthly, 31 Des for yearly. */
fun defaultDeadline(period: String): String {
    val today = LocalDate.now()
    return when (period) {
        "monthly" -> today.withDayOfMonth(today.lengthOfMonth()).toString()
        else -> LocalDate.of(today.year, 12, 31).toString()
    }
}

fun daysUntil(iso: String): Long = runCatching {
    ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(iso))
}.getOrDefault(0L)

/** Saran setoran per bulan agar target selesai sebelum deadline. */
fun monthlySavingNeeded(remaining: Long, deadlineIso: String, today: LocalDate = LocalDate.now()): Long {
    if (remaining <= 0) return 0
    val deadline = runCatching { LocalDate.parse(deadlineIso) }.getOrDefault(today)
    val months = ChronoUnit.MONTHS.between(
        YearMonth.from(today),
        YearMonth.from(deadline)
    ).coerceAtLeast(1)
    return 1 + (remaining - 1) / months
}
