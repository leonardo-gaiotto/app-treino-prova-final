package com.leonardo.apptreino.ui.studentform

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leonardo.apptreino.R
import com.leonardo.apptreino.data.model.Goal
import com.leonardo.apptreino.domain.StudentField
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.AppSnackbarHost
import com.leonardo.apptreino.ui.components.AppTextField
import com.leonardo.apptreino.ui.components.AppTopBar
import com.leonardo.apptreino.ui.components.ChoiceChip
import com.leonardo.apptreino.ui.components.ConfirmDialog
import com.leonardo.apptreino.ui.components.InfoRow
import com.leonardo.apptreino.ui.components.LocalUserMessenger
import com.leonardo.apptreino.ui.components.PrimaryButton
import com.leonardo.apptreino.ui.components.TileSpacing
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.format.decimalOnly
import com.leonardo.apptreino.ui.format.digitsOnly
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Spacing

/** Tamanhos máximos dos campos (evitam textos absurdos). */
private const val MAX_NAME = 60
private const val MAX_NOTES = 300
private const val MAX_INT_DIGITS = 3
private const val MAX_DECIMAL_CHARS = 5

/** Cadastro de aluno (modo Coach). Os erros aparecem campo a campo depois de tocar em Cadastrar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentFormScreen(viewModel: StudentFormViewModel, onBack: () -> Unit, onSaved: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messenger = LocalUserMessenger.current
    val res = LocalResources.current
    var askDiscard by rememberSaveable { mutableStateOf(false) }

    // Voltar com dados digitados pergunta antes de descartar.
    val requestBack = { if (state.hasChanges) askDiscard = true else onBack() }
    BackHandler(enabled = state.hasChanges, onBack = { askDiscard = true })

    val errors = state.errors
    val input = state.input

    Scaffold(
        containerColor = AppTheme.colors.background,
        snackbarHost = { AppSnackbarHost() },
        topBar = { AppTopBar(title = stringResource(R.string.student_form_title), onBack = requestBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                stringResource(R.string.student_form_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = AppTheme.colors.textSecondary,
            )
            AppTextField(
                value = input.name,
                onValueChange = { text -> viewModel.update { it.copy(name = text.take(MAX_NAME)) } },
                label = stringResource(R.string.field_name),
                errorRes = errors[StudentField.NAME],
            )

            Text(stringResource(R.string.field_goal), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Goal.entries.forEach { goal ->
                    ChoiceChip(
                        label = stringResource(goal.labelRes),
                        selected = input.goal == goal,
                        onClick = { viewModel.update { it.copy(goal = goal) } },
                    )
                }
            }
            errors[StudentField.GOAL]?.let { error ->
                Text(stringResource(error), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.error)
            }

            Row(horizontalArrangement = TileSpacing) {
                AppTextField(
                    value = input.age,
                    onValueChange = { text -> viewModel.update { it.copy(age = text.digitsOnly(MAX_INT_DIGITS)) } },
                    label = stringResource(R.string.field_age),
                    suffix = stringResource(R.string.unit_years),
                    keyboardType = KeyboardType.Number,
                    errorRes = errors[StudentField.AGE],
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = input.weight,
                    onValueChange = { text -> viewModel.update { it.copy(weight = text.decimalOnly(MAX_DECIMAL_CHARS)) } },
                    label = stringResource(R.string.field_weight),
                    suffix = stringResource(R.string.unit_kg),
                    keyboardType = KeyboardType.Decimal,
                    errorRes = errors[StudentField.WEIGHT],
                    modifier = Modifier.weight(1f),
                )
            }
            AppTextField(
                value = input.height,
                onValueChange = { text -> viewModel.update { it.copy(height = text.digitsOnly(MAX_INT_DIGITS)) } },
                label = stringResource(R.string.field_height),
                suffix = stringResource(R.string.unit_cm),
                keyboardType = KeyboardType.Number,
                errorRes = errors[StudentField.HEIGHT],
            )

            // IMC: valor opcional, só aparece quando peso e altura são válidos.
            state.bmi?.let { bmi ->
                AppCard(Modifier.fillMaxWidth()) {
                    InfoRow(label = stringResource(R.string.field_bmi), value = Formatters.decimal(res, bmi))
                }
            }

            AppTextField(
                value = input.notes,
                onValueChange = { text -> viewModel.update { it.copy(notes = text.take(MAX_NOTES)) } },
                label = stringResource(R.string.field_notes_optional),
                singleLine = false,
                minLines = 3,
            )

            PrimaryButton(
                text = stringResource(R.string.action_save_student),
                iconRes = R.drawable.ic_check,
                onClick = {
                    viewModel.save()?.let { student ->
                        messenger.show(res.getString(R.string.message_student_saved, student.name))
                        onSaved()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.sm),
            )
        }
    }

    if (askDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_discard_title),
            message = stringResource(R.string.dialog_discard_student_message),
            confirmLabel = stringResource(R.string.action_discard),
            dismissLabel = stringResource(R.string.action_keep_editing),
            destructive = true,
            onConfirm = {
                askDiscard = false
                onBack()
            },
            onDismiss = { askDiscard = false },
        )
    }
}
