@file:UseSerializers(DayOfWeekSerializer::class)

package com.leonardo.apptreino.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leonardo.apptreino.data.GymRepository
import com.leonardo.apptreino.data.GymState
import com.leonardo.apptreino.data.model.Cardio
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.Load
import com.leonardo.apptreino.data.model.PrescribedExercise
import com.leonardo.apptreino.data.model.Reps
import com.leonardo.apptreino.data.model.Workout
import com.leonardo.apptreino.data.serialization.AppJson
import com.leonardo.apptreino.data.serialization.DayOfWeekSerializer
import com.leonardo.apptreino.domain.CardioField
import com.leonardo.apptreino.domain.CardioInput
import com.leonardo.apptreino.domain.CardioValidator
import com.leonardo.apptreino.domain.PrescriptionField
import com.leonardo.apptreino.domain.PrescriptionInput
import com.leonardo.apptreino.domain.PrescriptionValidator
import com.leonardo.apptreino.domain.WorkoutError
import com.leonardo.apptreino.domain.WorkoutValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.DayOfWeek

/**
 * Rascunho do treino em edição. É @Serializable: a cada mudança vira JSON e fica guardado
 * no [SavedStateHandle], então nada se perde se o Android encerrar o app em segundo plano.
 */
@Serializable
data class WorkoutDraft(
    val name: String = "",
    val days: Set<DayOfWeek> = emptySet(),
    val exercises: List<PrescribedExercise> = emptyList(),
    val cardio: List<Cardio> = emptyList(),
) {
    companion object {
        fun from(workout: Workout) = WorkoutDraft(workout.name, workout.days, workout.exercises, workout.cardio)
    }
}

/** Folha inferior aberta no editor (no máximo uma por vez). */
sealed interface EditorSheet {

    /** Prescrição de um exercício: novo (vindo do catálogo) ou existente. */
    data class Prescription(
        val catalog: CatalogExercise,
        /** `null` = exercício novo; preenchido = editando um exercício do treino. */
        val editingId: String?,
        val input: PrescriptionInput,
        val showErrors: Boolean = false,
    ) : EditorSheet {
        val errors: Map<PrescriptionField, Int> get() = if (showErrors) PrescriptionValidator.validate(input) else emptyMap()
    }

    /** Cardio: novo ou existente. */
    data class CardioForm(
        val editingId: String?,
        val input: CardioInput,
        val showErrors: Boolean = false,
    ) : EditorSheet {
        val errors: Map<CardioField, Int> get() = if (showErrors) CardioValidator.validate(input) else emptyMap()
    }
}

/** Estado do editor de treino. */
data class WorkoutEditorUiState(
    val isNew: Boolean,
    val studentName: String,
    val draft: WorkoutDraft,
    /** Dias ocupados por OUTROS treinos do aluno → letra do treino. */
    val takenDays: Map<DayOfWeek, Char>,
    val catalog: Map<String, CatalogExercise>,
    /** Erros de validação; só aparecem depois da primeira tentativa de salvar. */
    val errors: Set<WorkoutError>,
    val hasChanges: Boolean,
    val sheet: EditorSheet?,
)

/**
 * ViewModel do editor de treino (criar ou editar), no modo Coach.
 *
 * O treino só é gravado no [GymRepository] ao tocar em "Salvar treino". Até lá, tudo fica no
 * rascunho ([WorkoutDraft]), inclusive o exercício escolhido no catálogo.
 */
class WorkoutEditorViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val studentId: String,
    /** `null` = treino novo. */
    private val workoutId: String?,
    private val repository: GymRepository,
) : ViewModel() {

    /** ID do treino salvo: o existente, ou um novo (guardado para continuar o mesmo após recriar a tela). */
    private val targetId: String = workoutId
        ?: savedStateHandle.get<String>(KEY_NEW_ID)
        ?: GymRepository.newId().also { savedStateHandle[KEY_NEW_ID] = it }

    /** Como o treino estava ao abrir o editor (para saber se houve mudanças). */
    private val original: WorkoutDraft? = repository.state.value.student(studentId)?.let { student ->
        if (workoutId == null) WorkoutDraft() else student.findWorkout(workoutId)?.let(WorkoutDraft::from)
    }

    private val draft = MutableStateFlow(restoreDraft() ?: original ?: WorkoutDraft())
    private val showErrors = MutableStateFlow(false)
    private val sheet = MutableStateFlow<EditorSheet?>(null)

    /** `null` se o aluno ou o treino não existirem mais. */
    val uiState: StateFlow<WorkoutEditorUiState?> =
        combine(repository.state, draft, showErrors, sheet) { state, draft, showErrors, sheet ->
            buildState(state, draft, showErrors, sheet)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            buildState(repository.state.value, draft.value, showErrors.value, sheet.value),
        )

    // ------------------------------------------------------------------ Nome e dias

    fun setName(name: String) = updateDraft { it.copy(name = name.take(MAX_NAME_LENGTH)) }

    fun toggleDay(day: DayOfWeek) = updateDraft {
        it.copy(days = if (day in it.days) it.days - day else it.days + day)
    }

    // ------------------------------------------------------------------ Exercícios

    /** Exercício escolhido no catálogo: abre a prescrição já com valores sugeridos. */
    fun onExercisePicked(catalogId: String) {
        val exercise = repository.state.value.exercise(catalogId) ?: return
        sheet.value = EditorSheet.Prescription(exercise, editingId = null, input = defaultPrescription(exercise))
    }

    fun editExercise(prescribedId: String) {
        val prescribed = draft.value.exercises.firstOrNull { it.id == prescribedId } ?: return
        val exercise = repository.state.value.exercise(prescribed.catalogId) ?: return
        sheet.value = EditorSheet.Prescription(exercise, editingId = prescribed.id, input = prescribed.toInput(exercise))
    }

    fun updatePrescription(transform: (PrescriptionInput) -> PrescriptionInput) = sheet.update { current ->
        if (current is EditorSheet.Prescription) current.copy(input = transform(current.input)) else current
    }

    /** Confirma a prescrição: adiciona ou substitui o exercício. Com erros, eles passam a aparecer. */
    fun confirmPrescription() {
        val current = sheet.value as? EditorSheet.Prescription ?: return
        val prescribed = PrescriptionValidator.toPrescription(
            input = current.input,
            id = current.editingId ?: GymRepository.newId(),
            catalogId = current.catalog.id,
        )
        if (prescribed == null) {
            sheet.value = current.copy(showErrors = true)
            return
        }
        updateDraft { draft ->
            val exists = draft.exercises.any { it.id == prescribed.id }
            draft.copy(
                exercises = if (exists) draft.exercises.map { if (it.id == prescribed.id) prescribed else it } else draft.exercises + prescribed,
            )
        }
        sheet.value = null
    }

    fun removeExercise(prescribedId: String) = updateDraft { draft ->
        draft.copy(exercises = draft.exercises.filterNot { it.id == prescribedId })
    }

    /** Move o exercício uma posição para cima (-1) ou para baixo (+1). */
    fun moveExercise(prescribedId: String, offset: Int) = updateDraft { draft ->
        val from = draft.exercises.indexOfFirst { it.id == prescribedId }
        val to = from + offset
        if (from < 0 || to !in draft.exercises.indices) return@updateDraft draft
        val reordered = draft.exercises.toMutableList().apply { add(to, removeAt(from)) }
        draft.copy(exercises = reordered)
    }

    // ------------------------------------------------------------------ Cardio

    fun addCardio() {
        // Tipo e intensidade começam vazios (null): o coach precisa escolher.
        sheet.value = EditorSheet.CardioForm(editingId = null, input = CardioInput(null, DEFAULT_CARDIO_MINUTES, null, ""))
    }

    fun editCardio(cardioId: String) {
        val cardio = draft.value.cardio.firstOrNull { it.id == cardioId } ?: return
        val input = CardioInput(cardio.type, cardio.durationMinutes.toString(), cardio.intensity, cardio.note.orEmpty())
        sheet.value = EditorSheet.CardioForm(editingId = cardio.id, input = input)
    }

    fun updateCardio(transform: (CardioInput) -> CardioInput) = sheet.update { current ->
        if (current is EditorSheet.CardioForm) current.copy(input = transform(current.input)) else current
    }

    fun confirmCardio() {
        val current = sheet.value as? EditorSheet.CardioForm ?: return
        val cardio = CardioValidator.toCardio(current.input, current.editingId ?: GymRepository.newId())
        if (cardio == null) {
            sheet.value = current.copy(showErrors = true)
            return
        }
        updateDraft { draft ->
            val exists = draft.cardio.any { it.id == cardio.id }
            draft.copy(cardio = if (exists) draft.cardio.map { if (it.id == cardio.id) cardio else it } else draft.cardio + cardio)
        }
        sheet.value = null
    }

    fun removeCardio(cardioId: String) = updateDraft { draft ->
        draft.copy(cardio = draft.cardio.filterNot { it.id == cardioId })
    }

    fun dismissSheet() {
        sheet.value = null
    }

    // ------------------------------------------------------------------ Salvar

    /**
     * Valida e grava o treino.
     * @return `true` se salvou; `false` se há erros (que passam a aparecer na tela).
     */
    fun save(): Boolean {
        val student = repository.state.value.student(studentId) ?: return false
        val current = draft.value
        val errors = WorkoutValidator.validate(
            name = current.name,
            days = current.days,
            exerciseCount = current.exercises.size,
            cardioCount = current.cardio.size,
            workoutId = targetId,
            otherWorkouts = student.workouts,
        )
        if (errors.isNotEmpty()) {
            showErrors.value = true
            return false
        }
        val workout = Workout(
            id = targetId,
            name = current.name.trim(),
            days = current.days,
            exercises = current.exercises,
            cardio = current.cardio,
        )
        repository.saveWorkout(studentId, workout)
        return true
    }

    // ------------------------------------------------------------------ Estado

    private fun updateDraft(transform: (WorkoutDraft) -> WorkoutDraft) {
        draft.update(transform)
        // Serializa o rascunho com kotlinx.serialization para sobreviver à morte do processo.
        savedStateHandle[KEY_DRAFT] = AppJson.encodeToString(WorkoutDraft.serializer(), draft.value)
    }

    private fun restoreDraft(): WorkoutDraft? {
        val json = savedStateHandle.get<String>(KEY_DRAFT) ?: return null
        return try {
            AppJson.decodeFromString(WorkoutDraft.serializer(), json)
        } catch (_: IllegalArgumentException) {
            null // Rascunho inválido: começa do treino salvo.
        }
    }

    private fun buildState(state: GymState, draft: WorkoutDraft, showErrors: Boolean, sheet: EditorSheet?): WorkoutEditorUiState? {
        val student = state.student(studentId) ?: return null
        val original = original ?: return null
        val otherWorkouts = student.workouts.filter { it.id != targetId }
        val takenDays = buildMap {
            otherWorkouts.forEach { workout ->
                val letter = student.letterOf(workout.id) ?: return@forEach
                workout.days.forEach { day -> put(day, letter) }
            }
        }
        val errors = if (showErrors) {
            WorkoutValidator.validate(draft.name, draft.days, draft.exercises.size, draft.cardio.size, targetId, student.workouts)
        } else {
            emptySet()
        }
        return WorkoutEditorUiState(
            isNew = workoutId == null,
            studentName = student.name,
            draft = draft,
            takenDays = takenDays,
            catalog = state.catalog.associateBy { it.id },
            errors = errors,
            hasChanges = draft != original,
            sheet = sheet,
        )
    }

    private companion object {
        const val KEY_DRAFT = "workout_draft"
        const val KEY_NEW_ID = "new_workout_id"
        const val MAX_NAME_LENGTH = 40
        const val DEFAULT_CARDIO_MINUTES = "15"

        /** Sugestão inicial ao adicionar um exercício do catálogo. */
        fun defaultPrescription(exercise: CatalogExercise) = PrescriptionInput(
            sets = "3",
            repsMin = "8",
            repsMax = "12",
            seconds = "30",
            load = if (exercise.isBodyWeight) "" else "10",
            isBodyWeight = exercise.isBodyWeight,
            isPerSide = false,
            rest = if (exercise.isIsometric) "45" else "60",
            note = "",
            isIsometric = exercise.isIsometric,
        )

        /** Converte uma prescrição existente de volta para texto do formulário. */
        fun PrescribedExercise.toInput(exercise: CatalogExercise): PrescriptionInput {
            val range = reps as? Reps.Range
            val duration = reps as? Reps.Duration
            val kilograms = load as? Load.Kilograms
            return PrescriptionInput(
                sets = sets.toString(),
                repsMin = range?.min?.toString() ?: "8",
                repsMax = range?.max?.toString() ?: "12",
                seconds = duration?.seconds?.toString() ?: "30",
                load = kilograms?.value?.toInputText().orEmpty(),
                isBodyWeight = load is Load.BodyWeight,
                isPerSide = kilograms?.perSide ?: false,
                rest = restSeconds.toString(),
                note = coachNote.orEmpty(),
                isIsometric = duration != null || exercise.isIsometric,
            )
        }

        /** 20.0 → "20"; 22.5 → "22,5". */
        fun Double.toInputText(): String =
            if (this % 1.0 == 0.0) toLong().toString() else toString().replace('.', ',')
    }
}
