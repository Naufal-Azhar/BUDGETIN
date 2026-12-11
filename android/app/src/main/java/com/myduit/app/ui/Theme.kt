package com.myduit.app.ui

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myduit.app.AppContainer

// Premium finance palette.
val AccentYellow = Color(0xFFF1E55B)
val AccentInk = Color(0xFF1C2240)
val ChartBlue = Color(0xFF66A3FF)
val ChartPurple = Color(0xFF9F7AEA)
val ChartOrange = Color(0xFFFFB454)
val ChartTeal = Color(0xFF2DD4BF)
val ChartPink = Color(0xFFF472B6)
val ChartColors = listOf(ChartBlue, ChartPurple, ChartOrange, ChartTeal, ChartPink)

private val IncomeDark = Color(0xFF3DDC97)
private val IncomeLight = Color(0xFF047857)
private val ExpenseDark = Color(0xFFFF7A7A)
private val ExpenseLight = Color(0xFFB91C1C)

private val DarkBg = Color(0xFF0B1220)
private val DarkSurface = Color(0xFF162238)
private val DarkSurfaceSoft = Color(0xFF1C2942)
private val DarkSurfaceElevated = Color(0xFF22314D)
private val DarkText = Color(0xFFF8FAFC)
private val DarkTextSecondary = Color(0xFFA8B3C7)
private val DarkBorder = Color(0xFF243652)

private val LightBg = Color(0xFFF4F7FC)
private val LightSurface = Color(0xFFFFFFFF)
private val LightSurfaceSoft = Color(0xFFEDF2FA)
private val LightSurfaceElevated = Color(0xFFE4EAF5)
private val LightText = Color(0xFF0B1220)
private val LightTextSecondary = Color(0xFF5B667A)
private val LightBorder = Color(0xFFE2E8F2)

val Bg: Color @Composable get() = MaterialTheme.colorScheme.background
val CardSurface: Color @Composable get() = MaterialTheme.colorScheme.surface
val SurfaceSoft: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant
val Ink: Color @Composable get() = MaterialTheme.colorScheme.onBackground
val InkSoft: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
val Line: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
val Accent: Color @Composable get() = MaterialTheme.colorScheme.primary
val OnAccent: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
val Income: Color @Composable get() = MaterialTheme.colorScheme.tertiary
val Expense: Color @Composable get() = MaterialTheme.colorScheme.error

object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

object Radius {
    val card = 24.dp
    val inner = 18.dp
    val input = 16.dp
    val pill = 999.dp
}

val CardShape = RoundedCornerShape(Radius.card)
val InnerShape = RoundedCornerShape(Radius.inner)
val InputShape = RoundedCornerShape(Radius.input)
val PillShape = RoundedCornerShape(Radius.pill)

private val LightColors = lightColorScheme(
    primary = AccentYellow,
    onPrimary = AccentInk,
    primaryContainer = Color(0xFFFFF7C2),
    onPrimaryContainer = Color(0xFF3B3600),
    secondary = Color(0xFF3B82F6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EDFF),
    onSecondaryContainer = Color(0xFF1D4ED8),
    tertiary = IncomeLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD8F5E8),
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceSoft,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceSoft,
    surfaceContainerHighest = LightSurfaceElevated,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = ExpenseLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF7A1218),
    inverseSurface = LightText,
    inverseOnSurface = Color(0xFFF8FAFC)
)

