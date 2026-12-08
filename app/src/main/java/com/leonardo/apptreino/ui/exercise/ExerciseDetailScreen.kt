package com.leonardo.apptreino.ui.exercise

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leonardo.apptreino.R
import com.leonardo.apptreino.data.model.Reps
import com.leonardo.apptreino.domain.Comparison
import com.leonardo.apptreino.domain.SetComparator
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.AppSnackbarHost
import com.leonardo.apptreino.ui.components.CheckButton
import com.leonardo.apptreino.ui.components.ComparisonChip
import com.leonardo.apptreino.ui.components.LocalUserMessenger
import com.leonardo.apptreino.ui.components.NotFoundScreen
import com.leonardo.apptreino.ui.components.PlayBadge
import com.leonardo.apptreino.ui.components.SecondaryButton
import com.leonardo.apptreino.ui.components.SectionHeader
import com.leonardo.apptreino.ui.components.StatRow
import com.leonardo.apptreino.ui.components.StatTile
import com.leonardo.apptreino.ui.components.Stepper
import com.leonardo.apptreino.ui.components.TestTags
import com.leonardo.apptreino.ui.components.TileSpacing
import com.leonardo.apptreino.ui.components.VideoThumbnail
import com.leonardo.apptreino.ui.components.YouTube
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Shapes
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing
import kotlin.math.abs

/**
 * Detalhe do exercício (2ª tela da navegação): miniatura grande do vídeo, prescrição do
 * coach, o REGISTRO das séries, passo a passo, erros comuns e a observação do coach.
 */
@Composable
fun ExerciseDetailScreen(viewModel: ExerciseDetailViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // O coach pode ter removido o exercício do treino enquanto a tela estava aberta.
    val state = uiState ?: return NotFoundScreen(onBack = onBack)

    val haptics = LocalHapticFeedback.current
    Scaffold(
        containerColor = AppTheme.colors.background,
        snackbarHost = { AppSnackbarHost() },
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            DoneBar(
                isDone = state.isDone,
                exerciseName = state.catalog.name,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    viewModel.toggleAll()
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag(TestTags.SET_LIST),
            contentPadding = PaddingValues(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item(key = "hero") { Hero(state = state, onBack = onBack) }
            item(key = "prescription") { PrescriptionTiles(state) }
            // Observação do coach: só aparece quando existe (valor opcional).
            state.exercise.coachNote?.let { note ->
                item(key = "note") { CoachNote(note) }
            }
            item(key = "log_header") {
                Column(
                    Modifier
                        .padding(horizontal = Spacing.screen)
                        .padding(top = Spacing.md),
                ) {
                    SectionHeader(
                        title = stringResource(R.string.section_log),
                        trailing = {
                            Text(
                                pluralStringResource(R.plurals.sets_logged_short, state.exercise.sets, state.registeredSets, state.exercise.sets),
                                style = MaterialTheme.typography.labelLarge,
                                color = AppTheme.colors.accent,
                            )
                        },
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.section_log_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.colors.textSecondary,
                    )
                }
            }
            itemsIndexed(state.sets, key = { _, row -> "set_${row.index}" }) { _, row ->
                SetCard(
                    row = row,
                    onChangeReps = { direction -> viewModel.changeReps(row.index, direction) },
                    onChangeLoad = { direction -> viewModel.changeLoad(row.index, direction) },
                    onToggle = { viewModel.toggleSet(row.index) },
                    modifier = Modifier.padding(horizontal = Spacing.screen),
                )
            }
            item(key = "steps") { NumberedSection(stringResource(R.string.section_steps), state.catalog.steps) }
            item(key = "mistakes") { MistakesSection(state.catalog.commonMistakes) }
        }
    }
}

@Composable
private fun Hero(state: ExerciseDetailUiState, onBack: () -> Unit) {
    val context = LocalContext.current
    val messenger = LocalUserMessenger.current
    val res = LocalResources.current
    val name = state.catalog.name
    val openVideo = {
        if (!YouTube.openVideo(context, state.catalog.youtubeVideoId)) {
            messenger.show(res.getString(R.string.error_open_video))
        }
    }
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.heroHeight),
        ) {
            VideoThumbnail(
                videoId = state.catalog.youtubeVideoId,
                size = YouTube.Thumbnail.HD,
                contentDescription = stringResource(R.string.cd_video_thumbnail, name),
                modifier = Modifier.fillMaxSize(),
            )
            // Degradê para o botão voltar ficar legível sobre qualquer imagem.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(AppTheme.colors.scrimLight, Color.Transparent, AppTheme.colors.scrimStrong))),
            )
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(Spacing.sm),
                colors = IconButtonDefaults.iconButtonColors(containerColor = AppTheme.colors.scrimStrong, contentColor = AppTheme.colors.textOnMedia),
            ) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.cd_back))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .clickable(onClickLabel = stringResource(R.string.cd_play_video, name), role = Role.Button, onClick = openVideo),
            ) {
                PlayBadge(size = Sizes.playButtonLarge)
            }
        }
        Column(Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.lg)) {
            Text(
                stringResource(R.string.detail_position, state.position, state.workout.exercises.size, Formatters.workoutTitle(res, state.letter)),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
            )
            Spacer(Modifier.size(Spacing.xs))
            Text(state.catalog.target.uppercase(), style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.accent)
            Text(
                name,
                style = MaterialTheme.typography.headlineSmall,
                color = AppTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.size(Spacing.md))
            SecondaryButton(
                text = stringResource(R.string.action_watch_youtube),
                onClick = openVideo,
                iconRes = R.drawable.ic_play,
            )
        }
    }
}

