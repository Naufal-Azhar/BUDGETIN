package com.myduit.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Tokens dari style.css lama (versi terang bank-digital).
val Bg = Color(0xFFF4F4F6)
val Surface = Color(0xFFFFFFFF)
val Ink = Color(0xFF1C1B1F)
val InkSoft = Color(0xFF6B6A70)
val Jago = Color(0xFFFFC800)
val JagoDark = Color(0xFFF5A623)
val Expense = Color(0xFFE53935)
val Income = Color(0xFF2E7D32)
val PillBg = Color(0xFFEDEDF0)

object Dim {
    val card = 20.dp
    val pad = 16.dp
    val padSm = 10.dp
}

private val LightColors = lightColorScheme(
    primary = JagoDark,
    onPrimary = Ink,
    secondary = Jago,
    background = Bg,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = PillBg,
    onSurfaceVariant = InkSoft,
    error = Expense
)

@Composable
fun MyduitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
