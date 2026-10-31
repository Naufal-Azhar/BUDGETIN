package com.myduit.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.myduit.app.data.Category
import com.myduit.app.data.GoalWithProgress
import com.myduit.app.data.TrxTotals
import com.myduit.app.ui.screens.DashboardPreviewContent
import com.myduit.app.ui.screens.GoalsPreviewContent
import com.myduit.app.ui.screens.TransactionsPreviewContent

/**
 * Previews untuk Android Studio Design view. Tidak dipakai runtime.
 * Buka file ini (atau screen files) di AS → tab Split/Design → preview muncul.
 */
@Preview(name = "Dashboard", showBackground = true, widthDp = 380, heightDp = 720)
@Composable
fun DashboardPreview() {
    MyduitThemePreview {
        Surface {
            DashboardPreviewContent(
                totals = TrxTotals(income = 8_000_000, expense = 1_250_000, count = 3),
                categories = sampleCategories(),
                goals = sampleGoals(),
                hide = false
            )
        }
    }
}

@Preview(name = "Dashboard - hide nominal", showBackground = true, widthDp = 380, heightDp = 720)
@Composable
fun DashboardPreviewHidden() {
    MyduitThemePreview {
        Surface {
            DashboardPreviewContent(
                totals = TrxTotals(income = 8_000_000, expense = 1_250_000, count = 3),
                categories = sampleCategories(),
                goals = sampleGoals(),
                hide = true
            )
        }
    }
}

@Preview(name = "Transactions", showBackground = true, widthDp = 380, heightDp = 720)
@Composable
fun TransactionsPreview() {
    MyduitThemePreview {
        Surface {
            TransactionsPreviewContent(categories = sampleCategories())
        }
    }
}

@Preview(name = "Goals", showBackground = true, widthDp = 380, heightDp = 720)
@Composable
fun GoalsPreview() {
    MyduitThemePreview {
        Surface {
            GoalsPreviewContent(goals = sampleGoals(), hide = false)
        }
    }
}

private fun sampleCategories() = listOf(
    Category(id = 1, name = "Gaji", type = "income"),
    Category(id = 2, name = "Bonus", type = "income"),
    Category(id = 7, name = "Makan & Minum", type = "expense"),
    Category(id = 8, name = "Transportasi", type = "expense"),
    Category(id = 9, name = "Tagihan", type = "expense"),
    Category(id = 10, name = "Belanja", type = "expense")
)

private fun sampleGoals() = listOf(
    GoalWithProgress(
        id = 1, title = "HP baru", targetAmount = 15_000_000,
        period = "yearly", deadline = "2026-12-31", status = "active",
        photo = null, barcode = null, createdAt = "",
        deposited = 5_000_000
    ),
    GoalWithProgress(
        id = 2, title = "Sepatu lari", targetAmount = 1_200_000,
        period = "monthly", deadline = "2026-10-31", status = "active",
        photo = null, barcode = null, createdAt = "",
        deposited = 400_000
    )
)

