package com.leonardo.apptreino.data.model

import kotlinx.serialization.Serializable

/**
 * Exercício do CATÁLOGO: tudo o que não muda de aluno para aluno: nome, grupo muscular,
 * passo a passo, erros comuns e vídeo. Ao adicionar ao treino, o coach só define a
 * prescrição ([PrescribedExercise]); o vídeo e a miniatura vêm daqui automaticamente.
 *
 * Lido de `assets/data/catalog.json` com kotlinx.serialization.
 */
@Serializable
data class CatalogExercise(
    val id: String,
    val name: String,
    val group: MuscleGroup,
    /** Músculo-alvo mais específico, ex.: "Peitoral superior". */
    val target: String,
    val steps: List<String>,
    val commonMistakes: List<String>,
    val youtubeVideoId: String,
    /** Isométrico (ex.: prancha): prescrito em segundos, não em repetições. */
    val isIsometric: Boolean = false,
    /** Feito com o peso do corpo por padrão (ex.: barra fixa). */
    val isBodyWeight: Boolean = false,
)

/** Formato do arquivo `assets/data/catalog.json`. */
@Serializable
data class CatalogFile(
    val schemaVersion: Int,
    val exercises: List<CatalogExercise>,
)
