package com.leonardo.apptreino.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leonardo.apptreino.data.DemoDataFactory
import com.leonardo.apptreino.data.GymRepository
import com.leonardo.apptreino.data.GymState
import com.leonardo.apptreino.data.PreferencesRepository
import com.leonardo.apptreino.data.model.AppMode
import com.leonardo.apptreino.data.model.SetLog
import com.leonardo.apptreino.data.model.Student
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

/**
 * ViewModel da tela principal (abas Hoje, Semana e Perfil).
 *
 * - Sobrevive à rotação de tela; o dia selecionado fica no [SavedStateHandle].
 * - No modo Aluno, as telas mostram os dados do Leonardo ([DemoDataFactory.LEONARDO_ID]),
 *   que é um dos alunos do coach: os dois modos leem o MESMO [GymRepository].
 * - Os estados são `null` se o aluno do modo Aluno não existir (ex.: dados inválidos).
 */
class StudentHomeViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: GymRepository,
    private val preferences: PreferencesRepository,
    private val clock: () -> LocalDate = LocalDate::now,
) : ViewModel() {

    private val studentId = DemoDataFactory.LEONARDO_ID

    private val selectedDate: StateFlow<LocalDate> =
        savedStateHandle.getStateFlow(KEY_SELECTED_DATE, clock().toString())
            .map { text -> parseDate(text) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, currentSelectedDate())

    /** Estado da aba "Hoje": recalculado quando muda o dia ou qualquer dado do repositório. */
    val todayState: StateFlow<TodayUiState?> =
        combine(selectedDate, repository.state) { date, state ->
            state.me()?.let { StudentHomeMapper.buildToday(state, it, date, clock()) }
        }.stateIn(viewModelScope, WHILE_SUBSCRIBED, initialToday())

    /** Estado da aba "Semana". */
    val weekState: StateFlow<WeekUiState?> =
        combine(selectedDate, repository.state) { date, state ->
            state.me()?.let { StudentHomeMapper.buildWeek(state, it, date, clock()) }
        }.stateIn(viewModelScope, WHILE_SUBSCRIBED, initialWeek())

    /** Estado da aba "Perfil". */
    val profileState: StateFlow<ProfileUiState?> =
        repository.state.map { state -> state.me()?.let { StudentHomeMapper.buildProfile(state, it, clock()) } }
            .stateIn(viewModelScope, WHILE_SUBSCRIBED, initialProfile())

    // ------------------------------------------------------------------ Ações do aluno

    fun selectDate(date: LocalDate) {
        savedStateHandle[KEY_SELECTED_DATE] = date.toString()
    }

    fun selectToday() = selectDate(clock())

    /** Data em exibição na aba "Hoje" (usada ao abrir o detalhe do exercício). */
    fun currentSelectedDate(): LocalDate = parseDate(savedStateHandle.get<String>(KEY_SELECTED_DATE))

    /**
     * Atalho do check no card: se o exercício não está feito, registra as séries que
     * faltam com os valores que o coach passou; se está feito, apaga o registro.
     */
    fun toggleExercise(item: ExerciseItem) {
        val date = currentSelectedDate()
        val workout = repository.state.value.me()?.workoutFor(date.dayOfWeek) ?: return
        if (item.isDone) {
            repository.clearExercise(studentId, date, item.exercise.id)
        } else {
            val target = item.exercise
            repository.completeExercise(studentId, date, workout.id, target) {
                SetLog(reps = target.targetReps, loadKg = target.load.kilograms)
            }
        }
    }

    fun toggleCardio(cardioId: String) = repository.toggleCardio(studentId, currentSelectedDate(), cardioId)

    fun restartSelectedDay() = repository.clearDay(studentId, currentSelectedDate())

    // ------------------------------------------------------------------ Perfil e preferências

    fun setMode(mode: AppMode) = preferences.setMode(mode)

    fun setDarkTheme(enabled: Boolean) = preferences.setDarkTheme(enabled)

    fun resetDemoData() {
        selectToday()
        repository.resetToDemo()
    }

    fun reloadData() = repository.load()

    fun simulateLoadError() = repository.simulateLoadFailure()

    // ------------------------------------------------------------------ Auxiliares

    private fun parseDate(text: String?): LocalDate =
        text?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: clock()

    private fun GymState.me(): Student? = student(studentId)

    private fun initialToday(): TodayUiState? {
        val state = repository.state.value
        return state.me()?.let { StudentHomeMapper.buildToday(state, it, currentSelectedDate(), clock()) }
    }

    private fun initialWeek(): WeekUiState? {
        val state = repository.state.value
        return state.me()?.let { StudentHomeMapper.buildWeek(state, it, currentSelectedDate(), clock()) }
    }

    private fun initialProfile(): ProfileUiState? {
        val state = repository.state.value
        return state.me()?.let { StudentHomeMapper.buildProfile(state, it, clock()) }
    }

    private companion object {
        const val KEY_SELECTED_DATE = "selected_date"

        /** Mantém a coleta ativa por 5 s após a tela sumir (ex.: rotação), evitando recomputar. */
        val WHILE_SUBSCRIBED = SharingStarted.WhileSubscribed(5_000)
    }
}