private val DarkColors = darkColorScheme(
    primary = AccentYellow,
    onPrimary = AccentInk,
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = DarkText,
    secondary = ChartBlue,
    onSecondary = Color(0xFF06122A),
    secondaryContainer = Color(0xFF1E2B47),
    onSecondaryContainer = Color(0xFFCFE0FF),
    tertiary = IncomeDark,
    onTertiary = Color(0xFF052E22),
    tertiaryContainer = Color(0xFF113A2E),
    onTertiaryContainer = Color(0xFFB8F5DA),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceSoft,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainer = Color(0xFF10192B),
    surfaceContainerHigh = DarkSurfaceSoft,
    surfaceContainerHighest = DarkSurfaceElevated,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = ExpenseDark,
    onError = Color(0xFF2A0E0E),
    errorContainer = Color(0xFF3A1A1D),
    onErrorContainer = Color(0xFFFFD2D2),
    inverseSurface = DarkText,
    inverseOnSurface = DarkBg
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val ComfortColors = lightColorScheme(
    primary = ComfortTokens.Primary,
    onPrimary = ComfortTokens.OnPrimary,
    primaryContainer = ComfortTokens.PrimaryContainer,
    onPrimaryContainer = ComfortTokens.PrimaryText,
    secondary = ComfortTokens.Primary,
    onSecondary = ComfortTokens.OnPrimary,
    secondaryContainer = ComfortTokens.PrimaryContainer,
    onSecondaryContainer = ComfortTokens.PrimaryText,
    tertiary = ComfortTokens.Income,
    onTertiary = ComfortTokens.OnPrimary,
    background = ComfortTokens.Background,
    onBackground = ComfortTokens.PrimaryText,
    surface = ComfortTokens.Surface,
    onSurface = ComfortTokens.PrimaryText,
    surfaceVariant = ComfortTokens.ProgressTrack,
    onSurfaceVariant = ComfortTokens.SecondaryText,
    outline = ComfortTokens.Border,
    outlineVariant = ComfortTokens.Border,
    error = ComfortTokens.Expense,
    onError = ComfortTokens.OnPrimary
)

private val SoftLightColors = LightColors

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.2).sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.0).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val ElderlyTypography = AppTypography.copy(
    bodyLarge = AppTypography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 30.sp),
    bodyMedium = AppTypography.bodyMedium.copy(fontSize = 18.sp, lineHeight = 28.sp),
    bodySmall = AppTypography.bodySmall.copy(fontSize = 17.sp, lineHeight = 25.sp),
    titleSmall = AppTypography.titleSmall.copy(fontSize = 18.sp, lineHeight = 26.sp),
    labelLarge = AppTypography.labelLarge.copy(fontSize = 18.sp, lineHeight = 24.sp),
    labelMedium = AppTypography.labelMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
    labelSmall = AppTypography.labelSmall.copy(fontSize = 15.sp, lineHeight = 21.sp)
)

@Composable
fun MyduitTheme(container: AppContainer, content: @Composable () -> Unit) {
    val legacyDark by container.dark.collectAsStateWithLifecycle()
    val mode by container.settings.themeMode.collectAsStateWithLifecycle(initialValue = null)
    val legacyChoice by container.settings.hasLegacyThemeChoice.collectAsStateWithLifecycle(initialValue = false)
    val elderly by container.settings.elderMode.collectAsStateWithLifecycle(initialValue = false)
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    // Instalasi baru = Comfort; pengguna lama tanpa pilihan baru tetap memakai tema lamanya.
    val resolved = when {
        mode != null -> runCatching { ThemeMode.valueOf(mode!!) }.getOrDefault(ThemeMode.COMFORT)
        legacyChoice -> if (legacyDark) ThemeMode.SOFT_DARK else ThemeMode.SOFT_LIGHT
        else -> ThemeMode.COMFORT
    }
    val dark = when (resolved) {
        ThemeMode.COMFORT, ThemeMode.SOFT_LIGHT -> false
        ThemeMode.SOFT_DARK -> true
        // Palet original mengikuti sistem, seperti perilaku lama saat pengguna belum memilih tema.
        ThemeMode.ORIGINAL, ThemeMode.SYSTEM -> systemDark
    }
    val colors = when (resolved) {
        ThemeMode.COMFORT -> ComfortColors
        ThemeMode.SOFT_DARK -> DarkColors
        else -> if (dark) DarkColors else LightColors
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = colors,
        typography = if (elderly) ElderlyTypography else AppTypography,
        shapes = AppShapes,
    ) {
        CompositionLocalProvider(
            LocalMinimumInteractiveComponentSize provides if (elderly) ElderlyTokens.touchTarget else 48.dp,
            content = content
        )
    }
}

/** Preview-only: dark palette without a container. */
@Composable
fun MyduitThemePreview(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
