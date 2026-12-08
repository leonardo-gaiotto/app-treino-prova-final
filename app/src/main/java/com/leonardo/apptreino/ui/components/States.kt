package com.leonardo.apptreino.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leonardo.apptreino.R
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Sizes
import com.leonardo.apptreino.ui.theme.Spacing

/*
 * Componentes de FEEDBACK dos estados da interface: carregando, erro, lista vazia e
 * conteúdo não encontrado. Todas as telas usam os mesmos, para o app ser consistente.
 */

/** Tela inteira de carregamento, com o logo do app e uma mensagem. */
@Composable
fun LoadingScreen(title: String, message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .safeDrawingPadding()
            .testTag(TestTags.LOADING),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(Spacing.xxxl)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            Image(
                painter = painterResource(R.drawable.ic_splash_logo),
                contentDescription = null,
                modifier = Modifier.size(Sizes.loadingLogo),
            )
            CircularProgressIndicator(color = AppTheme.colors.accentContainer, trackColor = AppTheme.colors.surfaceVariant)
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = AppTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Tela inteira de erro, com a ação principal (ex.: "Tentar novamente") e uma
 * ação secundária opcional (ex.: "Restaurar dados de demonstração").
 */
@Composable
fun ErrorScreen(
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .safeDrawingPadding()
            .testTag(TestTags.ERROR),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            modifier = Modifier
                .widthIn(max = 400.dp)
                .padding(Spacing.xxxl),
        ) {
            Box(
                modifier = Modifier
                    .size(Sizes.avatarLarge)
                    .clip(CircleShape)
                    .background(AppTheme.colors.errorSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_warning),
                    contentDescription = null,
                    tint = AppTheme.colors.error,
                    modifier = Modifier.size(40.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = AppTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            PrimaryButton(text = primaryLabel, onClick = onPrimary, iconRes = R.drawable.ic_restart, modifier = Modifier.fillMaxWidth())
            if (secondaryLabel != null && onSecondary != null) {
                SecondaryButton(text = secondaryLabel, onClick = onSecondary, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Estado de lista vazia: ícone, mensagem e uma ação opcional. */
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int = R.drawable.ic_search,
    title: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xxxl, horizontal = Spacing.xxl)
            .testTag(TestTags.EMPTY),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(Sizes.letterBadge)
                .clip(CircleShape)
                .background(AppTheme.colors.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(iconRes), contentDescription = null, tint = AppTheme.colors.textSecondary)
        }
        title?.let {
            Text(it, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary, textAlign = TextAlign.Center)
        }
        Text(message, style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.textSecondary, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            SecondaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

/** Conteúdo que não existe mais (ex.: o coach excluiu o treino com a tela aberta). */
@Composable
fun NotFoundScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    ErrorScreen(
        title = stringResource(R.string.not_found_title),
        message = stringResource(R.string.not_found_message),
        primaryLabel = stringResource(R.string.action_back),
        onPrimary = onBack,
        modifier = modifier,
    )
}

/** Identificadores usados pelos testes de interface para encontrar elementos. */
object TestTags {
    const val LOADING = "loading"
    const val ERROR = "error"
    const val EMPTY = "empty"
    const val BOTTOM_BAR = "bottom_bar"
    const val TODAY_LIST = "today_list"
    const val STUDENT_LIST = "student_list"
    const val CATALOG_LIST = "catalog_list"
    const val SET_LIST = "set_list"
    const val EVOLUTION_LIST = "evolution_list"
    const val EDITOR_LIST = "editor_list"
    const val PROFILE_LIST = "profile_list"
}
