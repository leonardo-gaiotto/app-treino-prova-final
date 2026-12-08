package com.leonardo.apptreino.ui.components

import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.leonardo.apptreino.ui.theme.AppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Mostra mensagens curtas (Snackbar) para o usuário.
 *
 * Fica num escopo do app inteiro: a mensagem "Treino salvo" continua aparecendo mesmo
 * depois que a tela do editor é fechada (ela aparece na tela anterior).
 */
@Stable
class UserMessenger(private val scope: CoroutineScope, val hostState: SnackbarHostState) {
    fun show(message: String) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            hostState.showSnackbar(message)
        }
    }
}

val LocalUserMessenger = staticCompositionLocalOf<UserMessenger> { error("UserMessenger não foi fornecido") }

/** Área das Snackbars, com as cores do app. Cada Scaffold usa esta mesma área. */
@Composable
fun AppSnackbarHost(modifier: Modifier = Modifier) {
    SnackbarHost(hostState = LocalUserMessenger.current.hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            containerColor = AppTheme.colors.textPrimary,
            contentColor = AppTheme.colors.background,
            actionColor = AppTheme.colors.accent,
        )
    }
}
