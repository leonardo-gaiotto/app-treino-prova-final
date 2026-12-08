package com.leonardo.apptreino.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.leonardo.apptreino.R
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.CheckButton
import com.leonardo.apptreino.ui.components.ConfirmDialog
import com.leonardo.apptreino.ui.components.LetterBadge
import com.leonardo.apptreino.ui.components.LocalUserMessenger
import com.leonardo.apptreino.ui.components.Overline
import com.leonardo.apptreino.ui.components.PlayBadge
import com.leonardo.apptreino.ui.components.PrimaryButton
import com.leonardo.apptreino.ui.components.ProgressTrack
import com.leonardo.apptreino.ui.components.SecondaryButton
import com.leonardo.apptreino.ui.components.SectionHeader
import com.leonardo.apptreino.ui.components.TestTags
import com.leonardo.apptreino.ui.components.VideoThumbnail
import com.leonardo.apptreino.ui.components.YouTube
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Shapes
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing

/**
 * Aba "Hoje": treino do dia selecionado, progresso, exercícios e cardio.
 * A lista é uma [LazyColumn]: só os itens visíveis são compostos.
 */
@Composable
fun TodayTab(
    state: TodayUiState,
    onBackToToday: () -> Unit,
    onRestartDay: () -> Unit,
    onOpenWeek: () -> Unit,
    onOpenExercise: (ExerciseItem) -> Unit,
    onToggleExercise: (ExerciseItem) -> Unit,
    onToggleCardio: (CardioItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val res = LocalResources.current
    val messenger = LocalUserMessenger.current
    var confirmRestart by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.TODAY_LIST),
        contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, top = Spacing.xl, bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "header") {
            TodayHeader(state = state, onBackToToday = onBackToToday)
        }

        when (state) {
            is TodayUiState.Rest -> item(key = "rest") { RestDayCard(onOpenWeek = onOpenWeek) }
            is TodayUiState.Training -> {
                item(key = "workout") {
                    WorkoutSummaryCard(state = state, onRestart = { confirmRestart = true })
                }
                item(key = "exercises_header") {
                    SectionHeader(
                        title = stringResource(R.string.today_exercises_header),
                        modifier = Modifier
                            .padding(top = Spacing.md)
                            .semantics { heading() },
                    )
                }
                items(state.exercises, key = { "exercise_${it.exercise.id}" }) { item ->
                    ExerciseCard(
                        item = item,
                        onClick = { onOpenExercise(item) },
                        onToggle = { onToggleExercise(item) },
                        modifier = Modifier.animateItem(),
                    )
                }
                if (state.cardio.isNotEmpty()) {
                    item(key = "cardio_header") {
                        SectionHeader(
                            title = stringResource(R.string.today_cardio_header),
                            modifier = Modifier
                                .padding(top = Spacing.md)
                                .semantics { heading() },
                        )
                    }
                    items(state.cardio, key = { "cardio_${it.cardio.id}" }) { item ->
                        CardioCard(item = item, onToggle = { onToggleCardio(item) }, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }

    if (confirmRestart) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_reset_day_title),
            message = stringResource(R.string.dialog_reset_day_message),
            confirmLabel = stringResource(R.string.action_restart),
            onConfirm = {
                confirmRestart = false
                onRestartDay()
                messenger.show(res.getString(R.string.message_workout_restarted))
            },
            onDismiss = { confirmRestart = false },
        )
    }
}

@Composable
private fun TodayHeader(state: TodayUiState, onBackToToday: () -> Unit) {
    val res = LocalResources.current
    Column(Modifier.fillMaxWidth()) {
        Overline(Formatters.fullDate(res, state.date))
        Spacer(Modifier.size(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (state.isToday) {
                    stringResource(R.string.today_title_today)
                } else {
                    stringResource(R.string.today_title_other_day, Formatters.dayNameFull(res, state.date.dayOfWeek))
                },
                style = MaterialTheme.typography.displaySmall,
                color = AppTheme.colors.textPrimary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            if (!state.isToday) {
                TextButton(onClick = onBackToToday) {
                    Text(stringResource(R.string.today_back_to_today), color = AppTheme.colors.accent)
                }
            }
        }
    }
}

@Composable
private fun WorkoutSummaryCard(state: TodayUiState.Training, onRestart: () -> Unit) {
    val res = LocalResources.current
    val progress = state.progress
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterBadge(letter = state.letter)
            Spacer(Modifier.width(Spacing.lg))
            Column(Modifier.weight(1f)) {
                Text(
                    text = Formatters.workoutTitle(res, state.letter),
                    style = MaterialTheme.typography.titleLarge,
                    color = AppTheme.colors.textPrimary,
                )
                Text(
                    text = state.workout.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Formatters.workoutMeta(res, state.workout),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.size(Spacing.lg))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = pluralStringResource(R.plurals.today_progress_count, progress.totalItems, progress.doneItems, progress.totalItems),
                style = MaterialTheme.typography.titleSmall,
                color = AppTheme.colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.today_progress_percent, progress.percent),
                style = MaterialTheme.typography.titleSmall,
                color = AppTheme.colors.accent,
            )
        }
        Spacer(Modifier.size(Spacing.sm))
        ProgressTrack(progress = progress.percent / 100f)
        Spacer(Modifier.size(Spacing.md))
        val remaining = progress.totalItems - progress.doneItems
        Text(
            text = when {
                progress.isComplete -> stringResource(R.string.today_progress_completed)
                !progress.isStarted -> stringResource(R.string.today_progress_not_started)
                else -> pluralStringResource(R.plurals.today_progress_remaining, remaining, remaining)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = AppTheme.colors.textSecondary,
        )
        if (progress.isStarted) {
            Spacer(Modifier.size(Spacing.md))
            SecondaryButton(
                text = stringResource(R.string.today_reset_workout),
                onClick = onRestart,
                iconRes = R.drawable.ic_restart,
            )
        }
    }
}

