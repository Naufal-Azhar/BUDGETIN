package com.myduit.app.ui

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val idLocale = Locale("id", "ID")
private val rupiah = NumberFormat.getInstance(idLocale)
private val dateFull = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
private val dateShort = DateTimeFormatter.ofPattern("d MMM", idLocale)

fun fmtIDR(v: Long): String = "Rp ${rupiah.format(v)}"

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

fun todayIso(): String = LocalDate.now().toString()

/** Default deadline: end of current month for monthly, 31 Des for yearly. */
fun defaultDeadline(period: String): String {
    val today = LocalDate.now()
    return when (period) {
        "monthly" -> today.withDayOfMonth(today.lengthOfMonth()).toString()
        else -> LocalDate.of(today.year, 12, 31).toString()
    }
}

fun daysUntil(iso: String): Long = runCatching {
    java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(iso))
}.getOrDefault(0L)

fun emojiForCategory(name: String, type: String): String = when {
    name.contains("gaji", ignoreCase = true) -> "💼"
    name.contains("bonus", ignoreCase = true) -> "🎁"
    name.contains("freelance", ignoreCase = true) -> "💻"
    name.contains("investasi", ignoreCase = true) -> "📈"
    name.contains("hadiah", ignoreCase = true) -> "🎀"
    name.contains("makan", ignoreCase = true) -> "🍽️"
    name.contains("transport", ignoreCase = true) -> "🚗"
    name.contains("tagihan", ignoreCase = true) -> "🧾"
    name.contains("belanja", ignoreCase = true) -> "🛍️"
    name.contains("hiburan", ignoreCase = true) -> "🎬"
    name.contains("sehat", ignoreCase = true) -> "💊"
    name.contains("didik", ignoreCase = true) || name.contains("pendidikan", ignoreCase = true) -> "📚"
    type == "income" -> "💰"
    else -> "📦"
}

fun emojiForGoal(title: String): String = when {
    title.contains("hp", ignoreCase = true) || title.contains("phone", ignoreCase = true) -> "📱"
    title.contains("sepatu", ignoreCase = true) -> "👟"
    title.contains("laptop", ignoreCase = true) || title.contains("komputer", ignoreCase = true) -> "💻"
    title.contains("motor", ignoreCase = true) -> "🏍️"
    title.contains("mobil", ignoreCase = true) -> "🚗"
    title.contains("rumah", ignoreCase = true) || title.contains("kpr", ignoreCase = true) -> "🏠"
    title.contains("liburan", ignoreCase = true) || title.contains("travel", ignoreCase = true) -> "✈️"
    title.contains("nikah", ignoreCase = true) || title.contains("wedding", ignoreCase = true) -> "💍"
    title.contains("pendidikan", ignoreCase = true) || title.contains("kuliah", ignoreCase = true) -> "📚"
    title.contains("gadget", ignoreCase = true) -> "🎧"
    else -> "🎯"
}
