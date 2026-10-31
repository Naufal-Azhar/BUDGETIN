package com.myduit.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myduit.app.AppContainer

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

private val DarkColors = darkColorScheme(
    primary = Jago,
    onPrimary = Ink,
    secondary = JagoDark,
    background = Color(0xFF000000),
    onBackground = Color(0xFFECECEC),
    surface = Color(0xFF141416),
    onSurface = Color(0xFFECECEC),
    surfaceVariant = Color(0xFF26262B),
    onSurfaceVariant = Color(0xFFB0AFB6),
    error = Expense
)

@Composable
fun MyduitTheme(container: AppContainer, content: @Composable () -> Unit) {
    val dark by container.dark.collectAsStateWithLifecycle()
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}

/** Preview-only: pakai skema terang tanpa container. */
@Composable
fun MyduitThemePreview(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
