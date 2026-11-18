package com.myduit.app.ui

import kotlin.math.roundToLong

fun walletTypeLabel(type: String): String = when (type) {
    "bank" -> "Bank"
    "ewallet" -> "E-wallet"
    "savings" -> "Tabungan"
    else -> "Tunai"
}

fun recurringFrequencyLabel(frequency: String): String = when (frequency) {
    "daily" -> "Harian"
    "weekly" -> "Mingguan"
    else -> "Bulanan"
}

fun subscriptionCycleLabel(cycle: String): String = when (cycle) {
    "weekly" -> "Mingguan"
    "yearly" -> "Tahunan"
    else -> "Bulanan"
}

/** Rough monthly cost of a subscription, used for summaries and forecast context. */
fun monthlySubscriptionEquivalent(amount: Long, cycle: String): Long = when (cycle) {
    "weekly" -> (amount * 52.0 / 12.0).roundToLong()
    "yearly" -> (amount / 12.0).roundToLong()
    else -> amount
}

fun nextPeriod(dateIso: String, interval: String): String {
    val date = runCatching { java.time.LocalDate.parse(dateIso) }.getOrNull() ?: return dateIso
    val next = when (interval) {
        "daily" -> date.plusDays(1)
        "weekly" -> date.plusWeeks(1)
        "yearly" -> date.plusYears(1)
        else -> date.plusMonths(1)
    }
    return next.toString()
}
