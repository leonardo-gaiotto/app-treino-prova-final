package com.leonardo.apptreino.ui

import androidx.lifecycle.SavedStateHandle
import com.leonardo.apptreino.MainDispatcherRule
import com.leonardo.apptreino.R
import com.leonardo.apptreino.TestData
import com.leonardo.apptreino.TestData.MONDAY
import com.leonardo.apptreino.TestData.STUDENT_ID
import com.leonardo.apptreino.data.DemoDataFactory
import com.leonardo.apptreino.data.model.Goal
import com.leonardo.apptreino.data.model.Load
import com.leonardo.apptreino.data.model.MuscleGroup
import com.leonardo.apptreino.domain.StudentField
import com.leonardo.apptreino.domain.WorkoutError
import com.leonardo.apptreino.readyRepository
import com.leonardo.apptreino.ui.catalog.ExerciseCatalogViewModel
import com.leonardo.apptreino.ui.editor.EditorSheet
import com.leonardo.apptreino.ui.editor.WorkoutEditorViewModel
import com.leonardo.apptreino.ui.exercise.ExerciseDetailViewModel
import com.leonardo.apptreino.ui.studentform.StudentFormViewModel
import com.leonardo.apptreino.ui.students.StudentsViewModel
import com.leonardo.apptreino.withExercise
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.DayOfWeek

