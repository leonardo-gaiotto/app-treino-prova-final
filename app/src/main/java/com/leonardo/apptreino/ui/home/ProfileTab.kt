package com.leonardo.apptreino.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.leonardo.apptreino.BuildConfig
import com.leonardo.apptreino.R
import com.leonardo.apptreino.data.model.AppMode
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.Avatar
import com.leonardo.apptreino.ui.components.ConfirmDialog
import com.leonardo.apptreino.ui.components.Divider
import com.leonardo.apptreino.ui.components.InfoRow
import com.leonardo.apptreino.ui.components.Overline
import com.leonardo.apptreino.ui.components.StatRow
import com.leonardo.apptreino.ui.components.StatTile
import com.leonardo.apptreino.ui.components.TestTags
import com.leonardo.apptreino.ui.format.Formatters
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing

/** Ações da aba Perfil (agrupadas para a assinatura da função ficar legível). */
data class ProfileActions(
    val onModeChange: (AppMode) -> Unit,
    val onDarkThemeChange: (Boolean) -> Unit,
    val onResetDemo: () -> Unit,
    val onReload: () -> Unit,
    val onSimulateError: () -> Unit,
)

/** Aba "Perfil": troca entre os modos Aluno e Coach, estatísticas e preferências. */
@Composable
fun ProfileTab(
    state: ProfileUiState,
    mode: AppMode,
    darkTheme: Boolean,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
) {
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val isCoach = mode == AppMode.COACH

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.PROFILE_LIST),
        contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, top = Spacing.xl, bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        item(key = "header") { ProfileHeader(state = state, isCoach = isCoach) }
        item(key = "mode") { ModeSelector(mode = mode, onModeChange = actions.onModeChange) }
        if (isCoach) {
            item(key = "coach_stats") { CoachStats(state) }
            item(key = "coach_tip") { CoachTip() }
        } else {
            item(key = "student_stats") { StudentStats(state) }
            item(key = "plan") { PlanCard(state) }
            item(key = "coach") { CoachCard() }
        }
        item(key = "settings") {
            SettingsCard(
                darkTheme = darkTheme,
                onDarkThemeChange = actions.onDarkThemeChange,
                onResetDemo = { confirmReset = true },
            )
        }
        item(key = "demo") { DemoCard(onReload = actions.onReload, onSimulateError = actions.onSimulateError) }
        item(key = "version") {
            Text(
                stringResource(R.string.profile_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_reset_demo_title),
            message = stringResource(R.string.dialog_reset_demo_message),
            confirmLabel = stringResource(R.string.action_restore),
            onConfirm = {
                confirmReset = false
                actions.onResetDemo()
            },
            onDismiss = { confirmReset = false },
            destructive = true,
        )
    }
}

@Composable
private fun ProfileHeader(state: ProfileUiState, isCoach: Boolean) {
    val name = if (isCoach) stringResource(R.string.coach_name) else state.studentName
    val subtitle = if (isCoach) {
        stringResource(R.string.coach_role)
    } else {
        stringResource(R.string.profile_student_subtitle, stringResource(state.goal.labelRes))
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(name = name, colorIndex = if (isCoach) 1 else 0, size = Sizes.avatarLarge)
        Spacer(Modifier.size(Spacing.md))
        Text(name, style = MaterialTheme.typography.headlineSmall, color = AppTheme.colors.textPrimary, modifier = Modifier.semantics { heading() })
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textSecondary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeSelector(mode: AppMode, onModeChange: (AppMode) -> Unit) {
    val colors = AppTheme.colors
    Column {
        Text(stringResource(R.string.profile_mode_label), style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
        Spacer(Modifier.size(Spacing.sm))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val options = listOf(AppMode.STUDENT to R.string.mode_student, AppMode.COACH to R.string.mode_coach)
            options.forEachIndexed { index, (option, label) ->
                SegmentedButton(
                    selected = mode == option,
                    onClick = { onModeChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.accentContainer,
                        activeContentColor = colors.onAccent,
                        activeBorderColor = colors.accentContainer,
                        inactiveContainerColor = colors.surface,
                        inactiveContentColor = colors.textPrimary,
                        inactiveBorderColor = colors.outline,
                    ),
                    label = { Text(stringResource(label)) },
                )
            }
        }
    }
}

@Composable
private fun StudentStats(state: ProfileUiState) {
    val res = LocalResources.current
    StatRow {
        StatTile(Formatters.integer(res, state.completedWorkouts), stringResource(R.string.profile_stat_workouts), Modifier.weight(1f))
        StatTile(Formatters.integer(res, state.completedExercises), stringResource(R.string.profile_stat_exercises), Modifier.weight(1f))
        StatTile(Formatters.integer(res, state.activeDaysThisWeek), stringResource(R.string.profile_stat_active_days), Modifier.weight(1f))
    }
}

@Composable
private fun CoachStats(state: ProfileUiState) {
    val res = LocalResources.current
    StatRow {
        StatTile(Formatters.integer(res, state.coachStudents), stringResource(R.string.profile_stat_students), Modifier.weight(1f))
        StatTile(Formatters.integer(res, state.coachWorkouts), stringResource(R.string.profile_stat_coach_workouts), Modifier.weight(1f))
        StatTile(stringResource(R.string.today_progress_percent, state.coachWeekAverage), stringResource(R.string.profile_stat_week_average), Modifier.weight(1f))
    }
}

@Composable
private fun PlanCard(state: ProfileUiState) {
    val separator = stringResource(R.string.separator_dot)
    AppCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.profile_plan_title), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
        Spacer(Modifier.size(Spacing.xs))
        InfoRow(stringResource(R.string.plan_goal_label), stringResource(state.goal.labelRes))
        Divider()
        InfoRow(
            stringResource(R.string.plan_split_label),
            state.workoutLetters.joinToString(separator).ifEmpty { stringResource(R.string.plan_split_none) },
        )
        Divider()
        InfoRow(stringResource(R.string.plan_frequency_label), stringResource(R.string.plan_frequency_value, state.trainingDaysPerWeek))
    }
}

