package com.myduit.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReceiptOcrTest {
    @Test
    fun parsesIndonesianReceipt() {
        val result = ReceiptOcr.parse(
            """
            Toko Sejahtera
            Tanggal 18/11/2026
            Grand Total Rp 77.777
            """.trimIndent()
        )

        assertEquals(77_777L, result.amount)
        assertEquals(LocalDate.of(2026, 11, 18), result.date)
        assertEquals("Toko Sejahtera", result.merchant)
    }

    @Test
    fun parsesThousandAndDecimalSeparators() {
        val result = ReceiptOcr.parse("Total Rp 1.234.567,00")

        assertEquals(1_234_567L, result.amount)
    }
}
