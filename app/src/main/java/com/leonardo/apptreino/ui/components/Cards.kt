package com.leonardo.apptreino.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.AvatarColors
import com.leonardo.apptreino.ui.theme.BrandInk
import com.leonardo.apptreino.ui.theme.Shapes
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing

/**
 * Card padrão do app: superfície escura com borda fina. Quando [highlighted] (ex.: exercício
 * concluído ou dia selecionado), a borda fica verde-limão e mais grossa, com animação.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) colors.accentContainer else colors.outline,
        label = "cardBorder",
    )
    val border = BorderStroke(if (highlighted) Sizes.strokeSelected else Sizes.strokeThin, borderColor)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = Shapes.card, color = colors.surface, border = border) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(modifier = modifier, shape = Shapes.card, color = colors.surface, border = border) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

/** Barra de progresso arredondada, com animação ao mudar o valor (0f a 1f). */
@Composable
fun ProgressTrack(progress: Float, modifier: Modifier = Modifier, height: Dp = Sizes.progressTrack) {
    val animated by animateFloatAsState(targetValue = progress.coerceIn(0f, 1f), label = "progress")
    LinearProgressIndicator(
        progress = { animated },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(Shapes.pill),
        color = AppTheme.colors.accentContainer,
        trackColor = AppTheme.colors.surfaceVariant,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** Bloco com um número grande e uma legenda (ex.: "12 / Treinos concluídos"). */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(Shapes.medium)
            .background(AppTheme.colors.surfaceVariant)
            .heightIn(min = 76.dp)
            .padding(horizontal = Spacing.md, vertical = Spacing.md)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.Top,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = AppTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AppTheme.colors.textSecondary,
            maxLines = 2,
        )
    }
}

/**
 * Linha de [StatTile]s lado a lado. Todos ficam com a altura do maior (quando uma legenda
 * quebra em duas linhas) e os números ficam alinhados no topo.
 */
@Composable
fun StatRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(modifier = modifier.height(IntrinsicSize.Min), horizontalArrangement = TileSpacing, content = content)
}

/** Linha "rótulo ............ valor" (ex.: dados do aluno). */
@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.sm)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = AppTheme.colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = AppTheme.colors.textPrimary,
            textAlign = TextAlign.End,
        )
    }
}

/** Texto pequeno em caixa alta acima de títulos (ex.: "PLANO SEMANAL"). */
@Composable
fun Overline(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = AppTheme.colors.accent,
        modifier = modifier,
    )
}

/** Título de seção, com um elemento opcional à direita (ex.: botão "Adicionar"). */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
            // Subtítulo é opcional: só aparece quando existe.
            subtitle?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
            }
        }
        trailing?.invoke()
    }
}

/** Círculo colorido com as iniciais do aluno. A cor depende da posição dele na lista. */
@Composable
fun Avatar(name: String, colorIndex: Int, modifier: Modifier = Modifier, size: Dp = Sizes.avatarMedium) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(AvatarColors[colorIndex.mod(AvatarColors.size)])
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = Formatters.initials(name),
            style = if (size >= Sizes.avatarLarge) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            color = BrandInk,
        )
    }
}

/** Quadrado verde-limão com a letra do treino (A, B, C...). */
@Composable
fun LetterBadge(letter: Char, modifier: Modifier = Modifier, size: Dp = Sizes.letterBadge, contentDescription: String? = null) {
    Box(
        modifier = modifier
            .size(size)
            .clip(Shapes.medium)
            .background(AppTheme.colors.accentContainer)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier.clearAndSetSemantics {}
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter.toString(),
            style = if (size >= Sizes.letterBadge) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = AppTheme.colors.onAccent,
        )
    }
}

/** Etiqueta arredondada (ex.: grupo muscular, status). */
@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: androidx.compose.ui.graphics.Color = AppTheme.colors.surfaceVariant,
    contentColor: androidx.compose.ui.graphics.Color = AppTheme.colors.textSecondary,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(Shapes.pill)
            .background(containerColor)
            .padding(horizontal = Spacing.md, vertical = Spacing.xs),
    )
}
