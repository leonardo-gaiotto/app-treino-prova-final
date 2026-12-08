package com.leonardo.apptreino.data

import com.leonardo.apptreino.TestData
import com.leonardo.apptreino.TestData.MONDAY
import com.leonardo.apptreino.TestData.STUDENT_ID
import com.leonardo.apptreino.appScope
import com.leonardo.apptreino.data.local.JsonFileStore
import com.leonardo.apptreino.data.model.SetLog
import com.leonardo.apptreino.data.model.Workout
import com.leonardo.apptreino.data.serialization.AppJson
import com.leonardo.apptreino.readyRepository
import com.leonardo.apptreino.realSeed
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate

/** Carregamento assíncrono, estados de erro, alterações e gravação do repositório. */
class GymRepositoryTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val today: LocalDate = LocalDate.of(2026, 12, 7)

    /** Repositório com os arquivos reais de assets e o arquivo salvo em [file]. */
    private fun TestScope.repository(file: File = File(temp.root, "data/gym_data.json"), minLoadingMillis: Long = 0) =
        GymRepository(
            seed = realSeed,
            store = JsonFileStore(file, GymSnapshot.serializer(), AppJson, StandardTestDispatcher(testScheduler)),
            scope = appScope(),
            clock = { today },
            minLoadingMillis = minLoadingMillis,
        )

    // ------------------------------------------------------------------ Carregamento

    @Test
    fun `primeira execucao mostra carregando e depois cria os dados de demonstracao`() = runTest {
        val file = File(temp.root, "data/gym_data.json")
        val repository = repository(file, minLoadingMillis = 700)
        repository.load()

        advanceTimeBy(500)
        assertEquals(DataStatus.Loading, repository.status.value)

        advanceUntilIdle()
        assertEquals(DataStatus.Ready, repository.status.value)
        assertEquals(5, repository.state.value.students.size)
        assertEquals(29, repository.state.value.catalog.size)
        assertTrue("os dados de demonstração devem ser gravados", file.exists())
    }

    @Test
    fun `alteracoes sao gravadas e lidas de novo ao reabrir o app`() = runTest {
        val file = File(temp.root, "gym_data.json")
        val first = repository(file)
        first.load()
        advanceUntilIdle()
        val student = TestData.student.copy(id = "novo", workouts = emptyList())
        first.addStudent(student)
        advanceUntilIdle()

        val reopened = repository(file)
        reopened.load()
        advanceUntilIdle()
        assertEquals(DataStatus.Ready, reopened.status.value)
        assertEquals(student, reopened.state.value.student("novo"))
    }

    @Test
    fun `arquivo corrompido leva ao estado de erro e restaurar a demonstracao resolve`() = runTest {
        val file = File(temp.root, "gym_data.json").apply { writeText("{ isto não é JSON") }
        val repository = repository(file)
        repository.load()
        advanceUntilIdle()
        assertEquals(DataStatus.Failed(LoadError.CORRUPTED_DATA), repository.status.value)

        repository.resetToDemo()
        advanceUntilIdle()
        assertEquals(DataStatus.Ready, repository.status.value)
    }

    @Test
    fun `versao de dados mais nova que o app e tratada como dados invalidos`() = runTest {
        val file = File(temp.root, "gym_data.json")
            .apply { writeText("""{"schemaVersion":99,"students":[],"exerciseLogs":[],"cardioLogs":[]}""") }
        val repository = repository(file)
        repository.load()
        advanceUntilIdle()
        assertEquals(DataStatus.Failed(LoadError.CORRUPTED_DATA), repository.status.value)
    }

    @Test
    fun `erro simulado e tentar novamente`() = runTest {
        val repository = repository()
        repository.simulateLoadFailure()
        advanceUntilIdle()
        assertEquals(DataStatus.Failed(LoadError.SIMULATED), repository.status.value)

        repository.load()
        advanceUntilIdle()
        assertEquals(DataStatus.Ready, repository.status.value)
    }

    @Test
    fun `nada e alterado enquanto os dados nao estao prontos`() = runTest {
        val repository = repository()
        repository.addStudent(TestData.student)
        assertTrue(repository.state.value.students.isEmpty())
    }

    // ------------------------------------------------------------------ Alterações

    @Test
    fun `registrar e desfazer series`() = runTest {
        val repository = readyRepository(temp.root)
        val exercise = TestData.workoutA.exercises[0]

        repository.logSet(STUDENT_ID, MONDAY, "a", exercise, 0, SetLog(10, 42.5))
        repository.logSet(STUDENT_ID, MONDAY, "a", exercise, 1, SetLog(9, 42.5))
        repository.logSet(STUDENT_ID, MONDAY, "a", exercise, 7, SetLog(9, 42.5)) // série inexistente
        assertEquals(setOf(0, 1), repository.state.value.exerciseLog(STUDENT_ID, MONDAY, exercise.id)?.sets?.keys)

        repository.removeSetLog(STUDENT_ID, MONDAY, exercise.id, 0)
        repository.removeSetLog(STUDENT_ID, MONDAY, exercise.id, 1)
        assertNull("sem séries o registro some", repository.state.value.exerciseLog(STUDENT_ID, MONDAY, exercise.id))
    }

    @Test
    fun `concluir exercicio preserva as series ja registradas`() = runTest {
        val repository = readyRepository(temp.root)
        val exercise = TestData.workoutA.exercises[0]
        repository.logSet(STUDENT_ID, MONDAY, "a", exercise, 0, SetLog(12, 50.0))

        repository.completeExercise(STUDENT_ID, MONDAY, "a", exercise) { SetLog(8, 40.0) }

        val sets = repository.state.value.exerciseLog(STUDENT_ID, MONDAY, exercise.id)?.sets.orEmpty()
        assertEquals(3, sets.size)
        assertEquals(SetLog(12, 50.0), sets[0])
        assertEquals(SetLog(8, 40.0), sets[2])
    }

    @Test
    fun `reiniciar o dia apaga so os registros daquele dia`() = runTest {
        val repository = readyRepository(temp.root)
        val workout = TestData.workoutA
        repository.completeExercise(STUDENT_ID, MONDAY, workout.id, workout.exercises[0]) { SetLog(10, 40.0) }
        repository.toggleCardio(STUDENT_ID, MONDAY, workout.cardio[0].id)
        repository.completeExercise(STUDENT_ID, MONDAY.plusDays(2), workout.id, workout.exercises[0]) { SetLog(10, 40.0) }

        repository.clearDay(STUDENT_ID, MONDAY)

        val state = repository.state.value
        assertNull(state.exerciseLog(STUDENT_ID, MONDAY, workout.exercises[0].id))
        assertFalse(state.isCardioDone(STUDENT_ID, MONDAY, workout.cardio[0].id))
        assertEquals(1, state.exerciseLogs.size)
    }

    @Test
    fun `criar, editar e excluir treino`() = runTest {
        val repository = readyRepository(temp.root)
        val newWorkout = Workout("c", "Pernas", setOf(DayOfWeek.FRIDAY), listOf(TestData.exercise("c1")))

        repository.saveWorkout(STUDENT_ID, newWorkout)
        assertEquals(3, repository.state.value.student(STUDENT_ID)?.workouts?.size)

        repository.saveWorkout(STUDENT_ID, newWorkout.copy(name = "Pernas e glúteos"))
        assertEquals("Pernas e glúteos", repository.state.value.student(STUDENT_ID)?.findWorkout("c")?.name)

        repository.deleteWorkout(STUDENT_ID, "c")
        assertNull(repository.state.value.student(STUDENT_ID)?.findWorkout("c"))
    }

    // ------------------------------------------------------------------ Gravação

    @Test
    fun `varias alteracoes seguidas viram uma unica gravacao depois do intervalo`() = runTest {
        val repository = readyRepository(temp.root)
        val file = File(temp.root, "gym_data.json")
        val before = file.readText()
        val exercise = TestData.workoutA.exercises[0]

        repository.logSet(STUDENT_ID, MONDAY, "a", exercise, 0, SetLog(10, 40.0))
        advanceTimeBy(GymRepository.DEFAULT_SAVE_DEBOUNCE_MS / 2)
        repository.logSet(STUDENT_ID, MONDAY, "a", exercise, 1, SetLog(10, 40.0))
        advanceTimeBy(GymRepository.DEFAULT_SAVE_DEBOUNCE_MS / 2)
        runCurrent()
        assertEquals("ainda dentro do intervalo: nada gravado", before, file.readText())

        advanceUntilIdle()
        val saved = AppJson.decodeFromString(GymSnapshot.serializer(), file.readText())
        assertEquals(setOf(0, 1), saved.exerciseLogs.single().sets.keys)
    }

    @Test
    fun `falha ao gravar avisa a interface`() = runTest {
        // O "diretório" do arquivo é, na verdade, um arquivo comum: a gravação falha.
        val blocker = temp.newFile("bloqueio")
        val repository = repository(File(blocker, "gym_data.json"))
        val events = mutableListOf<RepositoryEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.events.collect { events += it } }

        repository.load()
        advanceUntilIdle()

        assertEquals(DataStatus.Ready, repository.status.value) // os dados continuam em memória
        assertEquals(listOf(RepositoryEvent.SaveFailed), events)
    }
}
