package com.leonardo.apptreino.ui

import androidx.lifecycle.ViewModel
import com.leonardo.apptreino.data.AppPreferences
import com.leonardo.apptreino.data.DataStatus
import com.leonardo.apptreino.data.GymRepository
import com.leonardo.apptreino.data.PreferencesRepository
import com.leonardo.apptreino.data.RepositoryEvent
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * ViewModel da raiz do app: expõe a situação do carregamento (carregando / erro / pronto),
 * as preferências (tema e modo) e os avisos do repositório (ex.: falha ao salvar).
 */
class AppViewModel(
    private val repository: GymRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val status: StateFlow<DataStatus> = repository.status

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences

    val events: SharedFlow<RepositoryEvent> = repository.events

    /** Botão "Tentar novamente" da tela de erro. */
    fun retry() = repository.load()

    /** Botão "Restaurar dados de demonstração" da tela de erro. */
    fun restoreDemo() = repository.resetToDemo()
}
