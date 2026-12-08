package com.leonardo.apptreino.data

import com.leonardo.apptreino.appScope
import com.leonardo.apptreino.data.local.JsonFileStore
import com.leonardo.apptreino.data.model.AppMode
import com.leonardo.apptreino.data.serialization.AppJson
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Arquivos JSON locais: [JsonFileStore] e [PreferencesRepository]. */
class LocalStorageTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun TestScope.store(file: File) =
        JsonFileStore(file, AppPreferences.serializer(), AppJson, StandardTestDispatcher(testScheduler))

    @Test
    fun `arquivo inexistente devolve null`() = runTest {
        assertNull(store(File(temp.root, "nao_existe.json")).read())
    }

    @Test
    fun `grava, le e apaga`() = runTest {
        val file = File(temp.root, "pasta/preferences.json")
        val store = store(file)
        val preferences = AppPreferences(AppMode.COACH, darkTheme = false)

        store.write(preferences)
        assertEquals(preferences, store.read())
        assertFalse("o temporário não pode sobrar", File(file.parentFile, "preferences.json.tmp").exists())

        store.delete()
        assertNull(store.read())
    }

    @Test(expected = SerializationException::class)
    fun `JSON corrompido gera erro de serializacao`() = runTest {
        val file = File(temp.root, "preferences.json").apply { writeText("[1, 2") }
        store(file).read()
    }

    @Test
    fun `preferencias comecam no padrao, mudam e sao lidas de novo`() = runTest {
        val file = File(temp.root, "preferences.json")
        val first = PreferencesRepository(store(file), appScope())
        advanceUntilIdle()
        assertEquals(AppPreferences(), first.preferences.value)

        first.setMode(AppMode.COACH)
        first.setDarkTheme(false)
        advanceUntilIdle()

        val reopened = PreferencesRepository(store(file), appScope())
        advanceUntilIdle()
        assertEquals(AppPreferences(AppMode.COACH, darkTheme = false), reopened.preferences.value)
    }

    @Test
    fun `preferencias corrompidas voltam ao padrao sem travar o app`() = runTest {
        val file = File(temp.root, "preferences.json").apply { writeText("{ruim") }
        val repository = PreferencesRepository(store(file), appScope())
        advanceUntilIdle()
        assertEquals(AppPreferences(), repository.preferences.value)
    }
}
