package com.myduit.app.data

import com.myduit.app.intelligence.parser.ReceiptBounds
import com.myduit.app.domain.model.ReceiptItem
import com.myduit.app.intelligence.parser.ReceiptLine
import com.myduit.app.intelligence.parser.ReceiptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReceiptOcrTest {
    @Test
    fun parsesIndonesianReceipt() {
        val result = ReceiptParser.parse(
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
        val result = ReceiptParser.parse("Total Rp 1.234.567,00")

        assertEquals(1_234_567L, result.amount)
    }

    @Test fun totalBayarIsNotTheLargestAmount() {
        val result = ReceiptParser.parse(
            """
            Sub Total Rp100.000
            Diskon Rp20.000
            Total Bayar Rp80.000
            Tunai Rp100.000
            Kembali Rp20.000
            """.trimIndent()
        )
        assertEquals(80_000L, result.amount)
        assertTrue(result.warnings.isEmpty())
    }

    @Test fun plainSubtotalDoesNotCompeteWithPlainTotal() {
        assertEquals(80_000L, ReceiptParser.parse("Subtotal 100.000\nTotal 80.000").amount)
    }

    @Test fun doesNotGuessTotalFromProductPricesOrQuantities() {
        assertNull(ReceiptParser.parse("Susu Rp50.000\nSubtotal Rp50.000\nJumlah 3").amount)
    }

    @Test fun rejectsConflictingTotalAndBadlyGroupedOrFractionalAmounts() {
        listOf("Total 50.000\nTotal 500.000", "Total 10.00.000", "Total 15.000,50", "Total 15.000 50.000")
            .forEach { text ->
                val result = ReceiptParser.parse(text)
                assertNull(text, result.amount)
                assertTrue(text, result.warnings.isNotEmpty())
            }
    }

    @Test fun recognizesWholeRupiahInBothFormats() {
        listOf("15000", "15.000", "Rp15.000", "15,000", "15.000,00", "15,000.00").forEach {
            assertEquals(it, 15_000L, ReceiptParser.parse("Total: $it").amount)
        }
    }

    @Test fun checksServiceFeesAndIncludedTaxWithoutAddingTaxTwice() {
        val result = ReceiptParser.parse(
            "Subtotal 100.000\nService Charge 5.000\nBiaya Admin 1000\nPPN termasuk 10.000\nTotal 106.000"
        )
        assertEquals(106_000L, result.amount)
        assertTrue(result.warnings.isEmpty())
    }

    @Test fun flagsArithmeticMismatchAndKeepsExplicitTotalForReview() {
        val result = ReceiptParser.parse("Subtotal 100.000\nPPN 10.000\nTotal 120.000\nCash 150.000\nChange 10.000")
        assertEquals(120_000L, result.amount)
        assertTrue(result.warnings.any { "kembalian" in it })
        assertTrue(result.warnings.any { "Subtotal" in it })
    }

    @Test fun onlyJoinsSplitLabelToAnUnambiguousSameRowAmount() {
        val label = ReceiptLine("TOTAL", ReceiptBounds(10, 40, 50, 50))
        val amount = ReceiptLine("Rp15.000", ReceiptBounds(80, 41, 145, 51))
        val earlierPrice = ReceiptLine("Rp300.000", ReceiptBounds(80, 19, 145, 29))
        val result = ReceiptParser.parse("TOTAL\nRp15.000\nRp300.000", listOf(label, earlierPrice, amount))
        assertEquals(15_000L, result.amount)
        assertEquals(amount.bounds, result.lines.last().bounds)
        assertNull(ReceiptParser.parse("TOTAL", listOf(label, amount, amount.copy(text = "Rp16.000"))).amount)
    }

    @Test fun refundDoesNotPrefillExpenseAmount() {
        val result = ReceiptParser.parse("RETUR PEMBELIAN\nTotal 15.000")
        assertNull(result.amount)
        assertTrue(result.warnings.any { "refund" in it })
    }

    @Test fun doesNotCorrectImpossibleDateOrOverflowingAmount() {
        val result = ReceiptParser.parse("Tanggal: 31/02/2026\nTotal 10000000000000000000")
        assertNull(result.date)
        assertNull(result.amount)
    }

    @Test fun readsProductRowsWithoutInventingMissingLineTotals() {
        val result = ReceiptParser.parse(
            "KOPI SACH 2 PCS x Rp 15.000 Rp 30.000\nSUSU UHT 3 × 6,000\nTotal Bayar 48.000"
        )
        assertEquals(
            listOf(ReceiptItem("KOPI SACH", 2, 15_000, 30_000), ReceiptItem("SUSU UHT", 3, 6_000, null)),
            result.items
        )
        assertEquals(48_000L, result.amount)
        assertNull(result.merchant)
    }

    @Test fun itemMismatchDoesNotChangePrintedTotalsOrOverflow() {
        val result = ReceiptParser.parse(
            "BERAS 2 x 9223372036854775807 9.000\nTUNAI 2 x 5.000 10.000\nTotal 9.000"
        )
        assertEquals(9_000L, result.items.single().lineTotal)
        assertEquals(9_000L, result.amount)
        assertTrue(result.warnings.any { "harga satuan" in it })
    }

    @Test fun doesNotTreatPlainPriceOrFractionalUnitPriceAsAnItemSuggestion() {
        val result = ReceiptParser.parse("Jalan Merdeka 55.000\nTEH 2 x 10.500,25 21.000\nTotal 21.000")
        assertTrue(result.items.isEmpty())
        assertTrue(result.warnings.any { "baris barang" in it })
    }
}
