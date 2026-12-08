package com.leonardo.apptreino.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leonardo.apptreino.ui.theme.AppTheme

/**
 * Gráfico de linha desenhado à mão com Canvas (sem bibliotecas externas).
 * Mostra a evolução de um exercício sessão a sessão: carga, repetições ou tempo.
 *
 * - Modo compacto (padrão): só a linha, usado como "sparkline" nos cards.
 * - [showGrid] = true: linhas de referência com os valores à esquerda.
 */
@Composable
fun LoadChart(
    values: List<Double>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    showGrid: Boolean = false,
    labelFormatter: (Float) -> String = { it.toString() },
) {
    val colors = AppTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = colors.textSecondary, fontSize = 11.sp)

    Canvas(modifier = modifier.semantics { this.contentDescription = contentDescription }) {
        if (values.isEmpty()) return@Canvas
        val points = values.map { it.toFloat() }

        // Faixa de valores, com folga para a linha não encostar nas bordas.
        var min = points.min()
        var max = points.max()
        if (max - min < MIN_RANGE) {
            min -= MIN_RANGE / 2
            max += MIN_RANGE / 2
        }

        val pointRadius = 3.5.dp.toPx()
        val labels = if (showGrid) (0 until GRID_LINES).map { min + (max - min) * it / (GRID_LINES - 1) } else emptyList()
        val measuredLabels = labels.map { textMeasurer.measure(labelFormatter(it), labelStyle) }
        val labelWidth = measuredLabels.maxOfOrNull { it.size.width.toFloat() }?.plus(8.dp.toPx()) ?: 0f
        val labelHalfHeight = measuredLabels.firstOrNull()?.size?.height?.div(2f) ?: 0f

        val left = labelWidth + pointRadius
        val right = size.width - pointRadius * LAST_POINT_SCALE
        val top = pointRadius * LAST_POINT_SCALE + labelHalfHeight
        val bottom = size.height - pointRadius * LAST_POINT_SCALE - labelHalfHeight

        fun x(index: Int) = if (points.size == 1) (left + right) / 2 else left + (right - left) * index / (points.size - 1)
        fun y(value: Float) = top + (1 - (value - min) / (max - min)) * (bottom - top)

        // Grade com os valores de referência
        labels.forEachIndexed { index, value ->
            val lineY = y(value)
            drawLine(colors.outline, Offset(left, lineY), Offset(right, lineY), strokeWidth = 1.dp.toPx())
            val layout = measuredLabels[index]
            drawText(layout, topLeft = Offset(0f, lineY - layout.size.height / 2f))
        }

        // Área preenchida com degradê e a linha
        val line = Path()
        val fill = Path()
        points.forEachIndexed { index, value ->
            if (index == 0) {
                line.moveTo(x(index), y(value))
                fill.moveTo(x(index), bottom)
                fill.lineTo(x(index), y(value))
            } else {
                line.lineTo(x(index), y(value))
                fill.lineTo(x(index), y(value))
            }
        }
        fill.lineTo(x(points.lastIndex), bottom)
        fill.close()
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(colors.accent.copy(alpha = FILL_ALPHA_TOP), colors.accent.copy(alpha = 0f))),
        )
        drawPath(
            path = line,
            color = colors.accent,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Pontos: o último (sessão mais recente) fica destacado
        points.forEachIndexed { index, value ->
            val isLast = index == points.lastIndex
            val center = Offset(x(index), y(value))
            val radius = if (isLast) pointRadius * LAST_POINT_SCALE else pointRadius
            drawCircle(colors.accent, radius, center)
            if (!isLast) drawCircle(colors.surface, radius / 2, center)
        }
    }
}

private const val MIN_RANGE = 2f
private const val GRID_LINES = 3
private const val LAST_POINT_SCALE = 1.6f
private const val FILL_ALPHA_TOP = 0.35f
