package com.leonardo.apptreino.ui.studentdashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leonardo.apptreino.data.GymRepository
import com.leonardo.apptreino.data.GymState
import com.leonardo.apptreino.data.model.Student
import com.leonardo.apptreino.data.model.Workout
import com.leonardo.apptreino.domain.DayProgress
import com.leonardo.apptreino.domain.EvolutionCalculator
import com.leonardo.apptreino.domain.ExerciseEvolution
import com.leonardo.apptreino.domain.ProgressCalculator
import com.leonardo.apptreino.domain.WeekSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

/** Um treino na aba "Treinos", já com a letra (A, B, C...). */
data class WorkoutItem(val workout: Workout, val letter: Char)

/** Estado do painel do aluno. */
data class StudentDashboardUiState(
    val student: Student,
    /** Posição na lista de alunos: define a cor do avatar (igual à lista). */
    val colorIndex: Int,
    /** Treino de hoje; `null` em dia de descanso. */
    val today: WorkoutItem?,
    val todayProgress: DayProgress?,
    val week: WeekSummary,
    val streak: Int,
    val completedWorkouts: Int,
    val workouts: List<WorkoutItem>,
    val evolutions: List<ExerciseEvolution>,
)

/** ViewModel do painel de um aluno (modo Coach). */
class StudentDashboardViewModel(
    private val studentId: String,
    private val repository: GymRepository,
    private val clock: () -> LocalDate = LocalDate::now,
) : ViewModel() {

    /** `null` se o aluno não existir (ex.: dados restaurados com a tela aberta). */
    val uiState: StateFlow<StudentDashboardUiState?> = repository.state
        .map { buildState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), buildState(repository.state.value))

    fun deleteWorkout(workoutId: String) = repository.deleteWorkout(studentId, workoutId)

    private fun buildState(state: GymState): StudentDashboardUiState? {
        val index = state.students.indexOfFirst { it.id == studentId }
        val student = state.students.getOrNull(index) ?: return null
        val today = clock()
        val workouts = student.workouts.mapNotNull { workout ->
            student.letterOf(workout.id)?.let { WorkoutItem(workout, it) }
        }
        val todayWorkout = student.workoutFor(today.dayOfWeek)
        return StudentDashboardUiState(
            student = student,
            colorIndex = index,
            today = workouts.firstOrNull { it.workout.id == todayWorkout?.id },
            todayProgress = ProgressCalculator.dayProgress(state, student, today),
            week = ProgressCalculator.weekSummary(state, student, today),
            streak = ProgressCalculator.streak(state, student, today),
            completedWorkouts = ProgressCalculator.completedWorkouts(state, student),
            workouts = workouts,
            evolutions = EvolutionCalculator.evolutionsFor(state, studentId),
        )
    }
}
