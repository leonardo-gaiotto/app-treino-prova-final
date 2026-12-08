package com.leonardo.apptreino.data

import com.leonardo.apptreino.data.local.JsonFileStore
import com.leonardo.apptreino.data.model.AppMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.io.IOException

/** Preferências do app, gravadas em `preferences.json`. */
@Serializable
data class AppPreferences(
    val mode: AppMode = AppMode.STUDENT,
    /** O app nasce no tema escuro (mais confortável no ambiente da academia). */
    val darkTheme: Boolean = true,
)

/**
 * Guarda o modo (Aluno/Coach) e o tema. Lê o arquivo em segundo plano ao iniciar;
 * enquanto isso (ou se der erro) vale o padrão: modo Aluno, tema escuro.
 */
class PreferencesRepository(
    private val store: JsonFileStore<AppPreferences>,
    private val scope: CoroutineScope,
) {

    private val _preferences = MutableStateFlow(AppPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    init {
        scope.launch {
            val saved = try {
                store.read()
            } catch (_: IOException) {
                null
            } catch (_: IllegalArgumentException) {
                null // JSON inválido: segue com o padrão.
            }
            // Só aplica o que foi lido se o usuário ainda não mudou nada nesse meio-tempo.
            if (saved != null) _preferences.compareAndSet(AppPreferences(), saved)
        }
    }

    fun setMode(mode: AppMode) = update { it.copy(mode = mode) }

    fun setDarkTheme(enabled: Boolean) = update { it.copy(darkTheme = enabled) }

    private fun update(transform: (AppPreferences) -> AppPreferences) {
        _preferences.update(transform)
        val snapshot = _preferences.value
        scope.launch {
            try {
                store.write(snapshot)
            } catch (_: IOException) {
                // Preferência não é crítica: continua valendo nesta sessão.
            }
        }
    }
}
