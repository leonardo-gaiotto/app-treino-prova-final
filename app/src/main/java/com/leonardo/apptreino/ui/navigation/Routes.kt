package com.leonardo.apptreino.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.leonardo.apptreino.data.serialization.LocalDateSerializer
import kotlinx.serialization.Serializable
import java.time.LocalDate

/*
 * Rotas da navegação (Navigation 3).
 *
 * Cada tela é uma "chave" (NavKey) com os argumentos de que precisa. As chaves são
 * @Serializable para que a pilha de navegação seja salva com kotlinx.serialization e
 * restaurada depois de girar a tela ou de o sistema encerrar o app em segundo plano.
 */

/** Tela principal com a barra inferior (Hoje, Semana, Alunos, Perfil). */
@Serializable
data object HomeRoute : NavKey

/** Detalhe de um exercício do treino do aluno em uma data. */
@Serializable
data class ExerciseDetailRoute(
    val prescribedId: String,
    @Serializable(with = LocalDateSerializer::class) val date: LocalDate,
) : NavKey

/** Cadastro de aluno (modo Coach). */
@Serializable
data object StudentFormRoute : NavKey

/** Painel de um aluno (modo Coach). */
@Serializable
data class StudentDashboardRoute(val studentId: String) : NavKey

/** Histórico de cargas de um exercício de um aluno. */
@Serializable
data class ExerciseHistoryRoute(val studentId: String, val catalogId: String) : NavKey

/**
 * Editor de treino.
 * @property workoutId `null` = criar um treino novo; preenchido = editar um existente.
 */
@Serializable
data class WorkoutEditorRoute(val studentId: String, val workoutId: String? = null) : NavKey

/** Catálogo de exercícios: devolve o exercício escolhido ao editor de treino. */
@Serializable
data object ExerciseCatalogRoute : NavKey

/** Resultado devolvido pelo catálogo ao editor (via ResultEventBus do Navigation 3). */
data class CatalogPick(val catalogId: String)
