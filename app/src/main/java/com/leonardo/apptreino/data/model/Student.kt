package com.leonardo.apptreino.data.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek

/** Um aluno do coach, com seus dados físicos e seus treinos. */
@Serializable
data class Student(
    val id: String,
    val name: String,
    val goal: Goal,
    val age: Int,
    val weightKg: Double,
    val heightCm: Int,
    /** Observações opcionais (ex.: lesões). `null` quando não há. */
    val notes: String? = null,
    val workouts: List<Workout> = emptyList(),
) {
    /** Índice de Massa Corporal (peso / altura²). */
    val bmi: Double
        get() {
            val heightM = heightCm / CM_PER_METER
            return weightKg / (heightM * heightM)
        }

    /** Treino do dia da semana, ou `null` quando é dia de descanso. */
    fun workoutFor(day: DayOfWeek): Workout? = workouts.firstOrNull { day in it.days }

    fun findWorkout(workoutId: String): Workout? = workouts.firstOrNull { it.id == workoutId }

    /** Letra do treino pela ordem: primeiro = A, segundo = B... (`null` se não for deste aluno). */
    fun letterOf(workoutId: String): Char? =
        workouts.indexOfFirst { it.id == workoutId }.takeIf { it >= 0 }?.let { 'A' + it }

    private companion object {
        const val CM_PER_METER = 100.0
    }
}

/** Formato do arquivo `assets/data/students.json` (alunos de demonstração). */
@Serializable
data class StudentsFile(
    val schemaVersion: Int,
    val students: List<Student>,
)
