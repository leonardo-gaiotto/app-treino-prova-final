package com.leonardo.apptreino.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leonardo.apptreino.R
import com.leonardo.apptreino.data.DataStatus
import com.leonardo.apptreino.data.LoadError
import com.leonardo.apptreino.data.RepositoryEvent
import com.leonardo.apptreino.ui.components.ErrorScreen
import com.leonardo.apptreino.ui.components.LoadingScreen
import com.leonardo.apptreino.ui.components.LocalUserMessenger
import com.leonardo.apptreino.ui.components.UserMessenger
import com.leonardo.apptreino.ui.navigation.AppNavigation
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.AppTreinoTheme

/**
 * Raiz da interface. Mostra um estado para cada situação do carregamento assíncrono:
 *
 * - **Carregando:** logo + indicador de progresso.
 * - **Erro:** mensagem conforme o motivo, "Tentar novamente" e "Restaurar dados de demonstração".
 * - **Pronto:** a navegação do app (Navigation 3).
 *
 * Ao recarregar os dados (pelo Perfil), a navegação sai de cena e volta para a tela inicial,
 * então nenhuma tela fica mostrando dados que deixaram de existir.
 */
@Composable
fun AppRoot() {
    val container = LocalAppContainer.current
    val viewModel: AppViewModel = viewModel { AppViewModel(container.gymRepository, container.preferencesRepository) }
    val status by viewModel.status.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    SystemBarsAppearance(darkTheme = preferences.darkTheme)

    AppTreinoTheme(darkTheme = preferences.darkTheme) {
        val scope = rememberCoroutineScope()
        val messenger = remember(scope) { UserMessenger(scope, SnackbarHostState()) }
        val res = LocalResources.current

        // Avisos do repositório que não pertencem a uma tela específica.
        LaunchedEffect(viewModel, messenger) {
            viewModel.events.collect { event ->
                when (event) {
                    RepositoryEvent.SaveFailed -> messenger.show(res.getString(R.string.message_save_failed))
                }
            }
        }

        CompositionLocalProvider(LocalUserMessenger provides messenger) {
            Surface(color = AppTheme.colors.background, modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = status,
                    contentKey = { it::class },
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "dataStatus",
                ) { current ->
                    when (current) {
                        DataStatus.Loading -> LoadingScreen(
                            title = stringResource(R.string.loading_title),
                            message = stringResource(R.string.loading_message),
                        )
                        is DataStatus.Failed -> ErrorScreen(
                            title = stringResource(R.string.error_load_title),
                            message = stringResource(current.error.messageRes()),
                            primaryLabel = stringResource(R.string.action_retry),
                            onPrimary = viewModel::retry,
                            secondaryLabel = stringResource(R.string.action_restore_demo),
                            onSecondary = viewModel::restoreDemo,
                        )
                        DataStatus.Ready -> AppNavigation(preferences = preferences)
                    }
                }
            }
        }
    }
}

private fun LoadError.messageRes(): Int = when (this) {
    LoadError.CORRUPTED_DATA -> R.string.error_load_corrupted
    LoadError.READ_FAILED -> R.string.error_load_read
    LoadError.SIMULATED -> R.string.error_load_simulated
}

/** Ícones da barra de status claros no tema escuro e escuros no tema claro. */
@Composable
private fun SystemBarsAppearance(darkTheme: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(activity, darkTheme) {
        val style = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose { }
    }
}
