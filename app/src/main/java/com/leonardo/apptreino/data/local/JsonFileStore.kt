package com.leonardo.apptreino.data.local

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * Guarda UM objeto em um arquivo JSON na memória interna do app.
 *
 * - Usa kotlinx.serialization para converter o objeto em JSON e vice-versa.
 * - Toda leitura/escrita roda no [ioDispatcher] (fora da thread principal).
 * - A gravação é atômica: escreve num arquivo temporário e só depois troca pelo
 *   definitivo. Se o app fechar no meio, o arquivo antigo continua íntegro.
 *
 * Nenhum dado sensível é gravado aqui (só treinos e preferências do app).
 */
class JsonFileStore<T>(
    private val file: File,
    private val serializer: KSerializer<T>,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher,
) {

    /**
     * Lê o arquivo.
     * @return o objeto salvo, ou `null` se ainda não existe arquivo.
     * @throws kotlinx.serialization.SerializationException se o JSON estiver corrompido.
     * @throws IOException se não for possível ler o arquivo.
     */
    suspend fun read(): T? = withContext(ioDispatcher) {
        if (!file.exists()) return@withContext null
        json.decodeFromString(serializer, file.readText())
    }

    /** Grava o objeto. A escrita não é interrompida no meio, mesmo se a coroutine for cancelada. */
    suspend fun write(value: T) = withContext(ioDispatcher + NonCancellable) {
        val text = json.encodeToString(serializer, value)
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(text)
        if (!temp.renameTo(file)) {
            // Em alguns sistemas de arquivos o rename não substitui o destino.
            file.delete()
            if (!temp.renameTo(file)) throw IOException("Não foi possível gravar ${file.name}")
        }
    }

    /** Apaga o arquivo (usado ao restaurar os dados de demonstração). */
    suspend fun delete() = withContext(ioDispatcher) {
        file.delete()
    }
}
