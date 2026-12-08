package com.leonardo.apptreino.data

import com.leonardo.apptreino.TestData
import com.leonardo.apptreino.TestData.MONDAY
import com.leonardo.apptreino.data.model.AppMode
import com.leonardo.apptreino.data.model.Cardio
import com.leonardo.apptreino.data.model.CardioType
import com.leonardo.apptreino.data.model.Intensity
import com.leonardo.apptreino.data.model.Load
import com.leonardo.apptreino.data.model.PrescribedExercise
import com.leonardo.apptreino.data.model.Reps
import com.leonardo.apptreino.data.serialization.AppJson
import com.leonardo.apptreino.ui.editor.WorkoutDraft
import com.leonardo.apptreino.ui.navigation.ExerciseDetailRoute
import com.leonardo.apptreino.ui.navigation.WorkoutEditorRoute
import com.leonardo.apptreino.withCardio
import com.leonardo.apptreino.withExercise
import kotlinx.serialization.SerializationException
import kotlinx.serialization.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

/** Serialização e desserialização com kotlinx.serialization. */
class SerializationTest {

    @Test
    fun `repeticoes e carga usam o campo type para diferenciar os subtipos`() {
        val exercise = PrescribedExercise("p1", "bench_press", 4, Reps.Range(8, 10), Load.Kilograms(22.5, perSide = true), 90)
        val json = AppJson.encodeToString(serializer<PrescribedExercise>(), exercise)

        assertTrue(json.contains("\"type\":\"range\""))
        assertTrue(json.contains("\"type\":\"kg\""))
        assertEquals(exercise, AppJson.decodeFromString(serializer<PrescribedExercise>(), json))
    }

    @Test
    fun `peso corporal e isometrico tambem fazem o caminho de ida e volta`() {
        val plank = PrescribedExercise("p2", "plank", 3, Reps.Duration(45), Load.BodyWeight, 45, coachNote = "Quadril alinhado")
        val json = AppJson.encodeToString(serializer<PrescribedExercise>(), plank)
        assertEquals(plank, AppJson.decodeFromString(serializer<PrescribedExercise>(), json))
    }

    @Test
    fun `valores opcionais nulos nao sao gravados e voltam como null`() {
        val cardio = Cardio("c1", CardioType.BIKE, 20, Intensity.LIGHT, note = null)
        val json = AppJson.encodeToString(Cardio.serializer(), cardio)

        assertFalse(json.contains("note"))
        assertNull(AppJson.decodeFromString(Cardio.serializer(), json).note)
    }

    @Test
    fun `campos desconhecidos no JSON sao ignorados`() {
        val json = """{"mode":"COACH","darkTheme":false,"campoNovo":123}"""
        assertEquals(AppPreferences(AppMode.COACH, darkTheme = false), AppJson.decodeFromString(AppPreferences.serializer(), json))
    }

    @Test
    fun `preferencias ausentes usam o padrao`() {
        assertEquals(AppPreferences(), AppJson.decodeFromString(AppPreferences.serializer(), "{}"))
    }

    @Test
    fun `snapshot completo com datas e registros faz o caminho de ida e volta`() {
        val workout = TestData.workoutA
        val state = TestData.emptyState()
            .withExercise(MONDAY, workout, workout.exercises[0])
            .withCardio(MONDAY, workout.cardio[0])

        val json = AppJson.encodeToString(GymSnapshot.serializer(), state.toSnapshot())
        assertTrue(json.contains("\"2026-09-28\""))
        assertTrue(json.contains("\"MONDAY\""))

        val restored = AppJson.decodeFromString(GymSnapshot.serializer(), json).toState(TestData.catalog)
        assertEquals(state, restored)
    }

    @Test(expected = SerializationException::class)
    fun `data invalida gera erro de serializacao`() {
        val json = """{"schemaVersion":1,"students":[],"exerciseLogs":[],"cardioLogs":[{"studentId":"x","date":"2026-13-45","cardioId":"c"}]}"""
        AppJson.decodeFromString(GymSnapshot.serializer(), json)
    }

    @Test
    fun `rotas da navegacao sao serializaveis com argumentos opcionais`() {
        val newWorkout = WorkoutEditorRoute(studentId = "ana")
        val json = AppJson.encodeToString(WorkoutEditorRoute.serializer(), newWorkout)
        assertEquals(newWorkout, AppJson.decodeFromString(WorkoutEditorRoute.serializer(), json))
        assertNull(AppJson.decodeFromString(WorkoutEditorRoute.serializer(), json).workoutId)

        val detail = ExerciseDetailRoute("a1", MONDAY)
        assertEquals(detail, AppJson.decodeFromString(ExerciseDetailRoute.serializer(), AppJson.encodeToString(ExerciseDetailRoute.serializer(), detail)))
    }

    @Test
    fun `rascunho do editor sobrevive a serializacao`() {
        val draft = WorkoutDraft(
            name = "Pernas",
            days = setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY),
            exercises = TestData.workoutA.exercises,
            cardio = TestData.workoutA.cardio,
        )
        val json = AppJson.encodeToString(WorkoutDraft.serializer(), draft)
        assertEquals(draft, AppJson.decodeFromString(WorkoutDraft.serializer(), json))
    }
}
