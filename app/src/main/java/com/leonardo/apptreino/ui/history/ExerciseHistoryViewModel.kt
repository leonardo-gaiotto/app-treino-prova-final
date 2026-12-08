package com.leonardo.apptreino.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leonardo.apptreino.data.GymRepository
import com.leonardo.apptreino.data.GymState
import com.leonardo.apptreino.domain.EvolutionCalculator
import com.leonardo.apptreino.domain.ExerciseEvolution
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Estado da tela de histórico: evolução de UM exercício de UM aluno. */
data class ExerciseHistoryUiState(
    val studentName: String,
    val evolution: ExerciseEvolution,
)

/** ViewModel do histórico de cargas de um exercício (modo Coach). */
class ExerciseHistoryViewModel(
    private val studentId: String,
    private val catalogId: String,
    repository: GymRepository,
) : ViewModel() {

    /** `null` se o aluno não existir ou não houver mais registros desse exercício. */
    val uiState: StateFlow<ExerciseHistoryUiState?> = repository.state
        .map { buildState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), buildState(repository.state.value))

    private fun buildState(state: GymState): ExerciseHistoryUiState? {
        val student = state.student(studentId) ?: return null
        val evolution = EvolutionCalculator.evolutionOf(state, studentId, catalogId) ?: return null
        return ExerciseHistoryUiState(studentName = student.name, evolution = evolution)
    }
}
