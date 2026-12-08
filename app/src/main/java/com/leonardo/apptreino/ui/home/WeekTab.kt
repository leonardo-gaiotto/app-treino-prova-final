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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leonardo.apptreino.R
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.Overline
import com.leonardo.apptreino.ui.components.ProgressTrack
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing

/**
 * Aba "Semana": plano semanal com o progresso de cada dia.
 * Tocar em um dia seleciona esse dia e abre a aba "Hoje".
 */
@Composable
fun WeekTab(state: WeekUiState, onDayClick: (WeekDayItem) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, top = Spacing.xl, bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "header") {
            Column {
                Overline(stringResource(R.string.week_overline))
                Spacer(Modifier.size(Spacing.xs))
                Text(
                    stringResource(R.string.week_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = AppTheme.colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.size(Spacing.xs))
                Text(stringResource(R.string.week_subtitle), style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textSecondary)
            }
        }
        item(key = "summary") {
            AppCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.week_summary_title), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                Spacer(Modifier.size(Spacing.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pluralStringResource(R.plurals.week_summary_count, state.plannedWorkouts, state.completedWorkouts, state.plannedWorkouts),
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppTheme.colors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(R.string.today_progress_percent, state.progressPercent),
                        style = MaterialTheme.typography.titleMedium,
                        color = AppTheme.colors.accent,
                    )
                }
                Spacer(Modifier.size(Spacing.md))
                ProgressTrack(progress = state.progressPercent / 100f)
            }
        }
        items(state.days, key = { it.date.toString() }) { day ->
            WeekDayCard(day = day, onClick = { onDayClick(day) })
        }
    }
}

@Composable
private fun WeekDayCard(day: WeekDayItem, onClick: () -> Unit) {
    val res = LocalResources.current
    val colors = AppTheme.colors
    AppCard(modifier = Modifier.fillMaxWidth(), highlighted = day.isSelected, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Coluna do dia: o dia de hoje ganha um círculo verde-limão.
            Column(Modifier.width(Sizes.weekDayColumn), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Formatters.dayNameShort(res, day.date.dayOfWeek), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Spacer(Modifier.size(Spacing.xs))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (day.isToday) colors.accentContainer else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        Formatters.integer(res, day.date.dayOfMonth),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (day.isToday) colors.onAccent else colors.textPrimary,
                    )
                }
            }
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                val workout = day.workout
                val letter = day.letter
                if (workout != null && letter != null) {
                    Text(
                        stringResource(R.string.week_day_workout_title, Formatters.workoutTitle(res, letter), workout.name),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(Formatters.workoutMeta(res, workout), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Spacer(Modifier.size(Spacing.sm))
                    ProgressTrack(progress = (day.progress?.percent ?: 0) / 100f, height = Sizes.progressTrackSmall)
                } else {
                    Text(stringResource(R.string.week_day_rest_title), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text(stringResource(R.string.week_day_rest_detail), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                Spacer(Modifier.size(Spacing.sm))
                DayStatusLabel(day)
            }
        }
    }
}

@Composable
private fun DayStatusLabel(day: WeekDayItem) {
    val colors = AppTheme.colors
    val done = day.progress?.doneItems ?: 0
    val total = day.progress?.totalItems ?: 0
    val (text, highlighted) = when (day.status) {
        DayStatus.DONE -> stringResource(R.string.week_status_done) to true
        DayStatus.IN_PROGRESS -> pluralStringResource(R.plurals.week_status_in_progress, done, done, total) to true
        DayStatus.TODAY -> stringResource(R.string.week_status_today) to true
        DayStatus.UPCOMING -> stringResource(R.string.week_status_upcoming) to false
        DayStatus.MISSED -> stringResource(R.string.week_status_missed) to false
        DayStatus.REST -> stringResource(R.string.week_status_rest) to false
    }
    val color = if (highlighted) colors.accent else colors.textSecondary
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (day.status == DayStatus.DONE) {
            Icon(painterResource(R.drawable.ic_check_small), contentDescription = null, tint = color, modifier = Modifier.size(Sizes.iconSmall))
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}
