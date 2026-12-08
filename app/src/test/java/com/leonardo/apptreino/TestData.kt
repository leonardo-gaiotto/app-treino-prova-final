package com.leonardo.apptreino

import com.leonardo.apptreino.data.GymState
import com.leonardo.apptreino.data.model.Cardio
import com.leonardo.apptreino.data.model.CardioLogKey
import com.leonardo.apptreino.data.model.CardioType
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.ExerciseLog
import com.leonardo.apptreino.data.model.ExerciseLogKey
import com.leonardo.apptreino.data.model.Goal
import com.leonardo.apptreino.data.model.Intensity
import com.leonardo.apptreino.data.model.Load
import com.leonardo.apptreino.data.model.MuscleGroup
import com.leonardo.apptreino.data.model.PrescribedExercise
import com.leonardo.apptreino.data.model.Reps
import com.leonardo.apptreino.data.model.SetLog
import com.leonardo.apptreino.data.model.Student
import com.leonardo.apptreino.data.model.Workout
import java.time.DayOfWeek
import java.time.LocalDate

/** Dados pequenos e previsíveis para os testes (independentes dos dados de demonstração). */
object TestData {

    /** 28/09/2026 é uma segunda-feira. */
    val MONDAY: LocalDate = LocalDate.of(2026, 9, 28)

    const val STUDENT_ID = "aluno_teste"

    private fun catalogExercise(id: String, name: String, group: MuscleGroup, isometric: Boolean = false, bodyWeight: Boolean = false) =
        CatalogExercise(
            id = id,
            name = name,
            group = group,
            target = "Alvo de $name",
            steps = listOf("Passo 1", "Passo 2"),
            commonMistakes = listOf("Erro 1"),
            youtubeVideoId = "abcdefghijk",
            isIsometric = isometric,
            isBodyWeight = bodyWeight,
        )

    val catalog = listOf(
        catalogExercise("bench_press", "Supino reto", MuscleGroup.CHEST),
        catalogExercise("pec_deck", "Crucifixo na máquina", MuscleGroup.CHEST),
        catalogExercise("lateral_raise", "Elevação lateral", MuscleGroup.SHOULDERS),
        catalogExercise("lat_pulldown", "Puxada frontal", MuscleGroup.BACK),
        catalogExercise("pull_up", "Barra fixa", MuscleGroup.BACK, bodyWeight = true),
        catalogExercise("plank", "Prancha", MuscleGroup.CORE, isometric = true, bodyWeight = true),
    )

    fun exercise(id: String, catalogId: String = "bench_press", sets: Int = 3, load: Double = 40.0) =
        PrescribedExercise(
            id = id,
            catalogId = catalogId,
            sets = sets,
            reps = Reps.Range(8, 10),
            load = Load.Kilograms(load),
            restSeconds = 60,
        )

    /** Treino "a" (seg e qua) com 2 exercícios e 1 cardio; treino "b" (ter) com 1 exercício. */
    val workoutA = Workout(
        id = "a",
        name = "Treino de teste A",
        days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
        exercises = listOf(exercise("a1", "bench_press"), exercise("a2", "pec_deck")),
        cardio = listOf(Cardio("a_c1", CardioType.TREADMILL, 15, Intensity.MODERATE)),
    )

    val workoutB = Workout(
        id = "b",
        name = "Treino de teste B",
        days = setOf(DayOfWeek.TUESDAY),
        exercises = listOf(exercise("b1", "lat_pulldown", sets = 2)),
    )

    val student = Student(
        id = STUDENT_ID,
        name = "Aluno Teste",
        goal = Goal.HYPERTROPHY,
        age = 25,
        weightKg = 80.0,
        heightCm = 180,
        workouts = listOf(workoutA, workoutB),
    )

    fun emptyState(): GymState = GymState(
        catalog = catalog,
        students = listOf(student),
        exerciseLogs = emptyMap(),
        cardioLogs = emptySet(),
    )

    fun setLog(reps: Int = 10, load: Double = 40.0) = SetLog(reps, load)
}

// ---------------------------------------------------------------------- Montagem de estados

/** Registra TODAS as séries de um exercício em uma data (como o botão "Concluir exercício"). */
fun GymState.withExercise(
    date: LocalDate,
    workout: Workout,
    exercise: PrescribedExercise,
    studentId: String = TestData.STUDENT_ID,
    setLog: SetLog = TestData.setLog(),
): GymState {
    val key = ExerciseLogKey(studentId, date, exercise.id)
    val log = ExerciseLog(key, workout.id, exercise.catalogId, (0 until exercise.sets).associateWith { setLog })
    return copy(exerciseLogs = exerciseLogs + (key to log))
}

fun GymState.withCardio(date: LocalDate, cardio: Cardio, studentId: String = TestData.STUDENT_ID): GymState =
    copy(cardioLogs = cardioLogs + CardioLogKey(studentId, date, cardio.id))

/** Conclui o treino inteiro do dia (exercícios e cardio). */
fun GymState.withCompletedDay(date: LocalDate, student: Student = TestData.student): GymState {
    val workout = student.workoutFor(date.dayOfWeek) ?: return this
    var state = this
    workout.exercises.forEach { state = state.withExercise(date, workout, it, student.id) }
    workout.cardio.forEach { state = state.withCardio(date, it, student.id) }
    return state
}
