package com.leonardo.apptreino.data

import com.leonardo.apptreino.data.local.JsonFileStore
import com.leonardo.apptreino.data.local.SeedDataSource
import com.leonardo.apptreino.data.model.CardioLogKey
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.ExerciseLog
import com.leonardo.apptreino.data.model.ExerciseLogKey
import com.leonardo.apptreino.data.model.PrescribedExercise
import com.leonardo.apptreino.data.model.SetLog
import com.leonardo.apptreino.data.model.Student
import com.leonardo.apptreino.data.model.Workout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalDate
import java.util.UUID

/** Situação do carregamento dos dados (operação assíncrona feita com coroutines). */
sealed interface DataStatus {
    /** Lendo os arquivos JSON. */
    data object Loading : DataStatus

    /** Dados prontos em [GymRepository.state]. */
    data object Ready : DataStatus

    /** Não foi possível carregar: a tela de erro oferece "Tentar novamente". */
    data class Failed(val error: LoadError) : DataStatus
}

/** Motivos de falha no carregamento. */
enum class LoadError {
    /** O JSON salvo está inválido (ex.: arquivo editado ou truncado). */
    CORRUPTED_DATA,

    /** Erro de leitura do armazenamento. */
    READ_FAILED,

    /** Falha provocada de propósito pelo Perfil, para demonstrar a tela de erro. */
    SIMULATED,
}

/** Avisos pontuais para a interface (mostrados em Snackbar). */
sealed interface RepositoryEvent {
    data object SaveFailed : RepositoryEvent
}

/**
 * Repositório ÚNICO e compartilhado por todas as telas (aluno e coach).
 *
 * **Carregamento assíncrono (coroutines):** [load] lê o catálogo de `assets/data/catalog.json`
 * e os dados salvos em `gym_data.json`. Na primeira execução não há arquivo salvo, então os
 * dados de demonstração são montados a partir de `assets/data/students.json` e gravados.
 * O andamento é publicado em [status]: Loading → Ready ou Failed.
 *
 * **Estado em memória:** [state] é um [StateFlow] de [GymState]. Cada alteração cria um NOVO
 * estado (os modelos são imutáveis) e todas as telas que observam o fluxo são atualizadas na
 * hora. Por isso o que o coach muda no treino do Leonardo aparece imediatamente na aba "Hoje",
 * e o que o Leonardo registra aparece na evolução dele no painel do coach.
 *
 * **Persistência:** depois de cada alteração o estado é gravado em JSON (kotlinx.serialization),
 * com um pequeno atraso para juntar várias alterações seguidas numa única gravação.
 */
