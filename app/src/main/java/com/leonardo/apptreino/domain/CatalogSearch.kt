package com.leonardo.apptreino.domain

import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.MuscleGroup
import java.text.Normalizer

/** Busca no catálogo de exercícios (sem Android: fácil de testar). */
object CatalogSearch {

    /**
     * Filtra pelo grupo muscular (todos, se [group] for `null`) e pelo nome, sem diferenciar
     * maiúsculas nem acentos: "elevacao" encontra "Elevação lateral".
     */
    fun search(catalog: List<CatalogExercise>, query: String, group: MuscleGroup?): List<CatalogExercise> {
        val normalizedQuery = query.normalizeForSearch()
        return catalog.filter { exercise ->
            (group == null || exercise.group == group) &&
                (normalizedQuery.isEmpty() || exercise.name.normalizeForSearch().contains(normalizedQuery))
        }
    }
}

private val COMBINING_MARKS = Regex("\\p{Mn}+")

/** Minúsculas, sem espaços nas pontas e sem acentos: "Elevação" vira "elevacao". */
fun String.normalizeForSearch(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(COMBINING_MARKS, "")
