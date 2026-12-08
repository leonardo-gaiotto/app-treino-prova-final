package com.leonardo.apptreino

import com.leonardo.apptreino.data.GymRepository
import com.leonardo.apptreino.data.GymSnapshot
import com.leonardo.apptreino.data.GymState
import com.leonardo.apptreino.data.local.JsonFileStore
import com.leonardo.apptreino.data.local.SeedDataSource
import com.leonardo.apptreino.data.model.CatalogFile
import com.leonardo.apptreino.data.serialization.AppJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.File
import java.time.LocalDate

/**
 * Escopo "do app" nos testes (como o applicationScope do AppContainer). Diferente do
 * backgroundScope, as tarefas dele rodam com advanceUntilIdle().
 */
fun TestScope.appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))

/** Lê os arquivos reais de `src/main/assets` (o diretório de trabalho dos testes é o módulo `app`). */
val realSeed = SeedDataSource({ path -> File("src/main/assets", path).readText() }, AppJson)

/**
 * Cria um [GymRepository] JÁ CARREGADO com [state], usando um arquivo salvo de verdade
 * (em [dir]) e um catálogo em memória. As tarefas rodam no relógio virtual do [TestScope].
 */
fun TestScope.readyRepository(
    dir: File,
    state: GymState = TestData.emptyState(),
    today: LocalDate = TestData.MONDAY,
): GymRepository {
    val file = File(dir, "gym_data.json")
    file.writeText(AppJson.encodeToString(GymSnapshot.serializer(), state.toSnapshot()))
    val catalogJson = AppJson.encodeToString(CatalogFile.serializer(), CatalogFile(1, state.catalog))
    val seed = SeedDataSource({ catalogJson }, AppJson)
    val repository = GymRepository(
        seed = seed,
        store = JsonFileStore(file, GymSnapshot.serializer(), AppJson, StandardTestDispatcher(testScheduler)),
        scope = appScope(),
        clock = { today },
    )
    repository.load()
    advanceUntilIdle()
    return repository
}

/** Troca o Dispatchers.Main (usado pelo viewModelScope) por um dispatcher de teste. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
