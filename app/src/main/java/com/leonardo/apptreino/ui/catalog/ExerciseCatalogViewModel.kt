package com.leonardo.apptreino.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leonardo.apptreino.data.GymRepository
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.MuscleGroup
import com.leonardo.apptreino.domain.CatalogSearch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Estado do catálogo de exercícios. */
data class CatalogUiState(
    val query: String = "",
    /** Grupo muscular escolhido; `null` = todos. */
    val group: MuscleGroup? = null,
    val results: List<CatalogExercise> = emptyList(),
) {
    val isEmpty: Boolean get() = results.isEmpty()
    val hasFilters: Boolean get() = query.isNotBlank() || group != null
}

/** ViewModel do catálogo: busca por nome e filtro por grupo muscular. */
class ExerciseCatalogViewModel(repository: GymRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val group = MutableStateFlow<MuscleGroup?>(null)

    val uiState: StateFlow<CatalogUiState> =
        combine(repository.state, query, group) { state, query, group ->
            CatalogUiState(query, group, CatalogSearch.search(state.catalog, query, group))
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            CatalogUiState(results = repository.state.value.catalog),
        )

    fun search(text: String) {
        query.value = text
    }

    /** Escolhe um grupo; tocar de novo no grupo escolhido volta para "Todos". */
    fun selectGroup(newGroup: MuscleGroup?) {
        group.value = if (group.value == newGroup) null else newGroup
    }

    fun clearFilters() {
        query.value = ""
        group.value = null
    }
}
