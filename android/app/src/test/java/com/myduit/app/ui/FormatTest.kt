package com.myduit.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FormatTest {
    @Test
    fun thousandsSeparator_handlesEmptyAndGroups() {
        assertEquals("", formatWithThousands(""))
        assertEquals("0", formatWithThousands("0"))
        assertEquals("50.000", formatWithThousands("50000"))
        assertEquals("1.234.567", formatWithThousands("1.234.567"))
    }

    @Test
    fun compactAmount_usesIndonesianUnits() {
        assertEquals("Rp 999", fmtCompactIDR(999))
        assertEquals("Rp 1 rb", fmtCompactIDR(1_000))
        assertEquals("Rp 1,5 jt", fmtCompactIDR(1_500_000))
        assertEquals("Rp 2 M", fmtCompactIDR(2_000_000_000))
    }

    @Test
    fun hiddenAmounts_areMasked() {
        assertEquals("Rp ••••", fmtIDR(50_000, true))
        assertEquals("Rp 50.000", fmtIDR(50_000, false))
        assertEquals("Rp ••••", fmtCompactIDR(50_000, true))
    }

    @Test fun monthlySavingRoundsUpWithoutOverflow() {
        val today = LocalDate.of(2026, 1, 15)
        assertEquals(4L, monthlySavingNeeded(10L, "2026-04-01", today))
        assertEquals(Long.MAX_VALUE / 2 + 1, monthlySavingNeeded(Long.MAX_VALUE, "2026-03-01", today))
        assertEquals(0L, monthlySavingNeeded(0L, "2026-03-01", today))
    }
}