@Composable
private fun PrescriptionTiles(state: ExerciseDetailUiState) {
    val res = LocalResources.current
    val exercise = state.exercise
    Column(Modifier.padding(horizontal = Spacing.screen), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        StatRow {
            StatTile(Formatters.integer(res, exercise.sets), stringResource(R.string.stat_sets), Modifier.weight(1f))
            StatTile(
                Formatters.reps(res, exercise.reps),
                stringResource(if (exercise.reps is Reps.Duration) R.string.stat_duration else R.string.stat_reps),
                Modifier.weight(1f),
            )
        }
        StatRow {
            StatTile(Formatters.load(res, exercise.load), stringResource(R.string.stat_load), Modifier.weight(1f))
            StatTile(Formatters.duration(res, exercise.restSeconds), stringResource(R.string.stat_rest), Modifier.weight(1f))
        }
    }
}

@Composable
private fun CoachNote(note: String) {
    AppCard(Modifier.padding(horizontal = Spacing.screen).fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_chat_small), contentDescription = null, tint = AppTheme.colors.accent, modifier = Modifier.size(Sizes.iconMedium))
            Spacer(Modifier.width(Spacing.sm))
            Text(stringResource(R.string.section_coach_note), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary)
        }
        Spacer(Modifier.size(Spacing.sm))
        Text(note, style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textSecondary)
    }
}

