package com.leonardo.apptreino.data

import com.leonardo.apptreino.data.local.SeedDataSource
import com.leonardo.apptreino.data.model.Reps
import com.leonardo.apptreino.data.serialization.AppJson
import com.leonardo.apptreino.domain.ProgressCalculator
import com.leonardo.apptreino.ui.components.YouTube
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * Confere os arquivos REAIS de `src/main/assets/data` (catálogo e alunos de demonstração)
 * e a geração do histórico de demonstração.
 */
class SeedDataTest {

    private val seed = SeedDataSource({ path -> File("src/main/assets", path).readText() }, AppJson)
    private val today: LocalDate = LocalDate.of(2026, 12, 7)

    @Test
    fun `catalogo tem IDs unicos, passos e video valido`() = runTest {
        val catalog = seed.loadCatalog()
        assertEquals(29, catalog.size)
        assertEquals(catalog.size, catalog.map { it.id }.toSet().size)
        catalog.forEach { exercise ->
            assertTrue(exercise.id, exercise.steps.isNotEmpty())
            assertTrue(exercise.id, exercise.commonMistakes.isNotEmpty())
            assertTrue(exercise.id, YouTube.isValidVideoId(exercise.youtubeVideoId))
        }
    }

    @Test
    fun `alunos de demonstracao usam so exercicios do catalogo e um treino por dia`() = runTest {
        val catalogIds = seed.loadCatalog().map { it.id }.toSet()
        val students = seed.loadStudents()
        assertEquals(5, students.size)
        assertNotNull(students.firstOrNull { it.id == DemoDataFactory.LEONARDO_ID })
        students.forEach { student ->
            val days = student.workouts.flatMap { it.days }
            assertEquals(student.name, days.size, days.toSet().size)
            student.workouts.flatMap { it.exercises }.forEach { exercise ->
                assertTrue(exercise.catalogId, exercise.catalogId in catalogIds)
                (exercise.reps as? Reps.Range)?.let { assertTrue(it.min <= it.max) }
            }
        }
    }

    @Test
    fun `historico de demonstracao e deterministico e nao registra dias futuros`() = runTest {
        val catalog = seed.loadCatalog()
        val students = seed.loadStudents()
        val first = DemoDataFactory.create(catalog, students, today)
        val second = DemoDataFactory.create(catalog, students, today)

        assertEquals(first, second)
        assertTrue(first.exerciseLogs.isNotEmpty())
        assertFalse(first.exerciseLogs.keys.any { it.date.isAfter(today) })
        assertFalse(first.cardioLogs.any { it.date.isAfter(today) })
        // Treino de hoje do Leonardo ainda não terminado: o aluno tem o que fazer ao abrir o app.
        val leonardo = first.student(DemoDataFactory.LEONARDO_ID)
        assertNotNull(leonardo)
        leonardo ?: return@runTest
        ProgressCalculator.dayProgress(first, leonardo, today)?.let { assertFalse(it.isComplete) }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `exercicio fora do catalogo e rejeitado`() = runTest {
        DemoDataFactory.create(catalog = emptyList(), students = seed.loadStudents(), today = today)
    }
}
