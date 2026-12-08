package com.leonardo.apptreino.ui

import android.os.Looper
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leonardo.apptreino.data.DemoDataFactory
import com.leonardo.apptreino.realSeed
import com.leonardo.apptreino.ui.components.TestTags
import kotlinx.coroutines.runBlocking
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.LocalDate

/**
 * Teste de ponta a ponta da interface, rodando o app de verdade (Activity única, Compose,
 * Navigation 3, carregamento assíncrono e arquivos JSON) no Robolectric, sem emulador.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h914dp-xxhdpi") // tela de um celular comum
class AppFlowTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    /**
     * Espera um elemento aparecer. O carregamento real tem um tempo mínimo de 700 ms
     * na thread principal, então o relógio do Robolectric é avançado aos poucos.
     */
    private fun waitFor(matcher: SemanticsMatcher, timeoutMillis: Long = 10_000) {
        val step = 100L
        var waited = 0L
        while (waited < timeoutMillis) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(step))
            compose.waitForIdle()
            if (compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(step / 4) // deixa as tarefas de leitura de arquivo (Dispatchers.IO) terminarem
            waited += step
        }
        fail("Elemento não apareceu: ${matcher.description}")
    }

    private fun waitForHome() = waitFor(hasTestTag(TestTags.BOTTOM_BAR))

    /** Toca em uma aba da barra inferior (o mesmo texto pode aparecer em outros lugares). */
    private fun openTab(label: String) {
        compose.onNode(hasText(label) and hasAnyAncestor(hasTestTag(TestTags.BOTTOM_BAR))).performClick()
    }

    @Test
    fun abreNoModoAlunoDepoisDoCarregamento() {
        waitForHome()
        compose.onNodeWithText("Hoje").assertExists()
        compose.onNodeWithText("Semana").assertExists()
        compose.onNodeWithText("Perfil").assertExists()
    }

    @Test
    fun abreODetalheDoExercicioDeHojeEVolta() {
        // Domingo é dia de descanso do Leonardo nos dados de demonstração.
        val today = LocalDate.now()
        val firstExerciseName = runBlocking {
            val student = realSeed.loadStudents().first { it.id == DemoDataFactory.LEONARDO_ID }
            val catalogId = student.workoutFor(today.dayOfWeek)?.exercises?.firstOrNull()?.catalogId
            realSeed.loadCatalog().firstOrNull { it.id == catalogId }?.name
        }
        assumeTrue("hoje é dia de descanso nos dados de demonstração", firstExerciseName != null)
        val name = firstExerciseName ?: return

        waitForHome()
        compose.onNodeWithTag(TestTags.TODAY_LIST).performScrollToNode(hasText(name))
        compose.onNodeWithText(name).performClick()

        waitFor(hasTestTag(TestTags.SET_LIST))
        compose.onNodeWithTag(TestTags.SET_LIST).performScrollToNode(hasText("Seu registro"))
        compose.onNodeWithTag(TestTags.SET_LIST).performScrollToNode(hasText("Série 1"))

        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitForHome()
    }

    @Test
    fun modoCoachMostraAlunosEAbreOPainel() {
        waitForHome()
        openTab("Perfil")
        compose.onNodeWithText("Coach").performClick()
        openTab("Alunos")

        waitFor(hasTestTag(TestTags.STUDENT_LIST))
        compose.onNodeWithTag(TestTags.STUDENT_LIST).performScrollToNode(hasText("Ana Souza"))
        compose.onNodeWithText("Ana Souza").performClick()

        waitFor(hasText("Painel do aluno"))
        compose.onNodeWithText("Treinos").performClick()
        waitFor(hasText("Novo treino"))
    }

    @Test
    fun erroSimuladoMostraATelaDeErroETentarNovamenteVoltaAoApp() {
        waitForHome()
        openTab("Perfil")
        compose.onNodeWithTag(TestTags.PROFILE_LIST).performScrollToNode(hasText("Simular erro ao carregar"))
        compose.onNodeWithText("Simular erro ao carregar").performClick()

        waitFor(hasTestTag(TestTags.ERROR))
        compose.onNodeWithText("Tentar novamente").performClick()

        waitForHome()
    }

    @Test
    fun cadastroDeAlunoMostraErrosDeValidacao() {
        waitForHome()
        openTab("Perfil")
        compose.onNodeWithText("Coach").performClick()
        openTab("Alunos")
        waitFor(hasText("Novo aluno"))
        compose.onNodeWithText("Novo aluno", useUnmergedTree = true).performClick()

        waitFor(hasText("Cadastrar aluno"))
        compose.onNodeWithText("Cadastrar aluno").performClick()
        waitFor(hasText("Escolha um objetivo"))
        compose.onNodeWithContentDescription("Voltar").performClick()
        waitFor(hasTestTag(TestTags.STUDENT_LIST))
    }
}
