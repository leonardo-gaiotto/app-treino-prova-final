package com.leonardo.apptreino.domain

import com.leonardo.apptreino.TestData
import com.leonardo.apptreino.TestData.MONDAY
import com.leonardo.apptreino.TestData.STUDENT_ID
import com.leonardo.apptreino.data.GymState
import com.leonardo.apptreino.data.model.SetLog
import com.leonardo.apptreino.withExercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EvolutionCalculatorTest {

    private val workout = TestData.workoutA
    private val bench = workout.exercises[0]

    /** Registra uma sessão do supino com a carga informada (3 séries). */
    private fun GymState.session(daysAfterMonday: Long, load: Double, reps: Int = 10): GymState =
        withExercise(MONDAY.plusDays(daysAfterMonday), workout, bench, setLog = SetLog(reps, load))

    private fun catalog(id: String) = TestData.catalog.first { it.id == id }

    @Test
    fun `metrica depende do tipo de exercicio`() {
        assertEquals(EvolutionMetric.LOAD, EvolutionCalculator.metricOf(catalog("bench_press")))
        assertEquals(EvolutionMetric.REPS, EvolutionCalculator.metricOf(catalog("pull_up")))
        assertEquals(EvolutionMetric.SECONDS, EvolutionCalculator.metricOf(catalog("plank")))
    }

    @Test
    fun `sessoes ficam em ordem cronologica com a maior carga de cada uma`() {
        val state = TestData.emptyState().session(14, 44.0).session(0, 40.0).session(7, 42.0)

        val evolution = EvolutionCalculator.evolutionOf(state, STUDENT_ID, "bench_press")
        assertNotNull(evolution)
        evolution ?: return
        assertEquals(listOf(40.0, 42.0, 44.0), evolution.sessions.map { it.value })
        assertEquals(4.0, evolution.totalChange, 0.001)
        assertEquals(2.0, evolution.lastChange, 0.001)
        assertEquals(Trend.UP, evolution.trend)
    }

    @Test
    fun `queda de carga aparece como tendencia de baixa`() {
        val state = TestData.emptyState().session(0, 42.0).session(7, 40.0)

        val evolution = EvolutionCalculator.evolutionOf(state, STUDENT_ID, "bench_press")
        assertNotNull(evolution)
        evolution ?: return
        assertEquals(Trend.DOWN, evolution.trend)
        assertEquals(Trend.STABLE, evolution.trendOfSession(0))
        assertEquals(Trend.DOWN, evolution.trendOfSession(1))
    }

    @Test
    fun `lista so os exercicios que o aluno ja registrou`() {
        val state = TestData.emptyState().session(0, 40.0)
        val evolutions = EvolutionCalculator.evolutionsFor(state, STUDENT_ID)
        assertEquals(listOf("bench_press"), evolutions.map { it.exercise.id })
    }

    @Test
    fun `sem registros ou exercicio fora do catalogo nao ha evolucao`() {
        assertNull(EvolutionCalculator.evolutionOf(TestData.emptyState(), STUDENT_ID, "bench_press"))
        assertNull(EvolutionCalculator.evolutionOf(TestData.emptyState(), STUDENT_ID, "nao_existe"))
    }
}
