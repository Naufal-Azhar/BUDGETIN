package com.myduit.app.data

import java.time.LocalDate

/**
 * Validates strict ISO dates (YYYY-MM-DD). A regex alone accepts impossible
 * dates such as 2026-02-30, which would silently corrupt period aggregates.
 */
internal fun requireIsoDate(value: String, label: String): LocalDate {
    if (!value.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
        throw IllegalArgumentException("$label tidak valid")
    }
    return runCatching { LocalDate.parse(value) }
        .getOrElse { throw IllegalArgumentException("$label tidak valid") }
}