class GymRepository(
    private val seed: SeedDataSource,
    private val store: JsonFileStore<GymSnapshot>,
    private val scope: CoroutineScope,
    private val clock: () -> LocalDate = LocalDate::now,
    /** Tempo mínimo da tela de carregamento, para ela não "piscar" (0 nos testes). */
    private val minLoadingMillis: Long = 0L,
    private val saveDebounceMillis: Long = DEFAULT_SAVE_DEBOUNCE_MS,
) {

    private val _status = MutableStateFlow<DataStatus>(DataStatus.Loading)
    val status: StateFlow<DataStatus> = _status.asStateFlow()

    private val _state = MutableStateFlow(GymState.EMPTY)
    val state: StateFlow<GymState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<RepositoryEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<RepositoryEvent> = _events.asSharedFlow()

    private var loadJob: Job? = null
    private var saveJob: Job? = null
    private var failNextLoad = false

    // ------------------------------------------------------------------ Carregamento

    /** Carrega (ou recarrega) os dados salvos. */
    fun load() = startLoading { catalog ->
        val saved = store.read()
        when {
            saved == null -> createDemoData(catalog)
            saved.schemaVersion > GymSnapshot.CURRENT_VERSION ->
                throw IllegalArgumentException("Versão de dados desconhecida: ${saved.schemaVersion}")
            else -> saved.toState(catalog)
        }
    }

    /** Apaga os dados salvos e volta ao estado de demonstração. */
    fun resetToDemo() = startLoading { catalog ->
        store.delete()
        createDemoData(catalog)
    }

    /** Faz o próximo carregamento falhar e recarrega (demonstra a tela de erro). */
    fun simulateLoadFailure() {
        failNextLoad = true
        load()
    }

    private fun startLoading(produce: suspend (catalog: List<CatalogExercise>) -> GymState) {
        loadJob?.cancel()
        saveJob?.cancel()
        _status.value = DataStatus.Loading
        loadJob = scope.launch {
            _status.value = runLoading(produce)
        }
    }

    private suspend fun runLoading(produce: suspend (List<CatalogExercise>) -> GymState): DataStatus {
        return try {
            delay(minLoadingMillis)
            if (failNextLoad) {
                failNextLoad = false
                return DataStatus.Failed(LoadError.SIMULATED)
            }
            _state.value = produce(seed.loadCatalog())
            DataStatus.Ready
        } catch (e: CancellationException) {
            throw e
        } catch (_: IllegalArgumentException) {
            // SerializationException também é uma IllegalArgumentException: JSON inválido.
            DataStatus.Failed(LoadError.CORRUPTED_DATA)
        } catch (_: IOException) {
            DataStatus.Failed(LoadError.READ_FAILED)
        }
    }

    /** Monta os dados de demonstração e já grava no aparelho. */
    private suspend fun createDemoData(catalog: List<CatalogExercise>): GymState {
        val demo = DemoDataFactory.create(catalog, seed.loadStudents(), clock())
        writeSafely(demo)
        return demo
    }

    // ------------------------------------------------------------------ Alunos

    fun addStudent(student: Student) = mutate { it.copy(students = it.students + student) }

    // ------------------------------------------------------------------ Treinos

    /** Cria o treino ou substitui o existente com o mesmo ID. */
    fun saveWorkout(studentId: String, workout: Workout) = updateStudent(studentId) { student ->
        val exists = student.workouts.any { it.id == workout.id }
        student.copy(
            workouts = if (exists) {
                student.workouts.map { if (it.id == workout.id) workout else it }
            } else {
                student.workouts + workout
            },
        )
    }

    fun deleteWorkout(studentId: String, workoutId: String) = updateStudent(studentId) { student ->
        student.copy(workouts = student.workouts.filterNot { it.id == workoutId })
    }

    // ------------------------------------------------------------------ Registro do aluno

    /** Registra (ou atualiza) uma série de um exercício. Índices fora do exercício são ignorados. */
    fun logSet(
        studentId: String,
        date: LocalDate,
        workoutId: String,
        exercise: PrescribedExercise,
        setIndex: Int,
        setLog: SetLog,
    ) {
        if (setIndex !in 0 until exercise.sets) return
        val key = ExerciseLogKey(studentId, date, exercise.id)
        mutate { state ->
            val current = state.exerciseLogs[key]
            val updated = ExerciseLog(
                key = key,
                workoutId = workoutId,
                catalogId = exercise.catalogId,
                sets = current?.sets.orEmpty() + (setIndex to setLog),
            )
            state.copy(exerciseLogs = state.exerciseLogs + (key to updated))
        }
    }

    /** Desfaz o registro de uma série. */
    fun removeSetLog(studentId: String, date: LocalDate, prescribedId: String, setIndex: Int) {
        val key = ExerciseLogKey(studentId, date, prescribedId)
        mutate { state ->
            val current = state.exerciseLogs[key] ?: return@mutate state
            val remaining = current.sets - setIndex
            state.copy(
                exerciseLogs = if (remaining.isEmpty()) {
                    state.exerciseLogs - key
                } else {
                    state.exerciseLogs + (key to current.copy(sets = remaining))
                },
            )
        }
    }

    /** Registra de uma vez todas as séries que faltam, com os valores informados. */
    fun completeExercise(
        studentId: String,
        date: LocalDate,
        workoutId: String,
        exercise: PrescribedExercise,
        valuesFor: (setIndex: Int) -> SetLog,
    ) {
        val key = ExerciseLogKey(studentId, date, exercise.id)
        mutate { state ->
            val current = state.exerciseLogs[key]?.sets.orEmpty()
            val allSets = (0 until exercise.sets).associateWith { current[it] ?: valuesFor(it) }
            val log = ExerciseLog(key, workoutId, exercise.catalogId, allSets)
            state.copy(exerciseLogs = state.exerciseLogs + (key to log))
        }
    }

    /** Apaga todas as séries registradas de um exercício no dia. */
    fun clearExercise(studentId: String, date: LocalDate, prescribedId: String) = mutate {
        it.copy(exerciseLogs = it.exerciseLogs - ExerciseLogKey(studentId, date, prescribedId))
    }

    fun toggleCardio(studentId: String, date: LocalDate, cardioId: String) {
        val key = CardioLogKey(studentId, date, cardioId)
        mutate { state ->
            state.copy(cardioLogs = if (key in state.cardioLogs) state.cardioLogs - key else state.cardioLogs + key)
        }
    }

    /** Desmarca tudo o que o aluno fez em um dia (botão "Reiniciar treino"). */
    fun clearDay(studentId: String, date: LocalDate) = mutate { state ->
        state.copy(
            exerciseLogs = state.exerciseLogs.filterKeys { !(it.studentId == studentId && it.date == date) },
            cardioLogs = state.cardioLogs.filterNot { it.studentId == studentId && it.date == date }.toSet(),
        )
    }

    // ------------------------------------------------------------------ Gravação

    /** Aplica a alteração (só com os dados prontos) e agenda a gravação em disco. */
    private fun mutate(transform: (GymState) -> GymState) {
        if (_status.value != DataStatus.Ready) return
        _state.update(transform)
        scheduleSave()
    }

    private fun updateStudent(studentId: String, transform: (Student) -> Student) = mutate { state ->
        state.copy(students = state.students.map { if (it.id == studentId) transform(it) else it })
    }

    /** Junta alterações seguidas (ex.: tocar várias vezes no +) numa única gravação. */
    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(saveDebounceMillis)
            writeSafely(_state.value)
        }
    }

    private suspend fun writeSafely(state: GymState) {
        try {
            store.write(state.toSnapshot())
        } catch (_: IOException) {
            // Os dados continuam em memória; a interface avisa o usuário.
            _events.tryEmit(RepositoryEvent.SaveFailed)
        }
    }

    companion object {
        const val DEFAULT_SAVE_DEBOUNCE_MS = 400L

        /** Gera IDs únicos para alunos, treinos, exercícios e cardios criados pelo coach. */
        fun newId(): String = UUID.randomUUID().toString()
    }
}
