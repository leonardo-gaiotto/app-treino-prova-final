@file:UseSerializers(DayOfWeekSerializer::class)

package com.leonardo.apptreino.data.model

import com.leonardo.apptreino.data.serialization.DayOfWeekSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.DayOfWeek
import kotlin.math.roundToInt

/**
 * Quantidade de repetições de cada série.
 * Classe selada serializável: no JSON o campo "type" diz qual é o subtipo.
 */
@Serializable
sealed interface Reps {

    /** Faixa de repetições, ex.: 8–10. Quando [min] == [max] é um número fixo. */
    @Serializable
    @SerialName("range")
    data class Range(val min: Int, val max: Int) : Reps {
        init {
            require(min in 1..max) { "Faixa de repetições inválida: $min–$max" }
        }
    }

    /** Exercícios isométricos (ex.: prancha), medidos em segundos. */
    @Serializable
    @SerialName("duration")
    data class Duration(val seconds: Int) : Reps {
        init {
            require(seconds > 0) { "Duração inválida: $seconds" }
        }
    }
}

/** Carga sugerida pelo coach. */
@Serializable
sealed interface Load {

    /** Carga em quilos. [perSide] indica "em cada halter/lado". */
    @Serializable
    @SerialName("kg")
    data class Kilograms(val value: Double, val perSide: Boolean = false) : Load {
        init {
            require(value >= 0) { "Carga negativa: $value" }
        }
    }

    /** Apenas o peso do próprio corpo. */
    @Serializable
    @SerialName("bodyweight")
    data object BodyWeight : Load

    /** Carga em kg usada como referência no registro (0 para peso corporal). */
    val kilograms: Double
        get() = when (this) {
            is Kilograms -> value
            BodyWeight -> 0.0
        }
}

/** Um exercício do catálogo com a prescrição que o coach definiu para este treino. */
@Serializable
data class PrescribedExercise(
    val id: String,
    val catalogId: String,
    val sets: Int,
    val reps: Reps,
    val load: Load,
    val restSeconds: Int,
    /** Observação opcional do coach (`null` = sem observação). */
    val coachNote: String? = null,
) {
    /** Repetições (ou segundos) pré-preenchidas no registro do aluno: o topo da faixa pedida. */
    val targetReps: Int
        get() = when (reps) {
            is Reps.Range -> reps.max
            is Reps.Duration -> reps.seconds
        }

    /** Tempo aproximado (execução + descanso entre as séries), em segundos. */
    val estimatedSeconds: Int
        get() {
            val workPerSet = when (reps) {
                is Reps.Range -> SECONDS_PER_SET
                is Reps.Duration -> reps.seconds
            }
            return sets * (workPerSet + restSeconds)
        }

    private companion object {
        /** Média de tempo sob tensão de uma série de 8 a 15 repetições. */
        const val SECONDS_PER_SET = 40
    }
}

/** Uma atividade de cardio dentro do treino. */
@Serializable
data class Cardio(
    val id: String,
    val type: CardioType,
    val durationMinutes: Int,
    val intensity: Intensity,
    /** Observação opcional (`null` = sem observação). */
    val note: String? = null,
)

/**
 * Um treino do aluno: nome, dias da semana em que acontece, exercícios e cardio.
 * Cada dia da semana pertence a no máximo um treino (ver WorkoutValidator).
 */
@Serializable
data class Workout(
    val id: String,
    val name: String,
    val days: Set<DayOfWeek>,
    val exercises: List<PrescribedExercise>,
    val cardio: List<Cardio> = emptyList(),
) {
    /** Total de itens do dia: exercícios + atividades de cardio. */
    val itemCount: Int get() = exercises.size + cardio.size

    val totalSets: Int get() = exercises.sumOf { it.sets }

    /** Duração estimada (musculação + cardio), arredondada para múltiplos de 5 minutos. */
    val estimatedMinutes: Int
        get() {
            val minutes = exercises.sumOf { it.estimatedSeconds } / SECONDS_PER_MINUTE + cardio.sumOf { it.durationMinutes }
            return ((minutes / ROUND_TO_MINUTES).roundToInt() * ROUND_TO_MINUTES.toInt()).coerceAtLeast(MIN_MINUTES)
        }

    private companion object {
        const val SECONDS_PER_MINUTE = 60.0
        const val ROUND_TO_MINUTES = 5.0
        const val MIN_MINUTES = 5
    }
}
