package com.leonardo.apptreino.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leonardo.apptreino.R
import com.leonardo.apptreino.data.AppPreferences
import com.leonardo.apptreino.data.model.AppMode
import com.leonardo.apptreino.ui.LocalAppContainer
import com.leonardo.apptreino.ui.components.AppSnackbarHost
import com.leonardo.apptreino.ui.components.LocalUserMessenger
import com.leonardo.apptreino.ui.components.NotFoundScreen
import com.leonardo.apptreino.ui.components.TestTags
import com.leonardo.apptreino.ui.students.StudentsTab
import com.leonardo.apptreino.ui.theme.AppTheme
import java.time.LocalDate

/** Abas da barra inferior. As abas visíveis dependem do modo (Aluno ou Coach). */
enum class HomeTab(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    TODAY(R.string.nav_today, R.drawable.ic_fitness),
    WEEK(R.string.nav_week, R.drawable.ic_calendar),
    STUDENTS(R.string.nav_students, R.drawable.ic_group),
    PROFILE(R.string.nav_profile, R.drawable.ic_person),
    ;

    companion object {
        fun tabsFor(mode: AppMode): List<HomeTab> = when (mode) {
            AppMode.STUDENT -> listOf(TODAY, WEEK, PROFILE)
            AppMode.COACH -> listOf(STUDENTS, PROFILE)
        }
    }
}

/**
 * Tela principal (1ª tela da pilha de navegação), com a barra inferior.
 *
 * - Modo Aluno: Hoje · Semana · Perfil.
 * - Modo Coach: Alunos · Perfil.
 *
 * Cada aba guarda o próprio estado (posição de rolagem) com um SaveableStateHolder.
 */
@Composable
fun HomeScreen(
    preferences: AppPreferences,
    onOpenExercise: (prescribedId: String, date: LocalDate) -> Unit,
    onOpenStudent: (studentId: String) -> Unit,
    onNewStudent: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: StudentHomeViewModel = viewModel {
        StudentHomeViewModel(createSavedStateHandle(), container.gymRepository, container.preferencesRepository)
    }
    val messenger = LocalUserMessenger.current
    val res = LocalResources.current

    val tabs = HomeTab.tabsFor(preferences.mode)
    var selectedTab by rememberSaveable { mutableStateOf(tabs.first()) }
    // Ao trocar de modo pelo Perfil, a aba Perfil continua aberta (ela existe nos dois modos).
    val currentTab = if (selectedTab in tabs) selectedTab else HomeTab.PROFILE
    val stateHolder = rememberSaveableStateHolder()

    Scaffold(
        containerColor = AppTheme.colors.background,
        snackbarHost = { AppSnackbarHost() },
        bottomBar = {
            NavigationBar(
                containerColor = AppTheme.colors.surface,
                tonalElevation = 0.dp,
                modifier = Modifier.testTag(TestTags.BOTTOM_BAR),
            ) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == currentTab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(painterResource(tab.iconRes), contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AppTheme.colors.onAccent,
                            selectedTextColor = AppTheme.colors.textPrimary,
                            indicatorColor = AppTheme.colors.accentContainer,
                            unselectedIconColor = AppTheme.colors.textSecondary,
                            unselectedTextColor = AppTheme.colors.textSecondary,
                        ),
                    )
                }
            }
        },
        // A barra inferior já trata a barra de navegação; aqui só a status bar.
        contentWindowInsets = WindowInsets.statusBars,
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            stateHolder.SaveableStateProvider(currentTab.name) {
                when (currentTab) {
                    HomeTab.TODAY -> {
                        val state by viewModel.todayState.collectAsStateWithLifecycle()
                        state?.let { today ->
                            TodayTab(
                                state = today,
                                onBackToToday = viewModel::selectToday,
                                onRestartDay = viewModel::restartSelectedDay,
                                onOpenWeek = { selectedTab = HomeTab.WEEK },
                                onOpenExercise = { item -> onOpenExercise(item.exercise.id, viewModel.currentSelectedDate()) },
                                onToggleExercise = viewModel::toggleExercise,
                                onToggleCardio = { item -> viewModel.toggleCardio(item.cardio.id) },
                            )
                        } ?: NotFoundScreen(onBack = { selectedTab = HomeTab.PROFILE })
                    }
                    HomeTab.WEEK -> {
                        val state by viewModel.weekState.collectAsStateWithLifecycle()
                        state?.let { week ->
                            WeekTab(
                                state = week,
                                onDayClick = { day ->
                                    viewModel.selectDate(day.date)
                                    selectedTab = HomeTab.TODAY
                                },
                            )
                        } ?: NotFoundScreen(onBack = { selectedTab = HomeTab.PROFILE })
                    }
                    HomeTab.STUDENTS -> StudentsTab(onOpenStudent = onOpenStudent, onNewStudent = onNewStudent)
                    HomeTab.PROFILE -> {
                        val state by viewModel.profileState.collectAsStateWithLifecycle()
                        state?.let { profile ->
                            ProfileTab(
                                state = profile,
                                mode = preferences.mode,
                                darkTheme = preferences.darkTheme,
                                actions = ProfileActions(
                                    onModeChange = viewModel::setMode,
                                    onDarkThemeChange = viewModel::setDarkTheme,
                                    onResetDemo = {
                                        viewModel.resetDemoData()
                                        messenger.show(res.getString(R.string.message_demo_restored))
                                    },
                                    onReload = viewModel::reloadData,
                                    onSimulateError = viewModel::simulateLoadError,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
