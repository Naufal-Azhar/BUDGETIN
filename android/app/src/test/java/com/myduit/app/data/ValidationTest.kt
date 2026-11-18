package com.myduit.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ValidationTest {
    @Test
    fun validIsoDate_isAccepted() {
        assertEquals(LocalDate.of(2026, 11, 18), requireIsoDate("2026-11-18", "Tanggal"))
    }

    @Test
    fun impossibleOrNonPaddedDate_isRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            requireIsoDate("2026-02-30", "Tanggal")
        }
        assertThrows(IllegalArgumentException::class.java) {
            requireIsoDate("2026-2-3", "Tanggal")
        }
    }

    @Test
    fun photoPath_rejectsTraversal() {
        assertTrue(PhotoStore.isValidPath("/uploads/foto.jpg"))
        assertFalse(PhotoStore.isValidPath("/uploads/../foto.jpg"))
        assertFalse(PhotoStore.isValidPath("/uploads/a/b.jpg"))
        assertFalse(PhotoStore.isValidPath("uploads/foto.jpg"))
    }
}
