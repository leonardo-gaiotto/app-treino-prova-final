package com.leonardo.apptreino

import android.content.Context
import com.leonardo.apptreino.data.AppPreferences
import com.leonardo.apptreino.data.GymRepository
import com.leonardo.apptreino.data.GymSnapshot
import com.leonardo.apptreino.data.PreferencesRepository
import com.leonardo.apptreino.data.local.AndroidAssetReader
import com.leonardo.apptreino.data.local.JsonFileStore
import com.leonardo.apptreino.data.local.SeedDataSource
import com.leonardo.apptreino.data.serialization.AppJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/**
 * "Container" simples de dependências (injeção de dependências manual).
 *
 * Cria uma única vez o repositório e as preferências, compartilhados por todas as telas.
 * Os ViewModels recebem o que precisam pelo construtor, assim também são fáceis de testar.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** Escopo das tarefas que devem sobreviver às telas (carregar e salvar dados). */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val dataDir = File(appContext.filesDir, DATA_DIR)

    val gymRepository = GymRepository(
        seed = SeedDataSource(AndroidAssetReader(appContext.assets, Dispatchers.IO), AppJson),
        store = JsonFileStore(File(dataDir, GYM_FILE), GymSnapshot.serializer(), AppJson, Dispatchers.IO),
        scope = applicationScope,
        minLoadingMillis = MIN_LOADING_MS,
    )

    val preferencesRepository = PreferencesRepository(
        store = JsonFileStore(File(dataDir, PREFERENCES_FILE), AppPreferences.serializer(), AppJson, Dispatchers.IO),
        scope = applicationScope,
    )

    private companion object {
        const val DATA_DIR = "data"
        const val GYM_FILE = "gym_data.json"
        const val PREFERENCES_FILE = "preferences.json"

        /** A tela de carregamento fica visível por pelo menos este tempo (evita "piscar"). */
        const val MIN_LOADING_MS = 700L
    }
}
