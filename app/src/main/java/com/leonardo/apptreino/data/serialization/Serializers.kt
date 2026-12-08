package com.leonardo.apptreino.data.serialization

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Configuração única de JSON do app (kotlinx.serialization), usada para ler os dados
 * iniciais em `assets/data` e para gravar/ler os dados salvos no aparelho.
 */
val AppJson: Json = Json {
    // Campos novos no JSON não quebram versões antigas do app.
    ignoreUnknownKeys = true
    // Valores opcionais nulos (ex.: observação do coach) não são gravados,
    // e campos ausentes no JSON viram `null` ao ler.
    explicitNulls = false
    // Nome do campo que diferencia os subtipos das classes seladas (Reps, Load).
    classDiscriminator = "type"
}

/**
 * [LocalDate] não é serializável por padrão: gravamos no formato ISO ("2026-12-07").
 * Uma data inválida vira [SerializationException], tratada como "dados corrompidos".
 */
object LocalDateSerializer : KSerializer<LocalDate> {

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.leonardo.apptreino.LocalDate", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: LocalDate) {
        encoder.encodeString(value.toString())
    }

    override fun deserialize(decoder: Decoder): LocalDate {
        val text = decoder.decodeString()
        return try {
            LocalDate.parse(text)
        } catch (e: DateTimeParseException) {
            throw SerializationException("Data inválida: $text", e)
        }
    }
}

/** [DayOfWeek] (enum do Java) gravado pelo nome: "MONDAY", "TUESDAY"... */
object DayOfWeekSerializer : KSerializer<DayOfWeek> {

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.leonardo.apptreino.DayOfWeek", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: DayOfWeek) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): DayOfWeek {
        val text = decoder.decodeString()
        return DayOfWeek.entries.firstOrNull { it.name == text }
            ?: throw SerializationException("Dia da semana inválido: $text")
    }
}
