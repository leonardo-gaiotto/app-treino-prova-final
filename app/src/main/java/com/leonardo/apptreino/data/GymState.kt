package com.leonardo.apptreino.data

import com.leonardo.apptreino.data.model.CardioLogKey
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.ExerciseLog
import com.leonardo.apptreino.data.model.ExerciseLogKey
import com.leonardo.apptreino.data.model.Student
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Foto imutável de todos os dados do app em um instante: catálogo, alunos e registros.
 * Cada alteração no repositório gera um NOVO GymState (nunca alteramos o atual).
 */
data class GymState(
    val catalog: List<CatalogExercise>,
    val students: List<Student>,
    val exerciseLogs: Map<ExerciseLogKey, ExerciseLog>,
    val cardioLogs: Set<CardioLogKey>,
) {
    private val catalogById: Map<String, CatalogExercise> by lazy { catalog.associateBy { it.id } }

    fun student(id: String): Student? = students.firstOrNull { it.id == id }

    /** Exercício do catálogo, ou `null` se o ID não existir. */
    fun exercise(catalogId: String): CatalogExercise? = catalogById[catalogId]

    fun exerciseLog(studentId: String, date: LocalDate, prescribedId: String): ExerciseLog? =
        exerciseLogs[ExerciseLogKey(studentId, date, prescribedId)]

    fun isCardioDone(studentId: String, date: LocalDate, cardioId: String): Boolean =
        CardioLogKey(studentId, date, cardioId) in cardioLogs

    /** Converte para o formato gravado em disco (o catálogo não é gravado: vem dos assets). */
    fun toSnapshot(): GymSnapshot = GymSnapshot(
        schemaVersion = GymSnapshot.CURRENT_VERSION,
        students = students,
        exerciseLogs = exerciseLogs.values.toList(),
        cardioLogs = cardioLogs.toList(),
    )

    companion object {
        /** Estado vazio, usado antes de os dados terminarem de carregar. */
        val EMPTY = GymState(emptyList(), emptyList(), emptyMap(), emptySet())
    }
}

/**
 * O que é salvo no arquivo `gym_data.json` (kotlinx.serialization).
 * Os registros viram listas, porque um Map com chave de objeto não vira JSON diretamente.
 */
@Serializable
data class GymSnapshot(
    val schemaVersion: Int,
    val students: List<Student>,
    val exerciseLogs: List<ExerciseLog>,
    val cardioLogs: List<CardioLogKey>,
) {
    fun toState(catalog: List<CatalogExercise>): GymState = GymState(
        catalog = catalog,
        students = students,
        exerciseLogs = exerciseLogs.associateBy { it.key },
        cardioLogs = cardioLogs.toSet(),
    )

    companion object {
        const val CURRENT_VERSION = 1
    }
}
