package com.leonardo.apptreino.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.ResultEffect
import com.leonardo.apptreino.R
import com.leonardo.apptreino.data.model.Cardio
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.PrescribedExercise
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.AppSnackbarHost
import com.leonardo.apptreino.ui.components.AppTextField
import com.leonardo.apptreino.ui.components.AppTopBar
import com.leonardo.apptreino.ui.components.ChoiceChip
import com.leonardo.apptreino.ui.components.ConfirmDialog
import com.leonardo.apptreino.ui.components.LocalUserMessenger
import com.leonardo.apptreino.ui.components.NotFoundScreen
import com.leonardo.apptreino.ui.components.PrimaryButton
import com.leonardo.apptreino.ui.components.SecondaryButton
import com.leonardo.apptreino.ui.components.SectionHeader
import com.leonardo.apptreino.ui.components.TestTags
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.navigation.CatalogPick
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing
import java.time.DayOfWeek

/**
 * Editor de treino (criar ou editar), no modo Coach: nome, dias da semana, exercícios
 * (com ordem e prescrição) e cardio. Ao salvar, o treino aparece na hora no app do aluno.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutEditorScreen(
    viewModel: WorkoutEditorViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onAddExercise: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState ?: return NotFoundScreen(onBack = onBack)

    val messenger = LocalUserMessenger.current
    val res = LocalResources.current
    var askDiscard by rememberSaveable { mutableStateOf(false) }

    // O catálogo devolve o exercício escolhido por aqui (Navigation 3 · ResultEventBus).
    ResultEffect<CatalogPick> { pick -> viewModel.onExercisePicked(pick.catalogId) }

    val requestBack = { if (state.hasChanges) askDiscard = true else onBack() }
    BackHandler(enabled = state.hasChanges, onBack = { askDiscard = true })

    val draft = state.draft
    val save = {
        if (viewModel.save()) {
            messenger.show(res.getString(R.string.message_workout_saved))
            onSaved()
        }
    }

    Scaffold(
        containerColor = AppTheme.colors.background,
        snackbarHost = { AppSnackbarHost() },
        topBar = {
            AppTopBar(
                title = stringResource(if (state.isNew) R.string.editor_title_new else R.string.editor_title_edit),
                subtitle = stringResource(R.string.editor_student, state.studentName),
                onBack = requestBack,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .testTag(TestTags.EDITOR_LIST),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, top = Spacing.sm, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item(key = "name") {
                AppTextField(
                    value = draft.name,
                    onValueChange = viewModel::setName,
                    label = stringResource(R.string.field_workout_name),
                    supportingText = stringResource(R.string.field_workout_name_helper),
                )
            }

            // ---------------------------------------------------- Dias
            item(key = "days") {
                Column {
                    SectionHeader(
                        title = stringResource(R.string.editor_days_title),
                        subtitle = stringResource(R.string.editor_days_helper),
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.size(Spacing.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        DayOfWeek.entries.forEach { day ->
                            val takenBy = state.takenDays[day]
                            val dayName = Formatters.dayAbbr(res, day)
                            ChoiceChip(
                                label = if (takenBy != null) stringResource(R.string.editor_day_taken, dayName, takenBy.toString()) else dayName,
                                selected = day in draft.days,
                                enabled = takenBy == null,
                                onClick = { viewModel.toggleDay(day) },
                            )
                        }
                    }
                }
            }

            // ---------------------------------------------------- Exercícios
            item(key = "exercises_header") {
                SectionHeader(
                    title = stringResource(R.string.editor_exercises_title),
                    subtitle = stringResource(R.string.editor_exercises_helper),
                    trailing = { SecondaryButton(text = stringResource(R.string.action_add), onClick = onAddExercise, iconRes = R.drawable.ic_add) },
                    modifier = Modifier
                        .padding(top = Spacing.sm)
                        .semantics { heading() },
                )
            }
            if (draft.exercises.isEmpty()) {
                item(key = "exercises_empty") { EmptyLine(stringResource(R.string.editor_exercises_empty)) }
            }
            itemsIndexed(draft.exercises, key = { _, exercise -> exercise.id }) { index, exercise ->
                ExerciseRow(
                    number = index + 1,
                    exercise = exercise,
                    catalog = state.catalog[exercise.catalogId],
                    canMoveUp = index > 0,
                    canMoveDown = index < draft.exercises.lastIndex,
                    onClick = { viewModel.editExercise(exercise.id) },
                    onMoveUp = { viewModel.moveExercise(exercise.id, -1) },
                    onMoveDown = { viewModel.moveExercise(exercise.id, +1) },
                    onRemove = { viewModel.removeExercise(exercise.id) },
                    modifier = Modifier.animateItem(),
                )
            }

            // ---------------------------------------------------- Cardio
            item(key = "cardio_header") {
                SectionHeader(
                    title = stringResource(R.string.editor_cardio_title),
                    trailing = { SecondaryButton(text = stringResource(R.string.action_add), onClick = viewModel::addCardio, iconRes = R.drawable.ic_add) },
                    modifier = Modifier
                        .padding(top = Spacing.sm)
                        .semantics { heading() },
                )
            }
            if (draft.cardio.isEmpty()) {
                item(key = "cardio_empty") { EmptyLine(stringResource(R.string.editor_cardio_empty)) }
            }
            itemsIndexed(draft.cardio, key = { _, cardio -> cardio.id }) { _, cardio ->
                CardioRow(
                    cardio = cardio,
                    onClick = { viewModel.editCardio(cardio.id) },
                    onRemove = { viewModel.removeCardio(cardio.id) },
                    modifier = Modifier.animateItem(),
                )
            }

            // ---------------------------------------------------- Erros e salvar
            if (state.errors.isNotEmpty()) {
                item(key = "errors") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(AppTheme.colors.errorSoft)
                            .padding(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(stringResource(R.string.editor_errors_title), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.error)
                        state.errors.sortedBy { it.ordinal }.forEach { error ->
                            Text("• " + stringResource(error.messageRes), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textPrimary)
                        }
                    }
                }
            }
            item(key = "save") {
                PrimaryButton(
                    text = stringResource(R.string.action_save_workout),
                    onClick = save,
                    iconRes = R.drawable.ic_check,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.sm),
                )
            }
        }
    }

    // Folhas inferiores (prescrição / cardio). O estado delas fica no ViewModel.
    when (val sheet = state.sheet) {
        is EditorSheet.Prescription -> PrescriptionSheet(
            sheet = sheet,
            onChange = viewModel::updatePrescription,
            onConfirm = viewModel::confirmPrescription,
            onDismiss = viewModel::dismissSheet,
        )
        is EditorSheet.CardioForm -> CardioSheet(
            sheet = sheet,
            onChange = viewModel::updateCardio,
            onConfirm = viewModel::confirmCardio,
            onDismiss = viewModel::dismissSheet,
        )
        null -> Unit
    }

    if (askDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_discard_title),
            message = stringResource(R.string.dialog_discard_message),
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

@Composable
private fun EmptyLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = AppTheme.colors.textSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(AppTheme.colors.surface)
            .padding(Spacing.lg),
    )
}

/** Um exercício do treino: número, nome, prescrição e as ações (subir, descer, remover). */
@Composable
private fun ExerciseRow(
    number: Int,
    exercise: PrescribedExercise,
    /** Exercício do catálogo; `null` se o catálogo não tiver mais esse ID. */
    catalog: CatalogExercise?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val res = LocalResources.current
    val name = catalog?.name ?: exercise.catalogId
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(start = Spacing.md, top = Spacing.sm, bottom = Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(Sizes.stepNumber)
                    .clip(CircleShape)
                    .background(AppTheme.colors.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(Formatters.integer(res, number), style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.accent)
            }
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(Formatters.prescription(res, exercise), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
                exercise.coachNote?.let { note ->
                    Text(note, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                Icon(painterResource(R.drawable.ic_arrow_up), contentDescription = stringResource(R.string.cd_move_up, name))
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                Icon(painterResource(R.drawable.ic_arrow_down), contentDescription = stringResource(R.string.cd_move_down, name))
            }
            IconButton(onClick = onRemove) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.cd_remove, name), tint = AppTheme.colors.error)
            }
        }
    }
}

@Composable
private fun CardioRow(cardio: Cardio, onClick: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val res = LocalResources.current
    val name = stringResource(cardio.type.labelRes)
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(start = Spacing.md, top = Spacing.sm, bottom = Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(cardio.type.iconRes), contentDescription = null, tint = AppTheme.colors.accent)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary)
                Text(Formatters.cardioSummary(res, cardio), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
                cardio.note?.let { note ->
                    Text(note, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = onRemove) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.cd_remove, name), tint = AppTheme.colors.error)
            }
        }
    }
}
