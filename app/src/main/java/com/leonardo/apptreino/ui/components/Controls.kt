package com.leonardo.apptreino.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leonardo.apptreino.R
import com.leonardo.apptreino.domain.Comparison
import com.leonardo.apptreino.domain.Trend
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Shapes
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------- Botões

/** Botão principal (verde-limão), usado nas ações mais importantes da tela. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        enabled = enabled,
        shape = Shapes.pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = AppTheme.colors.accentContainer,
            contentColor = AppTheme.colors.onAccent,
        ),
    ) {
        iconRes?.let {
            Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(Sizes.iconMedium))
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Botão secundário (contorno), para ações alternativas. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    contentColor: Color = AppTheme.colors.textPrimary,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = Shapes.pill,
        border = BorderStroke(Sizes.strokeThin, AppTheme.colors.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
    ) {
        iconRes?.let {
            Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(Sizes.iconSmall))
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Botão redondo de "feito" (check). Marcado: círculo verde-limão. Ao tocar, dá um pequeno
 * "pulo" para confirmar a ação. É acessível como caixa de seleção (Role.Checkbox).
 */
@Composable
fun CheckButton(checked: Boolean, onCheckedChange: (Boolean) -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val background by animateColorAsState(if (checked) colors.accentContainer else Color.Transparent, label = "checkBg")
    val iconColor by animateColorAsState(if (checked) colors.onAccent else colors.textSecondary, label = "checkIcon")
    Box(
        modifier = modifier
            .size(Sizes.touchTarget)
            .toggleable(value = checked, role = Role.Checkbox) { newValue ->
                scope.launch {
                    scale.snapTo(PRESSED_SCALE)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                }
                onCheckedChange(newValue)
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .scale(scale.value)
                .size(Sizes.checkButton)
                .clip(CircleShape)
                .background(background)
                .border(Sizes.strokeThin, if (checked) Color.Transparent else colors.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(Sizes.iconMedium),
            )
        }
    }
}

private const val PRESSED_SCALE = 0.8f

/** Controle "− valor +" usado para ajustar repetições e carga de cada série. */
@Composable
fun Stepper(
    value: String,
    unit: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseDescription: String,
    increaseDescription: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(Shapes.medium)
            .background(AppTheme.colors.surfaceVariant),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onDecrease) {
            Icon(painterResource(R.drawable.ic_remove), contentDescription = decreaseDescription, tint = AppTheme.colors.textPrimary)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = AppTheme.colors.textPrimary,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Text(text = unit, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary, maxLines = 1)
        }
        IconButton(onClick = onIncrease) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = increaseDescription, tint = AppTheme.colors.textPrimary)
        }
    }
}

/** Chip de escolha (dias da semana, grupos musculares, objetivo...). */
@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(label, maxLines = 1) },
        modifier = modifier,
        shape = Shapes.pill,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surface,
            labelColor = colors.textPrimary,
            selectedContainerColor = colors.accentContainer,
            selectedLabelColor = colors.onAccent,
            disabledContainerColor = colors.surfaceVariant,
            disabledLabelColor = colors.textSecondary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = colors.outline,
            selectedBorderColor = colors.accentContainer,
            disabledBorderColor = colors.outline,
        ),
    )
}

// ---------------------------------------------------------------------- Campos de texto

/** Campo de busca com ícone de lupa e botão para limpar. */
@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, maxLines = 1) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.cd_clear_search))
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = Shapes.pill,
        colors = appTextFieldColors(),
    )
}

/**
 * Campo de formulário com mensagem de erro opcional.
 * @param errorRes mensagem de `strings.xml`, ou `null` quando o campo está válido.
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    errorRes: Int? = null,
    supportingText: String? = null,
    suffix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    minLines: Int = 1,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        isError = errorRes != null,
        supportingText = when {
            errorRes != null -> {
                { Text(stringResource(errorRes)) }
            }
            supportingText != null -> {
                { Text(supportingText) }
            }
            else -> null
        },
        suffix = suffix?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        shape = Shapes.medium,
        colors = appTextFieldColors(),
    )
}

@Composable
private fun appTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AppTheme.colors.accent,
    unfocusedBorderColor = AppTheme.colors.outline,
    focusedLabelColor = AppTheme.colors.accent,
    cursorColor = AppTheme.colors.accent,
    focusedContainerColor = AppTheme.colors.surface,
    unfocusedContainerColor = AppTheme.colors.surface,
    disabledContainerColor = AppTheme.colors.surfaceVariant,
)

// ---------------------------------------------------------------------- Barra superior e diálogos

/** Barra superior das telas internas, com botão de voltar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    TopAppBar(
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.cd_back))
            }
        },
        modifier = modifier,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = AppTheme.colors.background,
            scrolledContainerColor = AppTheme.colors.surface,
            titleContentColor = AppTheme.colors.textPrimary,
            navigationIconContentColor = AppTheme.colors.textPrimary,
        ),
    )
}

/** Diálogo de confirmação (ex.: excluir treino, reiniciar o dia). */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = stringResource(R.string.action_cancel),
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) AppTheme.colors.error else AppTheme.colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissLabel, color = AppTheme.colors.textSecondary) }
        },
        containerColor = AppTheme.colors.surfaceVariant,
        titleContentColor = AppTheme.colors.textPrimary,
        textContentColor = AppTheme.colors.textSecondary,
    )
}

// ---------------------------------------------------------------------- Indicadores

/** Texto com ícone de tendência: verde-limão (subiu), laranja (caiu) ou neutro. */
@Composable
fun TrendLabel(text: String, trend: Trend, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val (color, icon) = when (trend) {
        Trend.UP -> colors.accent to R.drawable.ic_trending_up
        Trend.DOWN -> colors.warning to R.drawable.ic_trending_down
        Trend.STABLE -> colors.textSecondary to R.drawable.ic_trending_flat
    }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(Sizes.iconSmall))
        Spacer(Modifier.width(Spacing.xs))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
    }
}

/** Selo "acima / no alvo / abaixo" do que o coach pediu. */
@Composable
fun ComparisonChip(text: String, comparison: Comparison, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val (content, container) = when (comparison) {
        Comparison.ABOVE -> colors.accent to colors.accentSoft
        Comparison.BELOW -> colors.warning to colors.warningSoft
        Comparison.ON_TARGET -> colors.textSecondary to colors.surfaceVariant
    }
    Pill(text = text, containerColor = container, contentColor = content, modifier = modifier.widthIn(min = 0.dp))
}

/** Linha horizontal discreta entre itens. */
@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(Sizes.strokeThin)
            .background(AppTheme.colors.outline),
    )
}

/** Espaçamento vertical padrão entre blocos. */
@Composable
fun VerticalSpace(height: androidx.compose.ui.unit.Dp) {
    Spacer(Modifier.height(height))
}

/** Distribui itens lado a lado com o mesmo espaçamento. */
val TileSpacing: Arrangement.Horizontal = Arrangement.spacedBy(Spacing.sm)

/** Usado nas listas: padding interno padrão das telas. */
fun Modifier.screenPadding(): Modifier = this.padding(horizontal = Spacing.screen)
