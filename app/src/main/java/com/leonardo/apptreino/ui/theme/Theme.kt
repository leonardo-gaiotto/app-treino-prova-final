package com.leonardo.apptreino.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

/** Acesso às cores do app dentro de qualquer composable: `AppTheme.colors.accent`. */
object AppTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

/**
 * Tema do AppTreino (Material 3).
 *
 * As cores do Material são montadas a partir da nossa paleta fixa. As superfícies "elevadas"
 * usam a MESMA cor dos cards, então nada fica tingido de verde (o Material 3 costuma misturar
 * a cor primária nas superfícies, o que deixava a barra inferior verde-oliva).
 */
@Composable
fun AppTreinoTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkAppColors else LightAppColors
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = AppTypography,
            content = content,
        )
    }
}

private fun AppColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accentContainer,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = accent,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = accentContainer,
        onSecondaryContainer = onAccent,
        tertiary = accent,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textSecondary,
        surfaceTint = surface,
        surfaceDim = background,
        surfaceBright = surfaceVariant,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceVariant,
        surfaceContainerHighest = surfaceVariant,
        inverseSurface = textPrimary,
        inverseOnSurface = background,
        inversePrimary = accent,
        outline = outline,
        outlineVariant = outline,
        error = error,
        onError = background,
        errorContainer = errorSoft,
        onErrorContainer = error,
        scrim = scrimStrong,
    )
}
