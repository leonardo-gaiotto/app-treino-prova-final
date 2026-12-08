package com.leonardo.apptreino.ui.students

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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leonardo.apptreino.R
import com.leonardo.apptreino.ui.LocalAppContainer
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.Avatar
import com.leonardo.apptreino.ui.components.EmptyState
import com.leonardo.apptreino.ui.components.Overline
import com.leonardo.apptreino.ui.components.ProgressTrack
import com.leonardo.apptreino.ui.components.SearchField
import com.leonardo.apptreino.ui.components.TestTags
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing

/**
 * Aba "Alunos" (só no modo Coach): lista com busca por nome e cadastro de aluno.
 * Tocar num aluno abre o painel dele.
 */
@Composable
fun StudentsTab(onOpenStudent: (String) -> Unit, onNewStudent: () -> Unit, modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val viewModel: StudentsViewModel = viewModel { StudentsViewModel(container.gymRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag(TestTags.STUDENT_LIST),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, top = Spacing.xl, bottom = Spacing.fabClearance),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item(key = "header") {
                Column {
                    Overline(stringResource(R.string.students_overline))
                    Spacer(Modifier.size(Spacing.xs))
                    Text(
                        stringResource(R.string.students_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = AppTheme.colors.textPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        pluralStringResource(R.plurals.students_subtitle, state.totalStudents, state.totalStudents),
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppTheme.colors.textSecondary,
                    )
                }
            }
            item(key = "search") {
                SearchField(
                    value = state.query,
                    onValueChange = viewModel::search,
                    placeholder = stringResource(R.string.students_search_hint),
                )
            }
            when {
                state.hasNoStudents -> item(key = "empty") {
                    EmptyState(message = stringResource(R.string.students_empty_all), iconRes = R.drawable.ic_group)
                }
                state.isSearchEmpty -> item(key = "empty") {
                    EmptyState(message = stringResource(R.string.students_empty), iconRes = R.drawable.ic_search)
                }
                else -> items(state.students, key = { it.id }) { student ->
                    StudentCard(student = student, onClick = { onOpenStudent(student.id) }, modifier = Modifier.animateItem())
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onNewStudent,
            icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
            text = { Text(stringResource(R.string.action_new_student)) },
            containerColor = AppTheme.colors.accentContainer,
            contentColor = AppTheme.colors.onAccent,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Spacing.screen),
        )
    }
}

@Composable
private fun StudentCard(student: StudentListItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val res = LocalResources.current
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name = student.name, colorIndex = student.colorIndex, size = Sizes.avatarMedium)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    student.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(stringResource(student.goal.labelRes), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.accent)
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = AppTheme.colors.textSecondary)
        }
        Spacer(Modifier.size(Spacing.md))
        val workout = student.todayWorkout
        val letter = student.todayLetter
        Text(
            text = if (workout != null && letter != null) {
                stringResource(
                    R.string.student_today_workout,
                    Formatters.workoutTitle(res, letter),
                    student.todayProgress?.doneItems ?: 0,
                    student.todayProgress?.totalItems ?: 0,
                )
            } else {
                stringResource(R.string.student_today_rest)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = AppTheme.colors.textPrimary,
        )
        Spacer(Modifier.size(Spacing.sm))
        Text(
            pluralStringResource(R.plurals.student_week_progress, student.week.planned, student.week.completed, student.week.planned),
            style = MaterialTheme.typography.bodySmall,
            color = AppTheme.colors.textSecondary,
        )
        Spacer(Modifier.size(Spacing.xs))
        ProgressTrack(progress = student.week.percent / 100f, height = Sizes.progressTrackSmall)
    }
}
