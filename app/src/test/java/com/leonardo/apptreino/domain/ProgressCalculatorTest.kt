package com.leonardo.apptreino.domain

import com.leonardo.apptreino.TestData
import com.leonardo.apptreino.TestData.MONDAY
import com.leonardo.apptreino.withCardio
import com.leonardo.apptreino.withCompletedDay
import com.leonardo.apptreino.withExercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class ProgressCalculatorTest {

    private val student = TestData.student
    private val workoutA = TestData.workoutA
    private val workoutB = TestData.workoutB
    private val empty = TestData.emptyState()

    @Test
    fun `progresso do dia conta exercicios e cardio`() {
        val state = empty
            .withExercise(MONDAY, workoutA, workoutA.exercises[0])
            .withCardio(MONDAY, workoutA.cardio[0])

        val progress = ProgressCalculator.dayProgress(state, student, MONDAY)
        assertNotNull(progress)
        progress ?: return
        assertEquals(3, progress.totalItems)
        assertEquals(2, progress.doneItems)
        assertEquals(66, progress.percent)
        assertTrue(progress.isStarted)
        assertFalse(progress.isComplete)
    }

    @Test
    fun `exercicio so conta como feito com todas as series`() {
        val exercise = workoutA.exercises[0]
        val partial = empty.withExercise(MONDAY, workoutA, exercise).let { state ->
            val key = state.exerciseLogs.keys.first()
            val log = state.exerciseLogs.getValue(key)
            state.copy(exerciseLogs = mapOf(key to log.copy(sets = log.sets - 2)))
        }
        assertFalse(ProgressCalculator.isExerciseDone(partial, TestData.STUDENT_ID, MONDAY, exercise))
    }

    @Test
    fun `dia sem treino nao tem progresso`() {
        assertNull(ProgressCalculator.dayProgress(empty, student, MONDAY.plusDays(3))) // quinta
    }

    @Test
    fun `semana vai de segunda a domingo`() {
        val week = ProgressCalculator.weekOf(MONDAY.plusDays(4))
        assertEquals(7, week.size)
        assertEquals(DayOfWeek.MONDAY, week.first().dayOfWeek)
        assertEquals(MONDAY, week.first())
    }

    @Test
    fun `resumo da semana`() {
        val state = empty.withCompletedDay(MONDAY)
        val summary = ProgressCalculator.weekSummary(state, student, MONDAY)
        assertEquals(3, summary.planned) // seg, ter, qua
        assertEquals(1, summary.completed)
        assertEquals(33, summary.percent)
    }

    @Test
    fun `sequencia conta treinos seguidos e ignora descanso e o treino de hoje em andamento`() {
        val state = empty
            .withCompletedDay(MONDAY)
            .withCompletedDay(MONDAY.plusDays(1))
            .withCompletedDay(MONDAY.plusDays(2))
        // quinta a domingo: descanso; segunda seguinte (hoje) ainda sem nada feito
        assertEquals(3, ProgressCalculator.streak(state, student, MONDAY.plusDays(7)))
    }

    @Test
    fun `treino perdido quebra a sequencia`() {
        val state = empty
            .withCompletedDay(MONDAY)
            .withCompletedDay(MONDAY.plusDays(2)) // terça ficou sem treino
        assertEquals(1, ProgressCalculator.streak(state, student, MONDAY.plusDays(3)))
    }

    @Test
    fun `totais do historico`() {
        val state = empty
            .withCompletedDay(MONDAY)
            .withExercise(MONDAY.plusDays(1), workoutB, workoutB.exercises[0])

        assertEquals(2, ProgressCalculator.completedWorkouts(state, student)) // terça tem 1 item só
        assertEquals(3, ProgressCalculator.completedExercises(state, student))
        assertEquals(2, ProgressCalculator.activeDaysThisWeek(state, student, MONDAY))
    }
}