@Composable
private fun ExerciseCard(item: ExerciseItem, onClick: () -> Unit, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val res = LocalResources.current
    val name = item.catalog.name
    AppCard(
        modifier = modifier.fillMaxWidth(),
        highlighted = item.isDone,
        onClick = onClick,
        contentPadding = PaddingValues(Spacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(Sizes.thumbnailCardWidth, Sizes.thumbnailCardHeight)
                    .clip(Shapes.medium),
            ) {
                VideoThumbnail(
                    videoId = item.catalog.youtubeVideoId,
                    size = YouTube.Thumbnail.MEDIUM,
                    contentDescription = stringResource(R.string.cd_video_thumbnail, name),
                    dimmed = item.isDone,
                    modifier = Modifier.fillMaxSize(),
                )
                PlayBadge(Modifier.align(Alignment.Center))
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.xs)
                        .size(Sizes.indexBadge)
                        .clip(CircleShape)
                        .background(AppTheme.colors.accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = Formatters.integer(res, item.number),
                        style = MaterialTheme.typography.labelMedium,
                        color = AppTheme.colors.onAccent,
                    )
                }
            }
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.catalog.target.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = AppTheme.colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Formatters.prescription(res, item.exercise),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val rest = Formatters.duration(res, item.exercise.restSeconds)
                val restDescription = stringResource(R.string.rest_label, rest)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = restDescription },
                ) {
                    Icon(
                        painterResource(R.drawable.ic_timer_small),
                        contentDescription = null,
                        tint = AppTheme.colors.textSecondary,
                        modifier = Modifier.size(Sizes.iconSmall),
                    )
                    Spacer(Modifier.width(Spacing.xs))
                    Text(rest, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary, maxLines = 1)
                }
                if (item.isPartial) {
                    Text(
                        text = pluralStringResource(R.plurals.sets_logged, item.exercise.sets, item.loggedSets, item.exercise.sets),
                        style = MaterialTheme.typography.labelMedium,
                        color = AppTheme.colors.accent,
                    )
                }
            }
            CheckButton(
                checked = item.isDone,
                onCheckedChange = { onToggle() },
                contentDescription = stringResource(if (item.isDone) R.string.cd_mark_not_done else R.string.cd_mark_done, name),
            )
        }
    }
}

@Composable
private fun CardioCard(item: CardioItem, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val res = LocalResources.current
    val name = stringResource(item.cardio.type.labelRes)
    AppCard(modifier = modifier.fillMaxWidth(), highlighted = item.isDone, contentPadding = PaddingValues(Spacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(Sizes.letterBadge)
                    .clip(Shapes.medium)
                    .background(AppTheme.colors.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(item.cardio.type.iconRes), contentDescription = null, tint = AppTheme.colors.accent)
            }
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary)
                Text(
                    Formatters.cardioSummary(res, item.cardio),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary,
                )
                // Observação opcional: só aparece quando o coach escreveu alguma.
                item.cardio.note?.let { note ->
                    Text(note, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
                }
            }
            CheckButton(
                checked = item.isDone,
                onCheckedChange = { onToggle() },
                contentDescription = stringResource(if (item.isDone) R.string.cd_mark_not_done else R.string.cd_mark_done, name),
            )
        }
    }
}

@Composable
private fun RestDayCard(onOpenWeek: () -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(Sizes.letterBadge)
                .clip(CircleShape)
                .background(AppTheme.colors.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_rest), contentDescription = null, tint = AppTheme.colors.accent)
        }
        Spacer(Modifier.size(Spacing.lg))
        Text(stringResource(R.string.rest_day_title), style = MaterialTheme.typography.titleLarge, color = AppTheme.colors.textPrimary)
        Spacer(Modifier.size(Spacing.sm))
        Text(stringResource(R.string.rest_day_message), style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textSecondary)
        Spacer(Modifier.size(Spacing.lg))
        PrimaryButton(
            text = stringResource(R.string.rest_day_action),
            onClick = onOpenWeek,
            iconRes = R.drawable.ic_calendar,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
