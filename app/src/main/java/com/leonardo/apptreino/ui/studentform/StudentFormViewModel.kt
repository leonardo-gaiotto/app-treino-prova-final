package com.leonardo.apptreino.ui.studentform

import androidx.lifecycle.ViewModel
import com.leonardo.apptreino.data.GymRepository
import com.leonardo.apptreino.data.model.Student
import com.leonardo.apptreino.domain.StudentField
import com.leonardo.apptreino.domain.StudentInput
import com.leonardo.apptreino.domain.StudentValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado do formulário de cadastro de aluno. */
data class StudentFormUiState(
    val input: StudentInput = StudentInput(),
    /** Os erros só aparecem depois da primeira tentativa de salvar. */
    val showErrors: Boolean = false,
) {
    val errors: Map<StudentField, Int> get() = if (showErrors) StudentValidator.validate(input) else emptyMap()

    /** O usuário já digitou algo? (para perguntar antes de descartar) */
    val hasChanges: Boolean get() = input != StudentInput()

    /** IMC calculado enquanto o coach digita; `null` até peso e altura serem válidos. */
    val bmi: Double? get() {
        val weight = input.weight.trim().replace(',', '.').toDoubleOrNull() ?: return null
        val heightCm = input.height.trim().toIntOrNull() ?: return null
        if (weight !in StudentValidator.WEIGHT_RANGE || heightCm !in StudentValidator.HEIGHT_RANGE) return null
        val meters = heightCm / CM_PER_METER
        return weight / (meters * meters)
    }

    private companion object {
        const val CM_PER_METER = 100.0
    }
}

/** ViewModel do cadastro de aluno (modo Coach). */
class StudentFormViewModel(private val repository: GymRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentFormUiState())
    val uiState: StateFlow<StudentFormUiState> = _uiState.asStateFlow()

    /** Atualiza um ou mais campos do formulário. */
    fun update(transform: (StudentInput) -> StudentInput) {
        _uiState.update { it.copy(input = transform(it.input)) }
    }

    /**
     * Valida e cadastra o aluno.
     * @return o aluno cadastrado, ou `null` se houver campos inválidos (os erros passam a aparecer).
     */
    fun save(): Student? {
        val student = StudentValidator.toStudent(_uiState.value.input, GymRepository.newId())
        if (student == null) {
            _uiState.update { it.copy(showErrors = true) }
            return null
        }
        repository.addStudent(student)
        return student
    }
}
