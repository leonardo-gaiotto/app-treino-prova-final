package com.leonardo.apptreino.ui.studentdashboard

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leonardo.apptreino.R
import com.leonardo.apptreino.domain.ExerciseEvolution
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.AppSnackbarHost
import com.leonardo.apptreino.ui.components.AppTopBar
import com.leonardo.apptreino.ui.components.Avatar
import com.leonardo.apptreino.ui.components.ConfirmDialog
import com.leonardo.apptreino.ui.components.EmptyState
import com.leonardo.apptreino.ui.components.InfoRow
import com.leonardo.apptreino.ui.components.LetterBadge
import com.leonardo.apptreino.ui.components.LoadChart
import com.leonardo.apptreino.ui.components.LocalUserMessenger
import com.leonardo.apptreino.ui.components.NotFoundScreen
import com.leonardo.apptreino.ui.components.ProgressTrack
import com.leonardo.apptreino.ui.components.StatRow
import com.leonardo.apptreino.ui.components.StatTile
import com.leonardo.apptreino.ui.components.TestTags
import com.leonardo.apptreino.ui.components.TrendLabel
import com.leonardo.apptreino.ui.format.EvolutionFormat
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing
import kotlinx.coroutines.launch

/** Abas do painel do aluno. */
private enum class DashboardTab(@StringRes val labelRes: Int) {
    SUMMARY(R.string.tab_summary),
    WORKOUTS(R.string.tab_workouts),
    EVOLUTION(R.string.tab_evolution),
}

/**
 * Painel de um aluno (modo Coach), com três abas deslizáveis:
 * - **Resumo:** semana, sequência, treino de hoje e dados do aluno;
 * - **Treinos:** criar, editar e excluir treinos;
 * - **Evolução:** um card por exercício registrado, com mini-gráfico → histórico.
 */
@Composable
fun StudentDashboardScreen(
    viewModel: StudentDashboardViewModel,
    onBack: () -> Unit,
    onNewWorkout: () -> Unit,
    onEditWorkout: (workoutId: String) -> Unit,
    onOpenHistory: (catalogId: String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState ?: return NotFoundScreen(onBack = onBack)

    val messenger = LocalUserMessenger.current
    val res = LocalResources.current
    val scope = rememberCoroutineScope()
    val tabs = DashboardTab.entries
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    var workoutToDelete by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = AppTheme.colors.background,
        snackbarHost = { AppSnackbarHost() },
        topBar = {
            AppTopBar(
                title = state.student.name,
                subtitle = stringResource(R.string.dashboard_title),
                onBack = onBack,
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = tabs[pagerState.currentPage] == DashboardTab.WORKOUTS,
                enter = scaleIn(),
                exit = scaleOut(),
            ) {
                ExtendedFloatingActionButton(
                    onClick = onNewWorkout,
                    icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                    text = { Text(stringResource(R.string.action_new_workout)) },
                    containerColor = AppTheme.colors.accentContainer,
                    contentColor = AppTheme.colors.onAccent,
                )
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = AppTheme.colors.background,
                contentColor = AppTheme.colors.textPrimary,
                indicator = {
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(pagerState.currentPage, matchContentSize = true),
                        color = AppTheme.colors.accent,
                    )
                },
                divider = {},
            ) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                        text = { Text(stringResource(tab.labelRes)) },
                        selectedContentColor = AppTheme.colors.textPrimary,
                        unselectedContentColor = AppTheme.colors.textSecondary,
                    )
                }
            }
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                when (tabs[page]) {
                    DashboardTab.SUMMARY -> SummaryPage(state)
                    DashboardTab.WORKOUTS -> WorkoutsPage(
                        state = state,
                        onNewWorkout = onNewWorkout,
                        onEdit = onEditWorkout,
                        onDelete = { workoutToDelete = it },
                    )
                    DashboardTab.EVOLUTION -> EvolutionPage(state, onOpenHistory)
                }
            }
        }
    }

    // Excluir pede confirmação. O ID é opcional: null = diálogo fechado.
    workoutToDelete?.let { workoutId ->
        val item = state.workouts.firstOrNull { it.workout.id == workoutId }
        if (item == null) {
            workoutToDelete = null
        } else {
            ConfirmDialog(
                title = stringResource(R.string.dialog_delete_workout_title, Formatters.workoutTitle(res, item.letter)),
                message = stringResource(R.string.dialog_delete_workout_message),
                confirmLabel = stringResource(R.string.action_delete),
                destructive = true,
                onConfirm = {
                    workoutToDelete = null
                    viewModel.deleteWorkout(workoutId)
                    messenger.show(res.getString(R.string.message_workout_deleted))
                },
                onDismiss = { workoutToDelete = null },
            )
        }
    }
}

// ---------------------------------------------------------------------- Resumo