/** Uma série: o que o coach pediu, os controles − / + e, depois de registrar, os selos. */
@Composable
private fun SetCard(
    row: SetRow,
    onChangeReps: (Int) -> Unit,
    onChangeLoad: (Int) -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val res = LocalResources.current
    val setNumber = row.index + 1
    AppCard(modifier = modifier.fillMaxWidth(), highlighted = row.isRegistered, contentPadding = PaddingValues(Spacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.set_number, setNumber), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary)
                Text(
                    stringResource(R.string.set_coach_target, Formatters.setTarget(res, row.target)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CheckButton(
                checked = row.isRegistered,
                onCheckedChange = { onToggle() },
                contentDescription = stringResource(if (row.isRegistered) R.string.cd_unregister_set else R.string.cd_register_set, setNumber),
            )
        }
        Spacer(Modifier.size(Spacing.sm))
        Row(horizontalArrangement = TileSpacing) {
            Stepper(
                value = if (row.isIsometric) Formatters.duration(res, row.reps) else Formatters.integer(res, row.reps),
                unit = stringResource(if (row.isIsometric) R.string.unit_time else R.string.unit_reps),
                onDecrease = { onChangeReps(-1) },
                onIncrease = { onChangeReps(+1) },
                decreaseDescription = stringResource(R.string.cd_decrease_reps, setNumber),
                increaseDescription = stringResource(R.string.cd_increase_reps, setNumber),
                modifier = Modifier.weight(1f),
            )
            // Carga escondida em exercícios com o peso do corpo.
            if (row.showsLoad) {
                Stepper(
                    value = Formatters.decimal(res, row.loadKg),
                    unit = stringResource(R.string.unit_kg),
                    onDecrease = { onChangeLoad(-1) },
                    onIncrease = { onChangeLoad(+1) },
                    decreaseDescription = stringResource(R.string.cd_decrease_load, setNumber),
                    increaseDescription = stringResource(R.string.cd_increase_load, setNumber),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (row.isRegistered) {
            Spacer(Modifier.size(Spacing.sm))
            ComparisonRow(row)
        }
    }
}

/** Selos "acima / no alvo / abaixo" do previsto, visíveis só depois de registrar. */
@Composable
private fun ComparisonRow(row: SetRow) {
    val res = LocalResources.current
    val repsComparison = SetComparator.reps(row.reps, row.target.reps)
    val repsDelta = abs(SetComparator.repsDelta(row.reps, row.target.reps))
    val repsText = when {
        repsComparison == Comparison.ON_TARGET ->
            stringResource(if (row.isIsometric) R.string.delta_time_on_target else R.string.delta_reps_on_target)
        row.isIsometric -> stringResource(
            if (repsComparison == Comparison.ABOVE) R.string.delta_seconds_up else R.string.delta_seconds_down,
            repsDelta,
        )
        else -> pluralStringResource(
            if (repsComparison == Comparison.ABOVE) R.plurals.delta_reps_up else R.plurals.delta_reps_down,
            repsDelta,
            repsDelta,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        ComparisonChip(repsText, repsComparison)
        if (row.showsLoad) {
            val loadComparison = SetComparator.load(row.loadKg, row.target.load)
            val loadDelta = Formatters.decimal(res, abs(SetComparator.loadDelta(row.loadKg, row.target.load)))
            val loadText = when (loadComparison) {
                Comparison.ABOVE -> stringResource(R.string.delta_load_up, loadDelta)
                Comparison.BELOW -> stringResource(R.string.delta_load_down, loadDelta)
                Comparison.ON_TARGET -> stringResource(R.string.delta_load_on_target)
            }
            ComparisonChip(loadText, loadComparison)
        }
    }
}

@Composable
private fun NumberedSection(title: String, steps: List<String>) {
    val res = LocalResources.current
    Column(Modifier.padding(horizontal = Spacing.screen).padding(top = Spacing.md)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary, modifier = Modifier.semantics { heading() })
        steps.forEachIndexed { index, step ->
            Row(Modifier.padding(top = Spacing.md)) {
                Box(
                    modifier = Modifier
                        .size(Sizes.stepNumber)
                        .clip(CircleShape)
                        .background(AppTheme.colors.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(Formatters.integer(res, index + 1), style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.accent)
                }
                Spacer(Modifier.width(Spacing.md))
                Text(step, style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textPrimary, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MistakesSection(mistakes: List<String>) {
    Column(Modifier.padding(horizontal = Spacing.screen).padding(top = Spacing.md)) {
        Text(
            stringResource(R.string.section_mistakes),
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        mistakes.forEach { mistake ->
            Row(
                modifier = Modifier
                    .padding(top = Spacing.sm)
                    .fillMaxWidth()
                    .clip(Shapes.medium)
                    .background(AppTheme.colors.errorSoft)
                    .padding(Spacing.md),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = null, tint = AppTheme.colors.error, modifier = Modifier.size(Sizes.iconMedium))
                Spacer(Modifier.width(Spacing.sm))
                Text(mistake, style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textPrimary)
            }
        }
    }
}

/** Barra fixa no rodapé: "Concluir exercício" (verde-limão) ou "Feito" (toque desfaz). */
@Composable
private fun DoneBar(isDone: Boolean, exerciseName: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val container by animateColorAsState(if (isDone) colors.surfaceVariant else colors.accentContainer, label = "doneBg")
    val content by animateColorAsState(if (isDone) colors.accent else colors.onAccent, label = "doneFg")
    val description = stringResource(if (isDone) R.string.cd_mark_not_done else R.string.cd_mark_done, exerciseName)
    Surface(color = colors.background) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = Spacing.screen, vertical = Spacing.md)
                .fillMaxWidth()
                .height(56.dp)
                .semantics { this.contentDescription = description },
            shape = Shapes.pill,
            colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        ) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(Sizes.iconMedium))
            Spacer(Modifier.width(Spacing.sm))
            Text(
                stringResource(if (isDone) R.string.action_done else R.string.action_complete_exercise),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
