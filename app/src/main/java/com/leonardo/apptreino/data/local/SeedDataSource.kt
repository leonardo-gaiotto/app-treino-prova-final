package com.leonardo.apptreino.data.local

import android.content.res.AssetManager
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.CatalogFile
import com.leonardo.apptreino.data.model.Student
import com.leonardo.apptreino.data.model.StudentsFile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Lê um arquivo de texto da pasta `assets`. Interface para poder trocar nos testes. */
fun interface AssetReader {
    suspend fun readText(path: String): String
}

/** Implementação real: lê do [AssetManager] do app, fora da thread principal. */
class AndroidAssetReader(
    private val assets: AssetManager,
    private val ioDispatcher: CoroutineDispatcher,
) : AssetReader {
    override suspend fun readText(path: String): String = withContext(ioDispatcher) {
        assets.open(path).bufferedReader().use { it.readText() }
    }
}

/**
 * Dados que acompanham o app (pasta `assets/data`), lidos com kotlinx.serialization:
 * - `catalog.json`: o catálogo de exercícios (nome, passo a passo, erros comuns, vídeo);
 * - `students.json`: os 5 alunos de demonstração e seus treinos.
 */
class SeedDataSource(
    private val assetReader: AssetReader,
    private val json: Json,
) {

    suspend fun loadCatalog(): List<CatalogExercise> =
        json.decodeFromString(CatalogFile.serializer(), assetReader.readText(CATALOG_PATH)).exercises

    suspend fun loadStudents(): List<Student> =
        json.decodeFromString(StudentsFile.serializer(), assetReader.readText(STUDENTS_PATH)).students

    companion object {
        const val CATALOG_PATH = "data/catalog.json"
        const val STUDENTS_PATH = "data/students.json"
    }
}
