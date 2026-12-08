package com.leonardo.apptreino.ui.history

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leonardo.apptreino.R
import com.leonardo.apptreino.domain.EvolutionMetric
import com.leonardo.apptreino.domain.EvolutionSession
import com.leonardo.apptreino.domain.ExerciseEvolution
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.AppTopBar
import com.leonardo.apptreino.ui.components.LoadChart
import com.leonardo.apptreino.ui.components.NotFoundScreen
import com.leonardo.apptreino.ui.components.StatRow
import com.leonardo.apptreino.ui.components.StatTile
import com.leonardo.apptreino.ui.components.TrendLabel
import com.leonardo.apptreino.ui.format.EvolutionFormat
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing

/** Histórico de um exercício: números principais, gráfico com grade e a lista de sessões. */
@Composable
fun ExerciseHistoryScreen(viewModel: ExerciseHistoryViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState ?: return NotFoundScreen(onBack = onBack)
    val evolution = state.evolution
    val res = LocalResources.current
    val metric = evolution.metric

    Scaffold(
        containerColor = AppTheme.colors.background,
        topBar = { AppTopBar(title = evolution.exercise.name, subtitle = state.studentName, onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item(key = "subtitle") {
                Text(
                    stringResource(R.string.history_metric_subtitle, EvolutionFormat.metricLabel(res, metric)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppTheme.colors.textSecondary,
                )
            }
            item(key = "stats") {
                StatRow {
                    StatTile(
                        EvolutionFormat.value(res, metric, evolution.latest.value),
                        stringResource(R.string.history_stat_current),
                        Modifier.weight(1f),
                    )
                    StatTile(
                        EvolutionFormat.delta(res, metric, evolution.totalChange),
                        stringResource(R.string.history_stat_change),
                        Modifier.weight(1f),
                    )
                    StatTile(
                        Formatters.integer(res, evolution.sessions.size),
                        stringResource(R.string.history_stat_sessions),
                        Modifier.weight(1f),
                    )
                }
            }
            item(key = "chart") { ChartCard(evolution) }
            item(key = "sessions_title") {
                Text(
                    stringResource(R.string.history_sessions_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = AppTheme.colors.textPrimary,
                    modifier = Modifier
                        .padding(top = Spacing.sm)
                        .semantics { heading() },
                )
            }
            // Mais recente primeiro.
            val ordered = evolution.sessions.withIndex().reversed()
            items(ordered, key = { it.value.date.toString() }) { (index, session) ->
                SessionCard(
                    session = session,
                    metric = metric,
                    change = if (index == 0) null else session.value - evolution.sessions[index - 1].value,
                    evolution = evolution,
                    index = index,
                )
            }
        }
    }
}

@Composable
private fun ChartCard(evolution: ExerciseEvolution) {
    val res = LocalResources.current
    val metric = evolution.metric
    AppCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.history_chart_title), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary)
        Spacer(Modifier.size(Spacing.md))
        LoadChart(
            values = evolution.sessions.map { it.value },
            contentDescription = stringResource(
                R.string.cd_evolution_chart,
                evolution.exercise.name,
                EvolutionFormat.delta(res, metric, evolution.totalChange),
            ),
            showGrid = true,
            labelFormatter = { value -> EvolutionFormat.value(res, metric, value.toDouble()) },
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.chartHeight),
        )
    }
}

/** Uma sessão: data, séries feitas e a variação em relação à sessão anterior. */
@Composable
private fun SessionCard(
    session: EvolutionSession,
    metric: EvolutionMetric,
    /** Variação para a sessão anterior; `null` na primeira sessão. */
    change: Double?,
    evolution: ExerciseEvolution,
    index: Int,
) {
    val res = LocalResources.current
    val isIsometric = metric == EvolutionMetric.SECONDS
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(Spacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    Formatters.fullDate(res, session.date),
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary,
                )
                Text(
                    session.sets.joinToString(res.getString(R.string.separator_dot)) { Formatters.setDone(res, it, isIsometric) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    EvolutionFormat.value(res, metric, session.value),
                    style = MaterialTheme.typography.titleMedium,
                    color = AppTheme.colors.textPrimary,
                )
                change?.let {
                    TrendLabel(text = EvolutionFormat.delta(res, metric, it), trend = evolution.trendOfSession(index))
                }
            }
        }
    }
}