@Composable
private fun SummaryPage(state: StudentDashboardUiState) {
    val res = LocalResources.current
    val student = state.student
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PageContentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(name = student.name, colorIndex = state.colorIndex, size = Sizes.avatarLarge)
                Spacer(Modifier.width(Spacing.lg))
                Column(Modifier.weight(1f)) {
                    Text(
                        student.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = AppTheme.colors.textPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(stringResource(student.goal.labelRes), style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.accent)
                }
            }
        }
        item(key = "stats") {
            StatRow {
                StatTile(
                    stringResource(R.string.fraction, state.week.completed, state.week.planned),
                    stringResource(R.string.summary_stat_week),
                    Modifier.weight(1f),
                )
                StatTile(Formatters.integer(res, state.streak), stringResource(R.string.summary_stat_streak), Modifier.weight(1f))
                StatTile(Formatters.integer(res, state.completedWorkouts), stringResource(R.string.summary_stat_total), Modifier.weight(1f))
            }
        }
        item(key = "today") {
            AppCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.summary_today), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                Spacer(Modifier.size(Spacing.sm))
                val today = state.today
                val progress = state.todayProgress
                if (today == null) {
                    Text(stringResource(R.string.student_today_rest), style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textPrimary)
                    Text(stringResource(R.string.summary_rest_detail), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LetterBadge(letter = today.letter, size = Sizes.touchTarget)
                        Spacer(Modifier.width(Spacing.md))
                        Column(Modifier.weight(1f)) {
                            Text(
                                today.workout.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = AppTheme.colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                pluralStringResource(
                                    R.plurals.today_progress_count,
                                    progress?.totalItems ?: 0,
                                    progress?.doneItems ?: 0,
                                    progress?.totalItems ?: 0,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.size(Spacing.md))
                    ProgressTrack(progress = (progress?.percent ?: 0) / 100f)
                }
            }
        }
        item(key = "data") {
            AppCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.summary_data), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                Spacer(Modifier.size(Spacing.sm))
                InfoRow(stringResource(R.string.field_age), pluralStringResource(R.plurals.value_years, student.age, student.age))
                InfoRow(stringResource(R.string.field_weight), Formatters.kilograms(res, student.weightKg))
                InfoRow(stringResource(R.string.field_height), stringResource(R.string.value_cm, student.heightCm))
                InfoRow(stringResource(R.string.field_bmi), Formatters.decimal(res, student.bmi))
            }
        }
        // Observações são opcionais: o card só aparece quando existem.
        student.notes?.let { notes ->
            item(key = "notes") {
                AppCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.summary_notes), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                    Spacer(Modifier.size(Spacing.sm))
                    Text(notes, style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textSecondary)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------- Treinos

@Composable
private fun WorkoutsPage(
    state: StudentDashboardUiState,
    onNewWorkout: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    if (state.workouts.isEmpty()) {
        EmptyState(
            message = stringResource(R.string.workouts_empty),
            iconRes = R.drawable.ic_fitness,
            actionLabel = stringResource(R.string.action_new_workout),
            onAction = onNewWorkout,
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PageContentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        items(state.workouts, key = { it.workout.id }) { item ->
            WorkoutCard(
                item = item,
                onClick = { onEdit(item.workout.id) },
                onDelete = { onDelete(item.workout.id) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun WorkoutCard(item: WorkoutItem, onClick: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val res = LocalResources.current
    val title = Formatters.workoutTitle(res, item.letter)
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(Spacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterBadge(letter = item.letter)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    item.workout.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(Formatters.days(res, item.workout.days), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.accent)
                Text(Formatters.workoutMeta(res, item.workout), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
            }
            IconButton(onClick = onClick) {
                Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.cd_edit_workout, title), tint = AppTheme.colors.textSecondary)
            }
            IconButton(onClick = onDelete) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.cd_delete_workout, title), tint = AppTheme.colors.error)
            }
        }
    }
}

// ---------------------------------------------------------------------- Evolução

@Composable
private fun EvolutionPage(state: StudentDashboardUiState, onOpenHistory: (String) -> Unit) {
    if (state.evolutions.isEmpty()) {
        EmptyState(message = stringResource(R.string.evolution_empty), iconRes = R.drawable.ic_trending_up)
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag(TestTags.EVOLUTION_LIST),
        contentPadding = PageContentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        items(state.evolutions, key = { it.exercise.id }) { evolution ->
            EvolutionCard(evolution = evolution, onClick = { onOpenHistory(evolution.exercise.id) })
        }
    }
}

@Composable
private fun EvolutionCard(evolution: ExerciseEvolution, onClick: () -> Unit) {
    val res = LocalResources.current
    val metric = evolution.metric
    val deltaText = EvolutionFormat.delta(res, metric, evolution.totalChange)
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    evolution.exercise.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    pluralStringResource(
                        R.plurals.evolution_metric_sessions,
                        evolution.sessions.size,
                        EvolutionFormat.metricLabel(res, metric),
                        evolution.sessions.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    EvolutionFormat.value(res, metric, evolution.latest.value),
                    style = MaterialTheme.typography.titleMedium,
                    color = AppTheme.colors.textPrimary,
                )
                TrendLabel(text = deltaText, trend = evolution.trend)
            }
        }
        Spacer(Modifier.size(Spacing.sm))
        LoadChart(
            values = evolution.sessions.map { it.value },
            contentDescription = stringResource(R.string.cd_evolution_chart, evolution.exercise.name, deltaText),
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.sparklineHeight),
        )
    }
}

/** Espaço das listas do painel (com folga no fim para o botão flutuante). */
private val PageContentPadding = PaddingValues(
    start = Spacing.screen,
    end = Spacing.screen,
    top = Spacing.lg,
    bottom = Spacing.fabClearance,
)

