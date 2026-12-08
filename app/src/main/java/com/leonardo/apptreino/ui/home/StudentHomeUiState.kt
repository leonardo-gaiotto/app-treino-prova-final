package com.leonardo.apptreino.ui.home

import com.leonardo.apptreino.data.GymState
import com.leonardo.apptreino.data.model.Cardio
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.Goal
import com.leonardo.apptreino.data.model.PrescribedExercise
import com.leonardo.apptreino.data.model.Student
import com.leonardo.apptreino.data.model.Workout
import com.leonardo.apptreino.domain.DayProgress
import com.leonardo.apptreino.domain.ProgressCalculator
import java.time.LocalDate

/*
 * Estados de interface das abas do aluno. São classes imutáveis: a tela apenas
 * "desenha" o estado recebido, sem guardar lógica de negócio.
 */

/** Um exercício na lista do dia, já com o status do registro. */
data class ExerciseItem(
    val exercise: PrescribedExercise,
    val catalog: CatalogExercise,
    /** Posição do exercício no treino (1, 2, 3...). */
    val number: Int,
    val loggedSets: Int,
) {
    val isDone: Boolean get() = loggedSets >= exercise.sets
    val isPartial: Boolean get() = loggedSets in 1 until exercise.sets
}

/** Um cardio na lista do dia. */
data class CardioItem(val cardio: Cardio, val isDone: Boolean)

/** Estado da aba "Hoje". */
sealed interface TodayUiState {
    val date: LocalDate
    val isToday: Boolean

    /** Dia com treino: exercícios e cardio do dia. */
    data class Training(
        override val date: LocalDate,
        override val isToday: Boolean,
        val workout: Workout,
        val letter: Char,
        val progress: DayProgress,
        val exercises: List<ExerciseItem>,
        val cardio: List<CardioItem>,
    ) : TodayUiState

    /** Dia sem treino programado. */
    data class Rest(
        override val date: LocalDate,
        override val isToday: Boolean,
    ) : TodayUiState
}

/** Situação de um dia na aba "Semana". */
enum class DayStatus { REST, DONE, IN_PROGRESS, TODAY, UPCOMING, MISSED }

/** Um dia da semana na aba "Semana". */
data class WeekDayItem(
    val date: LocalDate,
    /** `null` em dia de descanso. */
    val workout: Workout?,
    val letter: Char?,
    val progress: DayProgress?,
    val isToday: Boolean,
    val isSelected: Boolean,
    val status: DayStatus,
)

/** Estado da aba "Semana". */
data class WeekUiState(val days: List<WeekDayItem>) {
    val plannedWorkouts: Int get() = days.count { it.workout != null }
    val completedWorkouts: Int get() = days.count { it.status == DayStatus.DONE }
    val progressPercent: Int
        get() = if (plannedWorkouts == 0) 0 else completedWorkouts * PERCENT / plannedWorkouts
}

/** Dados da aba "Perfil" (parte do aluno e parte do coach). */
data class ProfileUiState(
    val studentName: String,
    val goal: Goal,
    /** Letras dos treinos, ex.: [A, B, C]. */
    val workoutLetters: List<Char>,
    val trainingDaysPerWeek: Int,
    val completedWorkouts: Int,
    val completedExercises: Int,
    val activeDaysThisWeek: Int,
    val coachStudents: Int,
    val coachWorkouts: Int,
    val coachWeekAverage: Int,
)

private const val PERCENT = 100

/**
 * Funções puras que transformam o estado do repositório em estados de tela.
 * Por não dependerem do Android, são cobertas por testes unitários simples.
 */
object StudentHomeMapper {

    fun buildToday(state: GymState, student: Student, date: LocalDate, today: LocalDate): TodayUiState {
        val progress = ProgressCalculator.dayProgress(state, student, date)
        val letter = progress?.workout?.let { student.letterOf(it.id) }
        if (progress == null || letter == null) return TodayUiState.Rest(date = date, isToday = date == today)
        val workout = progress.workout

        val exercises = workout.exercises.mapIndexedNotNull { index, exercise ->
            // Um exercício cujo catálogo não existe mais é ignorado (dado opcional ausente).
            val catalog = state.exercise(exercise.catalogId) ?: return@mapIndexedNotNull null
            ExerciseItem(
                exercise = exercise,
                catalog = catalog,
                number = index + 1,
                loggedSets = state.exerciseLog(student.id, date, exercise.id)?.sets?.size ?: 0,
            )
        }
        val cardio = workout.cardio.map { CardioItem(it, state.isCardioDone(student.id, date, it.id)) }

        return TodayUiState.Training(
            date = date,
            isToday = date == today,
            workout = workout,
            letter = letter,
            progress = progress,
            exercises = exercises,
            cardio = cardio,
        )
    }

    fun buildWeek(state: GymState, student: Student, selectedDate: LocalDate, today: LocalDate): WeekUiState =
        WeekUiState(
            ProgressCalculator.weekOf(today).map { date ->
                val progress = ProgressCalculator.dayProgress(state, student, date)
                WeekDayItem(
                    date = date,
                    workout = progress?.workout,
                    letter = progress?.workout?.let { student.letterOf(it.id) },
                    progress = progress,
                    isToday = date == today,
                    isSelected = date == selectedDate,
                    status = statusOf(date, today, progress),
                )
            },
        )

    fun buildProfile(state: GymState, student: Student, today: LocalDate): ProfileUiState = ProfileUiState(
        studentName = student.name,
        goal = student.goal,
        workoutLetters = student.workouts.mapNotNull { student.letterOf(it.id) },
        trainingDaysPerWeek = student.workouts.sumOf { it.days.size },
        completedWorkouts = ProgressCalculator.completedWorkouts(state, student),
        completedExercises = ProgressCalculator.completedExercises(state, student),
        activeDaysThisWeek = ProgressCalculator.activeDaysThisWeek(state, student, today),
        coachStudents = state.students.size,
        coachWorkouts = state.students.sumOf { it.workouts.size },
        coachWeekAverage = state.students
            .map { ProgressCalculator.weekSummary(state, it, today).percent }
            .average()
            .takeUnless { it.isNaN() }
            ?.toInt() ?: 0,
    )

    fun statusOf(date: LocalDate, today: LocalDate, progress: DayProgress?): DayStatus = when {
        progress == null -> DayStatus.REST
        progress.isComplete -> DayStatus.DONE
        progress.isStarted -> DayStatus.IN_PROGRESS
        date == today -> DayStatus.TODAY
        date.isAfter(today) -> DayStatus.UPCOMING
        else -> DayStatus.MISSED
    }
}
