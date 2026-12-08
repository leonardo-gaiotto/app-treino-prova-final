package com.leonardo.apptreino.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.leonardo.apptreino.data.AppPreferences
import com.leonardo.apptreino.ui.LocalAppContainer
import com.leonardo.apptreino.ui.catalog.ExerciseCatalogScreen
import com.leonardo.apptreino.ui.catalog.ExerciseCatalogViewModel
import com.leonardo.apptreino.ui.editor.WorkoutEditorScreen
import com.leonardo.apptreino.ui.editor.WorkoutEditorViewModel
import com.leonardo.apptreino.ui.exercise.ExerciseDetailScreen
import com.leonardo.apptreino.ui.exercise.ExerciseDetailViewModel
import com.leonardo.apptreino.ui.history.ExerciseHistoryScreen
import com.leonardo.apptreino.ui.history.ExerciseHistoryViewModel
import com.leonardo.apptreino.ui.home.HomeScreen
import com.leonardo.apptreino.ui.studentdashboard.StudentDashboardScreen
import com.leonardo.apptreino.ui.studentdashboard.StudentDashboardViewModel
import com.leonardo.apptreino.ui.studentform.StudentFormScreen
import com.leonardo.apptreino.ui.studentform.StudentFormViewModel

/**
 * Navegação do app com **Navigation 3**, em uma única Activity.
 *
 * - A pilha de navegação (NavBackStack) é uma lista de rotas que NÓS controlamos:
 *   abrir uma tela = `add(rota)`; voltar = `removeLastOrNull()`.
 * - [NavDisplay] mostra a rota do topo e trata o botão/gesto "voltar" do sistema.
 * - Decoradores:
 *   - estado salvo (rolagem, campos) de cada tela;
 *   - um ViewModelStore por tela: o ViewModel vive enquanto a tela estiver na pilha;
 *   - um "barramento de resultados", usado pelo catálogo para devolver o exercício escolhido.
 */
@Composable
fun AppNavigation(preferences: AppPreferences, modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val repository = container.gymRepository
    val backStack = rememberNavBackStack(HomeRoute)
    val resultBus = rememberResultEventBus()

    /** Volta uma tela, sem nunca remover a tela inicial. */
    val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeLastOrNull() }

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = goBack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            rememberResultEventBusNavEntryDecorator(resultBus),
        ),
        entryProvider = entryProvider {
            entry<HomeRoute> {
                HomeScreen(
                    preferences = preferences,
                    onOpenExercise = { prescribedId, date -> backStack.add(ExerciseDetailRoute(prescribedId, date)) },
                    onOpenStudent = { studentId -> backStack.add(StudentDashboardRoute(studentId)) },
                    onNewStudent = { backStack.add(StudentFormRoute) },
                )
            }
            entry<ExerciseDetailRoute> { route ->
                val viewModel = viewModel { ExerciseDetailViewModel(route.prescribedId, route.date, repository) }
                ExerciseDetailScreen(viewModel = viewModel, onBack = goBack)
            }
            entry<StudentFormRoute> {
                val viewModel = viewModel { StudentFormViewModel(repository) }
                StudentFormScreen(viewModel = viewModel, onBack = goBack, onSaved = goBack)
            }
            entry<StudentDashboardRoute> { route ->
                val viewModel = viewModel { StudentDashboardViewModel(route.studentId, repository) }
                StudentDashboardScreen(
                    viewModel = viewModel,
                    onBack = goBack,
                    onNewWorkout = { backStack.add(WorkoutEditorRoute(route.studentId)) },
                    onEditWorkout = { workoutId -> backStack.add(WorkoutEditorRoute(route.studentId, workoutId)) },
                    onOpenHistory = { catalogId -> backStack.add(ExerciseHistoryRoute(route.studentId, catalogId)) },
                )
            }
            entry<ExerciseHistoryRoute> { route ->
                val viewModel = viewModel { ExerciseHistoryViewModel(route.studentId, route.catalogId, repository) }
                ExerciseHistoryScreen(viewModel = viewModel, onBack = goBack)
            }
            entry<WorkoutEditorRoute> { route ->
                val viewModel = viewModel {
                    WorkoutEditorViewModel(createSavedStateHandle(), route.studentId, route.workoutId, repository)
                }
                WorkoutEditorScreen(
                    viewModel = viewModel,
                    onBack = goBack,
                    onSaved = goBack,
                    onAddExercise = { backStack.add(ExerciseCatalogRoute) },
                )
            }
            entry<ExerciseCatalogRoute> {
                val viewModel = viewModel { ExerciseCatalogViewModel(repository) }
                ExerciseCatalogScreen(
                    viewModel = viewModel,
                    onBack = goBack,
                    onPick = { catalogId ->
                        // Devolve o exercício para o editor (a tela anterior) e fecha o catálogo.
                        resultBus.sendResult(CatalogPick(catalogId))
                        goBack()
                    },
                )
            }
        },
    )
}
