package com.leonardo.apptreino.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/*
 * Paleta do AppTreino: tema escuro (padrão) com destaque verde-limão e um tema claro
 * alternativo. As cores são FIXAS (sem Dynamic Color), para a identidade visual ser a
 * mesma em qualquer aparelho.
 */

// Marca (iguais nos dois temas)
val BrandLime = Color(0xFFC6FF3D)
val BrandInk = Color(0xFF0B0C0F)

/** Cores dos avatares dos alunos (fundo colorido + iniciais escuras). */
val AvatarColors = listOf(
    Color(0xFFC6FF3D),
    Color(0xFF7DD3FC),
    Color(0xFFFDBA74),
    Color(0xFFC4B5FD),
    Color(0xFFF9A8D4),
)

/** Todas as cores usadas pelas telas. Acessadas com `AppTheme.colors`. */
@Immutable
data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    /** Verde usado em textos e ícones de destaque (mais escuro no tema claro, por contraste). */
    val accent: Color,
    /** Fundo de botões e indicadores de destaque (sempre o verde-limão da marca). */
    val accentContainer: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val error: Color,
    val errorSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val textOnMedia: Color,
    val scrimStrong: Color,
    val scrimLight: Color,
    val isDark: Boolean,
)

val DarkAppColors = AppColors(
    background = Color(0xFF0B0C0F),
    surface = Color(0xFF15171C),
    surfaceVariant = Color(0xFF1E2128),
    outline = Color(0xFF2A2E37),
    textPrimary = Color(0xFFF3F5F8),
    textSecondary = Color(0xFF9BA3B1),
    accent = BrandLime,
    accentContainer = BrandLime,
    onAccent = BrandInk,
    accentSoft = Color(0xFF1D260E),
    error = Color(0xFFFF6B6B),
    errorSoft = Color(0xFF2A1618),
    warning = Color(0xFFFFA24D),
    warningSoft = Color(0xFF2B1E10),
    textOnMedia = Color.White,
    scrimStrong = Color(0xCC0B0C0F),
    scrimLight = Color(0x660B0C0F),
    isDark = true,
)

val LightAppColors = AppColors(
    background = Color(0xFFF4F5F7),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFECEEF2),
    outline = Color(0xFFDADDE3),
    textPrimary = Color(0xFF111318),
    textSecondary = Color(0xFF5B6270),
    accent = Color(0xFF4A7300),
    accentContainer = BrandLime,
    onAccent = BrandInk,
    accentSoft = Color(0xFFEEF8D9),
    error = Color(0xFFD23B3B),
    errorSoft = Color(0xFFFCEBEB),
    warning = Color(0xFFC75F00),
    warningSoft = Color(0xFFFFF1E0),
    textOnMedia = Color.White,
    scrimStrong = Color(0xCC0B0C0F),
    scrimLight = Color(0x660B0C0F),
    isDark = false,
)
