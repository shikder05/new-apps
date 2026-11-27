package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class FinanceColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val transfer: Color,
    val navyHero: Color,
    val navyHeroSecondary: Color,
    val cardBorder: Color
)

val LocalFinanceColors = staticCompositionLocalOf {
    FinanceColors(
        income = FinanceIncomeLight,
        expense = FinanceExpenseLight,
        warning = FinanceWarningLight,
        transfer = FinanceTransferLight,
        navyHero = DeepNavy,
        navyHeroSecondary = DeepNavyLighter,
        cardBorder = SoftGrayBorder
    )
}

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = PureWhite,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDark,
    secondary = DeepNavy,
    onSecondary = PureWhite,
    secondaryContainer = SoftGraySurface,
    onSecondaryContainer = DeepNavy,
    tertiary = FinanceTransferLight,
    onTertiary = PureWhite,
    background = SoftGrayBg,
    onBackground = DarkText,
    surface = PureWhite,
    onSurface = DarkText,
    surfaceVariant = SoftGraySurface,
    onSurfaceVariant = MutedSlate,
    outline = SoftGrayBorder,
    error = FinanceExpenseLight,
    onError = PureWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = DeepNavy,
    primaryContainer = EmeraldDark,
    onPrimaryContainer = EmeraldSoft,
    secondary = NavyContainer,
    onSecondary = DarkTextPrimary,
    secondaryContainer = DarkCardElevated,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = FinanceTransferDark,
    onTertiary = DeepNavy,
    background = DarkScaffoldBg,
    onBackground = DarkTextPrimary,
    surface = DarkCardSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = DarkTextMuted,
    outline = NavyBorder,
    error = FinanceExpenseDark,
    onError = DeepNavy
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AmarHisabTheme(
    language: String = "bn",
    darkModeSetting: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val isDark = when (darkModeSetting) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val financeColors = if (isDark) {
        FinanceColors(
            income = FinanceIncomeDark,
            expense = FinanceExpenseDark,
            warning = FinanceWarningDark,
            transfer = FinanceTransferDark,
            navyHero = DeepNavyLighter,
            navyHeroSecondary = NavyContainer,
            cardBorder = NavyBorder
        )
    } else {
        FinanceColors(
            income = FinanceIncomeLight,
            expense = FinanceExpenseLight,
            warning = FinanceWarningLight,
            transfer = FinanceTransferLight,
            navyHero = DeepNavy,
            navyHeroSecondary = DeepNavyLighter,
            cardBorder = SoftGrayBorder
        )
    }

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(language),
            shapes = AppShapes,
            content = content
        )
    }
}
