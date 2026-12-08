package com.leonardo.apptreino.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leonardo.apptreino.R
import com.leonardo.apptreino.data.model.CatalogExercise
import com.leonardo.apptreino.data.model.MuscleGroup
import com.leonardo.apptreino.ui.components.AppCard
import com.leonardo.apptreino.ui.components.AppTopBar
import com.leonardo.apptreino.ui.components.ChoiceChip
import com.leonardo.apptreino.ui.components.EmptyState
import com.leonardo.apptreino.ui.components.Pill
import com.leonardo.apptreino.ui.components.SearchField
import com.leonardo.apptreino.ui.components.TestTags
import com.leonardo.apptreino.ui.components.VideoThumbnail
import com.leonardo.apptreino.ui.components.YouTube
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Shapes
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing

/**
 * Catálogo de exercícios, aberto pelo editor de treino. Tocar em um exercício o devolve
 * ao editor (que abre a prescrição) e fecha o catálogo.
 */
@Composable
fun ExerciseCatalogScreen(viewModel: ExerciseCatalogViewModel, onBack: () -> Unit, onPick: (catalogId: String) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = AppTheme.colors.background,
        topBar = { AppTopBar(title = stringResource(R.string.catalog_title), onBack = onBack) },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            SearchField(
                value = state.query,
                onValueChange = viewModel::search,
                placeholder = stringResource(R.string.catalog_search_hint),
                modifier = Modifier.padding(horizontal = Spacing.screen),
            )
            // Filtro por grupo muscular: lista horizontal (LazyRow).
            LazyRow(
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                item(key = "all") {
                    ChoiceChip(
                        label = stringResource(R.string.catalog_filter_all),
                        selected = state.group == null,
                        onClick = { viewModel.selectGroup(null) },
                    )
                }
                items(MuscleGroup.entries, key = { it.name }) { group ->
                    ChoiceChip(
                        label = stringResource(group.labelRes),
                        selected = state.group == group,
                        onClick = { viewModel.selectGroup(group) },
                    )
                }
            }
            if (state.isEmpty) {
                EmptyState(
                    message = stringResource(R.string.catalog_empty),
                    actionLabel = if (state.hasFilters) stringResource(R.string.action_clear_filters) else null,
                    onAction = viewModel::clearFilters,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(TestTags.CATALOG_LIST),
                    contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    items(state.results, key = { it.id }) { exercise ->
                        CatalogItem(exercise = exercise, onClick = { onPick(exercise.id) }, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogItem(exercise: CatalogExercise, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(Spacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = Sizes.thumbnailCardWidth, height = Sizes.thumbnailCardHeight)
                    .clip(Shapes.small),
            ) {
                VideoThumbnail(
                    videoId = exercise.youtubeVideoId,
                    size = YouTube.Thumbnail.MEDIUM,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    exercise.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    exercise.target,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Pill(text = stringResource(exercise.group.labelRes))
            }
            Icon(
                painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.cd_add_exercise, exercise.name),
                tint = AppTheme.colors.accent,
                modifier = Modifier.padding(horizontal = Spacing.sm),
            )
        }
    }
}