@Composable
private fun CoachCard() {
    AppCard(Modifier.fillMaxWidth()) {
        Overline(stringResource(R.string.profile_coach_overline))
        Spacer(Modifier.size(Spacing.sm))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name = stringResource(R.string.coach_name), colorIndex = 1)
            Spacer(Modifier.width(Spacing.md))
            Column {
                Text(stringResource(R.string.coach_name), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary)
                Text(stringResource(R.string.coach_role), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
            }
        }
        Spacer(Modifier.size(Spacing.md))
        Text(
            stringResource(R.string.coach_message),
            style = MaterialTheme.typography.bodyLarge,
            fontStyle = FontStyle.Italic,
            color = AppTheme.colors.textPrimary,
        )
    }
}

@Composable
private fun CoachTip() {
    AppCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.profile_coach_tip_title), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
        Spacer(Modifier.size(Spacing.xs))
        Text(stringResource(R.string.profile_coach_tip), style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textSecondary)
    }
}

@Composable
private fun SettingsCard(darkTheme: Boolean, onDarkThemeChange: (Boolean) -> Unit, onResetDemo: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Spacing.sm)) {
        Text(
            stringResource(R.string.profile_settings_title),
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.colors.textPrimary,
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        )
        SettingRow(
            iconRes = R.drawable.ic_dark_mode,
            title = stringResource(R.string.setting_dark_theme),
            summary = stringResource(R.string.setting_dark_theme_summary),
            modifier = Modifier.toggleable(value = darkTheme, role = Role.Switch, onValueChange = onDarkThemeChange),
        ) {
            Switch(
                checked = darkTheme,
                onCheckedChange = null, // a linha inteira é o controle (área de toque maior)
                colors = SwitchDefaults.colors(
                    checkedThumbColor = AppTheme.colors.onAccent,
                    checkedTrackColor = AppTheme.colors.accentContainer,
                    uncheckedThumbColor = AppTheme.colors.textSecondary,
                    uncheckedTrackColor = AppTheme.colors.surfaceVariant,
                    uncheckedBorderColor = AppTheme.colors.outline,
                ),
            )
        }
        SettingRow(
            iconRes = R.drawable.ic_restart,
            title = stringResource(R.string.setting_reset_demo),
            summary = stringResource(R.string.setting_reset_demo_summary),
            modifier = Modifier.clickable(onClick = onResetDemo),
        )
    }
}

@Composable
private fun DemoCard(onReload: () -> Unit, onSimulateError: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Spacing.sm)) {
        Column(Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)) {
            Text(stringResource(R.string.profile_demo_title), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
            Text(stringResource(R.string.profile_demo_subtitle), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
        }
        SettingRow(
            iconRes = R.drawable.ic_refresh,
            title = stringResource(R.string.setting_reload),
            summary = stringResource(R.string.setting_reload_summary),
            modifier = Modifier.clickable(onClick = onReload),
        )
        SettingRow(
            iconRes = R.drawable.ic_science,
            title = stringResource(R.string.setting_simulate_error),
            summary = stringResource(R.string.setting_simulate_error_summary),
            modifier = Modifier.clickable(onClick = onSimulateError),
        )
    }
}

@Composable
private fun SettingRow(
    @DrawableRes iconRes: Int,
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(AppTheme.colors.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(iconRes), contentDescription = null, tint = AppTheme.colors.textPrimary, modifier = Modifier.size(Sizes.iconMedium))
        }
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.textPrimary)
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
        }
        trailing?.let {
            Spacer(Modifier.width(Spacing.sm))
            it()
        }
    }
}
