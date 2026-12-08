package com.leonardo.apptreino.data

import com.leonardo.apptreino.data.model.CardioLogKey
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.ExerciseLog
import com.leonardo.apptreino.data.model.ExerciseLogKey
import com.leonardo.apptreino.data.model.Load
import com.leonardo.apptreino.data.model.PrescribedExercise
import com.leonardo.apptreino.data.model.Reps
import com.leonardo.apptreino.data.model.SetLog
import com.leonardo.apptreino.data.model.Student
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Monta os dados de demonstração: os alunos lidos de `students.json` mais algumas
 * semanas de HISTÓRICO gerado, para a evolução das cargas já aparecer rica.
 *
 * O histórico usa uma semente fixa ([Random] determinístico): a cada execução os números
 * são os mesmos, e a carga sobe aos poucos ao longo das semanas.
 */
object DemoDataFactory {

    /** Aluno usado no modo Aluno (o dono do celular). */
    const val LEONARDO_ID = "leonardo"

    /** Quantos dias de histórico gerar (6 semanas). */
    const val HISTORY_DAYS = 42L

    /** Chance (em %) de o aluno ter faltado em um dia de treino passado. */
    private const val MISS_CHANCE = 12
    private const val SEED = 2026
    private const val LOAD_DROP_PER_WEEK = 0.03
    private const val DAYS_PER_WEEK = 7
    private const val PERCENT = 100
    private const val DIP_ONE_IN = 8
    private const val SECONDS_GAIN_PER_WEEK = 3
    private const val MIN_SECONDS = 10

    fun create(catalog: List<CatalogExercise>, students: List<Student>, today: LocalDate): GymState {
        val catalogIds = catalog.map { it.id }.toSet()
        students.flatMap { it.workouts }.flatMap { it.exercises }.forEach { exercise ->
            require(exercise.catalogId in catalogIds) { "Exercício fora do catálogo: ${exercise.catalogId}" }
        }

        val exerciseLogs = mutableMapOf<ExerciseLogKey, ExerciseLog>()
        val cardioLogs = mutableSetOf<CardioLogKey>()
        students.forEachIndexed { index, student ->
            generateHistory(student, today, Random(seed = SEED + index), exerciseLogs, cardioLogs)
        }
        return GymState(
            catalog = catalog,
            students = students,
            exerciseLogs = exerciseLogs.toMap(),
            cardioLogs = cardioLogs.toSet(),
        )
    }

    private fun generateHistory(
        student: Student,
        today: LocalDate,
        random: Random,
        exerciseLogs: MutableMap<ExerciseLogKey, ExerciseLog>,
        cardioLogs: MutableSet<CardioLogKey>,
    ) {
        for (daysAgo in HISTORY_DAYS downTo 0L) {
            val date = today.minusDays(daysAgo)
            val workout = student.workoutFor(date.dayOfWeek) ?: continue
            val isToday = daysAgo == 0L

            // Hoje o Leonardo ainda não treinou; os outros alunos estão no meio do treino.
            val exercisesDone = when {
                isToday && student.id == LEONARDO_ID -> 0
                isToday -> random.nextInt(0, workout.exercises.size + 1)
                random.nextInt(PERCENT) < MISS_CHANCE -> 0
                else -> workout.exercises.size
            }
            if (exercisesDone == 0) continue

            val weeksAgo = (daysAgo / DAYS_PER_WEEK).toInt()
            workout.exercises.take(exercisesDone).forEach { exercise ->
                val key = ExerciseLogKey(student.id, date, exercise.id)
                exerciseLogs[key] = ExerciseLog(
                    key = key,
                    workoutId = workout.id,
                    catalogId = exercise.catalogId,
                    sets = simulateSets(exercise, weeksAgo, random),
                )
            }
            if (!isToday) {
                workout.cardio.forEach { cardioLogs += CardioLogKey(student.id, date, it.id) }
            }
        }
    }

    /** Carga um pouco menor nas semanas antigas, com pequenas oscilações (como na vida real). */
    private fun simulateSets(exercise: PrescribedExercise, weeksAgo: Int, random: Random): Map<Int, SetLog> {
        val load = when (val prescribed = exercise.load) {
            is Load.Kilograms -> {
                val progression = 1.0 - LOAD_DROP_PER_WEEK * weeksAgo
                val dip = if (random.nextInt(DIP_ONE_IN) == 0) -1.0 else 0.0
                (prescribed.value * progression + dip).roundToInt().toDouble().coerceAtLeast(1.0)
            }
            Load.BodyWeight -> 0.0
        }
        return (0 until exercise.sets).associateWith { setIndex ->
            val reps = when (val prescribed = exercise.reps) {
                is Reps.Range -> {
                    // Com o peso do corpo, a evolução aparece nas repetições.
                    val bodyWeightBonus = if (exercise.load is Load.BodyWeight) -weeksAgo / 2 else 0
                    (prescribed.max - setIndex / 2 + random.nextInt(-2, 2) + bodyWeightBonus)
                        .coerceIn(prescribed.min - 2, prescribed.max + 2)
                        .coerceAtLeast(1)
                }
                is Reps.Duration ->
                    (prescribed.seconds - weeksAgo * SECONDS_GAIN_PER_WEEK + random.nextInt(-5, 6)).coerceAtLeast(MIN_SECONDS)
            }
            SetLog(reps = reps, loadKg = load)
        }
    }
}