/** ViewModels: estado da tela e resposta às ações do usuário. */
class ViewModelsTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @get:Rule
    val temp = TemporaryFolder()

    /** Mantém o fluxo "ativo", como faz a tela ao observar o estado. */
    private fun <T> TestScope.observe(flow: StateFlow<T>): StateFlow<T> {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
        return flow
    }

    // ------------------------------------------------------------------ Detalhe do exercício

    /** No modo Aluno o app mostra o aluno com o ID do Leonardo. */
    private val leonardo = TestData.student.copy(id = DemoDataFactory.LEONARDO_ID)
    private val studentState = TestData.emptyState().copy(students = listOf(leonardo))
    private val bench = TestData.workoutA.exercises[0]

    @Test
    fun `detalhe comeca com o que o coach passou e ajusta o rascunho`() = runTest {
        val repository = readyRepository(temp.root, studentState)
        val viewModel = ExerciseDetailViewModel(bench.id, MONDAY, repository)
        val state = observe(viewModel.uiState)

        assertEquals(listOf(10, 10, 10), state.value?.sets?.map { it.reps }) // alvo = máximo da faixa 8–10
        viewModel.changeReps(0, +1)
        viewModel.changeLoad(0, +1)

        val first = state.value?.sets?.first()
        assertEquals(11, first?.reps)
        assertEquals(41.0, first?.loadKg ?: 0.0, 0.001)
        assertFalse("rascunho ainda não registrado", first?.isRegistered ?: true)
        assertTrue(repository.state.value.exerciseLogs.isEmpty())
    }

    @Test
    fun `registrar todas as series conclui o exercicio e o botao principal desfaz`() = runTest {
        val repository = readyRepository(temp.root, studentState)
        val viewModel = ExerciseDetailViewModel(bench.id, MONDAY, repository)
        val state = observe(viewModel.uiState)

        viewModel.changeLoad(0, +1)
        viewModel.toggleSet(0)
        assertEquals(1, state.value?.registeredSets)
        assertEquals(41.0, repository.state.value.exerciseLog(leonardo.id, MONDAY, bench.id)?.sets?.get(0)?.loadKg ?: 0.0, 0.001)

        viewModel.toggleAll()
        assertTrue(state.value?.isDone ?: false)

        viewModel.toggleAll()
        assertEquals(0, state.value?.registeredSets)
    }

    @Test
    fun `exercicio removido pelo coach deixa o estado nulo`() = runTest {
        val repository = readyRepository(temp.root, studentState)
        val viewModel = ExerciseDetailViewModel("nao_existe", MONDAY, repository)
        assertNull(observe(viewModel.uiState).value)
    }

    // ------------------------------------------------------------------ Lista de alunos

    @Test
    fun `busca de alunos ignora acentos e diferencia lista vazia de busca vazia`() = runTest {
        val others = listOf(
            TestData.student.copy(id = "1", name = "Ana Júlia"),
            TestData.student.copy(id = "2", name = "Bruno Lima"),
        )
        val repository = readyRepository(temp.root, TestData.emptyState().copy(students = others))
        val viewModel = StudentsViewModel(repository) { MONDAY }
        val state = observe(viewModel.uiState)

        viewModel.search("julia")
        assertEquals(listOf("Ana Júlia"), state.value.students.map { it.name })

        viewModel.search("zzz")
        assertTrue(state.value.isSearchEmpty)
        assertFalse(state.value.hasNoStudents)
    }

    // ------------------------------------------------------------------ Cadastro de aluno

    @Test
    fun `cadastro so mostra erros depois de tentar salvar e cadastra quando valido`() = runTest {
        val repository = readyRepository(temp.root)
        val viewModel = StudentFormViewModel(repository)

        assertTrue(viewModel.uiState.value.errors.isEmpty())
        assertNull(viewModel.save())
        assertEquals(R.string.error_required, viewModel.uiState.value.errors[StudentField.NAME])

        viewModel.update { it.copy(name = "Carla Dias", goal = Goal.STRENGTH, age = "28", weight = "61,5", height = "165") }
        assertNotNull(viewModel.uiState.value.bmi)
        val saved = viewModel.save()
        assertNotNull(saved)
        assertEquals(2, repository.state.value.students.size)
    }

    // ------------------------------------------------------------------ Catálogo

    @Test
    fun `catalogo filtra por grupo e tocar de novo no grupo volta para todos`() = runTest {
        val repository = readyRepository(temp.root)
        val viewModel = ExerciseCatalogViewModel(repository)
        val state = observe(viewModel.uiState)

        viewModel.selectGroup(MuscleGroup.BACK)
        assertEquals(listOf("lat_pulldown", "pull_up"), state.value.results.map { it.id })

        viewModel.selectGroup(MuscleGroup.BACK)
        assertNull(state.value.group)
        assertEquals(TestData.catalog.size, state.value.results.size)

        viewModel.search("xyz")
        assertTrue(state.value.isEmpty)
        viewModel.clearFilters()
        assertFalse(state.value.hasFilters)
    }

    // ------------------------------------------------------------------ Editor de treino

    @Test
    fun `editor novo valida, recebe exercicio do catalogo e salva`() = runTest {
        val repository = readyRepository(temp.root)
        val viewModel = WorkoutEditorViewModel(SavedStateHandle(), STUDENT_ID, null, repository)
        val state = observe(viewModel.uiState)

        // Segunda e terça já são dos treinos A e B.
        assertEquals(mapOf(DayOfWeek.MONDAY to 'A', DayOfWeek.TUESDAY to 'B', DayOfWeek.WEDNESDAY to 'A'), state.value?.takenDays)

        assertFalse(viewModel.save())
        assertEquals(setOf(WorkoutError.NAME_REQUIRED, WorkoutError.DAYS_REQUIRED, WorkoutError.EMPTY), state.value?.errors)

        viewModel.setName("Pernas")
        viewModel.toggleDay(DayOfWeek.FRIDAY)
        viewModel.onExercisePicked("plank")
        val sheet = state.value?.sheet as? EditorSheet.Prescription
        assertNotNull(sheet)
        assertTrue("prancha é isométrica", sheet?.input?.isIsometric ?: false)

        viewModel.updatePrescription { it.copy(sets = "") }
        viewModel.confirmPrescription()
        assertTrue((state.value?.sheet as? EditorSheet.Prescription)?.errors?.isNotEmpty() ?: false)

        viewModel.updatePrescription { it.copy(sets = "3") }
        viewModel.confirmPrescription()
        assertNull(state.value?.sheet)
        assertEquals(Load.BodyWeight, state.value?.draft?.exercises?.single()?.load)

        assertTrue(viewModel.save())
        val saved = repository.state.value.student(STUDENT_ID)?.workoutFor(DayOfWeek.FRIDAY)
        assertEquals("Pernas", saved?.name)
    }

    @Test
    fun `editar treino existente reordena e detecta mudancas`() = runTest {
        val repository = readyRepository(temp.root)
        val viewModel = WorkoutEditorViewModel(SavedStateHandle(), STUDENT_ID, "a", repository)
        val state = observe(viewModel.uiState)
        assertFalse(state.value?.hasChanges ?: true)

        viewModel.moveExercise("a2", -1)
        assertEquals(listOf("a2", "a1"), state.value?.draft?.exercises?.map { it.id })
        assertTrue(state.value?.hasChanges ?: false)

        viewModel.moveExercise("a2", -1) // já é o primeiro: nada muda
        assertEquals(listOf("a2", "a1"), state.value?.draft?.exercises?.map { it.id })
    }

    @Test
    fun `rascunho do editor e restaurado do SavedStateHandle`() = runTest {
        val repository = readyRepository(temp.root)
        val handle = SavedStateHandle()
        WorkoutEditorViewModel(handle, STUDENT_ID, null, repository).setName("Rascunho salvo")

        // Simula o Android recriando o ViewModel depois de encerrar o processo.
        val recreated = WorkoutEditorViewModel(handle, STUDENT_ID, null, repository)
        assertEquals("Rascunho salvo", observe(recreated.uiState).value?.draft?.name)
    }

    @Test
    fun `treino inexistente deixa o editor nulo`() = runTest {
        val repository = readyRepository(temp.root, TestData.emptyState().withExercise(MONDAY, TestData.workoutA, bench))
        val viewModel = WorkoutEditorViewModel(SavedStateHandle(), STUDENT_ID, "nao_existe", repository)
        assertNull(observe(viewModel.uiState).value)
    }
}
