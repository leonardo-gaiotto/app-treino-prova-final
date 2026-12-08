package com.leonardo.apptreino.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import com.leonardo.apptreino.R
import com.leonardo.apptreino.data.model.CardioType
import com.leonardo.apptreino.data.model.Intensity
import com.leonardo.apptreino.domain.CardioField
import com.leonardo.apptreino.domain.CardioInput
import com.leonardo.apptreino.domain.PrescriptionField
import com.leonardo.apptreino.domain.PrescriptionInput
import com.leonardo.apptreino.ui.components.AppTextField
import com.leonardo.apptreino.ui.components.ChoiceChip
import com.leonardo.apptreino.ui.components.PrimaryButton
import com.leonardo.apptreino.ui.components.TileSpacing
import com.leonardo.apptreino.ui.format.decimalOnly
import com.leonardo.apptreino.ui.format.digitsOnly
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Spacing

private const val MAX_INT_DIGITS = 3
private const val MAX_DECIMAL_CHARS = 5
private const val MAX_NOTE = 120

/** Folha inferior com a prescrição de um exercício (séries, repetições/tempo, carga, descanso). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrescriptionSheet(
    sheet: EditorSheet.Prescription,
    onChange: ((PrescriptionInput) -> PrescriptionInput) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val input = sheet.input
    val errors = sheet.errors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberExpandedSheetState(),
        containerColor = AppTheme.colors.surfaceVariant,
    ) {
        SheetColumn {
            Text(sheet.catalog.name, style = MaterialTheme.typography.titleLarge, color = AppTheme.colors.textPrimary)
            Text(sheet.catalog.target, style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)

            Row(horizontalArrangement = TileSpacing) {
                AppTextField(
                    value = input.sets,
                    onValueChange = { text -> onChange { it.copy(sets = text.digitsOnly(2)) } },
                    label = stringResource(R.string.field_sets),
                    keyboardType = KeyboardType.Number,
                    errorRes = errors[PrescriptionField.SETS],
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = input.rest,
                    onValueChange = { text -> onChange { it.copy(rest = text.digitsOnly(MAX_INT_DIGITS)) } },
                    label = stringResource(R.string.field_rest),
                    suffix = stringResource(R.string.unit_seconds),
                    keyboardType = KeyboardType.Number,
                    errorRes = errors[PrescriptionField.REST],
                    modifier = Modifier.weight(1f),
                )
            }

            // Isométrico (prancha...) usa tempo por série; os outros, faixa de repetições.
            if (input.isIsometric) {
                AppTextField(
                    value = input.seconds,
                    onValueChange = { text -> onChange { it.copy(seconds = text.digitsOnly(MAX_INT_DIGITS)) } },
                    label = stringResource(R.string.field_seconds),
                    suffix = stringResource(R.string.unit_seconds),
                    keyboardType = KeyboardType.Number,
                    errorRes = errors[PrescriptionField.SECONDS],
                )
            } else {
                Row(horizontalArrangement = TileSpacing) {
                    AppTextField(
                        value = input.repsMin,
                        onValueChange = { text -> onChange { it.copy(repsMin = text.digitsOnly(MAX_INT_DIGITS)) } },
                        label = stringResource(R.string.field_reps_min),
                        keyboardType = KeyboardType.Number,
                        errorRes = errors[PrescriptionField.REPS_MIN],
                        modifier = Modifier.weight(1f),
                    )
                    AppTextField(
                        value = input.repsMax,
                        onValueChange = { text -> onChange { it.copy(repsMax = text.digitsOnly(MAX_INT_DIGITS)) } },
                        label = stringResource(R.string.field_reps_max),
                        keyboardType = KeyboardType.Number,
                        errorRes = errors[PrescriptionField.REPS_MAX],
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SwitchRow(
                label = stringResource(R.string.field_body_weight),
                checked = input.isBodyWeight,
                onCheckedChange = { checked -> onChange { it.copy(isBodyWeight = checked) } },
            )
            if (!input.isBodyWeight) {
                AppTextField(
                    value = input.load,
                    onValueChange = { text -> onChange { it.copy(load = text.decimalOnly(MAX_DECIMAL_CHARS)) } },
                    label = stringResource(R.string.field_load),
                    suffix = stringResource(R.string.unit_kg),
                    keyboardType = KeyboardType.Decimal,
                    errorRes = errors[PrescriptionField.LOAD],
                )
                SwitchRow(
                    label = stringResource(R.string.field_per_side),
                    checked = input.isPerSide,
                    onCheckedChange = { checked -> onChange { it.copy(isPerSide = checked) } },
                )
            }

            AppTextField(
                value = input.note,
                onValueChange = { text -> onChange { it.copy(note = text.take(MAX_NOTE)) } },
                label = stringResource(R.string.field_coach_note_optional),
                singleLine = false,
                minLines = 2,
            )

            PrimaryButton(
                text = stringResource(if (sheet.editingId == null) R.string.action_add_to_workout else R.string.action_update),
                onClick = onConfirm,
                iconRes = R.drawable.ic_check,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Folha inferior do cardio: tipo, duração, intensidade e observação. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CardioSheet(
    sheet: EditorSheet.CardioForm,
    onChange: ((CardioInput) -> CardioInput) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val input = sheet.input
    val errors = sheet.errors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberExpandedSheetState(),
        containerColor = AppTheme.colors.surfaceVariant,
    ) {
        SheetColumn {
            Text(stringResource(R.string.cardio_sheet_title), style = MaterialTheme.typography.titleLarge, color = AppTheme.colors.textPrimary)

            FieldLabel(stringResource(R.string.field_cardio_type))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                CardioType.entries.forEach { type ->
                    ChoiceChip(
                        label = stringResource(type.labelRes),
                        selected = input.type == type,
                        onClick = { onChange { it.copy(type = type) } },
                    )
                }
            }
            FieldError(errors[CardioField.TYPE])

            AppTextField(
                value = input.duration,
                onValueChange = { text -> onChange { it.copy(duration = text.digitsOnly(MAX_INT_DIGITS)) } },
                label = stringResource(R.string.field_duration),
                suffix = stringResource(R.string.unit_minutes),
                keyboardType = KeyboardType.Number,
                errorRes = errors[CardioField.DURATION],
            )

            FieldLabel(stringResource(R.string.field_intensity))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Intensity.entries.forEach { intensity ->
                    ChoiceChip(
                        label = stringResource(intensity.labelRes),
                        selected = input.intensity == intensity,
                        onClick = { onChange { it.copy(intensity = intensity) } },
                    )
                }
            }
            FieldError(errors[CardioField.INTENSITY])

            AppTextField(
                value = input.note,
                onValueChange = { text -> onChange { it.copy(note = text.take(MAX_NOTE)) } },
                label = stringResource(R.string.field_coach_note_optional),
                singleLine = false,
                minLines = 2,
            )

            PrimaryButton(
                text = stringResource(if (sheet.editingId == null) R.string.action_add_to_workout else R.string.action_update),
                onClick = onConfirm,
                iconRes = R.drawable.ic_check,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** A folha abre direto expandida (sem a posição "meio aberta"), pois tem formulário. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberExpandedSheetState(): SheetState =
    rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))

@Composable
private fun SheetColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        content()
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary)
}

/** Mensagem de erro opcional abaixo de um grupo de chips. */
@Composable
private fun FieldError(messageRes: Int?) {
    messageRes?.let {
        Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.error)
    }
}

/** Linha com texto e interruptor; a linha inteira é clicável. */
@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = AppTheme.colors.accentContainer,
                checkedThumbColor = AppTheme.colors.onAccent,
            ),
        )
    }
}
