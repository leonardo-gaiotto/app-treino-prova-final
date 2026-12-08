package com.leonardo.apptreino.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.core.net.toUri
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.leonardo.apptreino.R
import com.leonardo.apptreino.ui.theme.AppTheme
import com.leonardo.apptreino.ui.theme.Sizes

/** URLs dos vídeos do YouTube e abertura do vídeo. */
object YouTube {

    private val VIDEO_ID_PATTERN = Regex("^[A-Za-z0-9_-]{11}$")

    /** IDs do YouTube têm sempre 11 caracteres (letras, números, `-` e `_`). */
    fun isValidVideoId(videoId: String): Boolean = VIDEO_ID_PATTERN.matches(videoId)

    /** Tamanhos de miniatura (todos em 16:9, sem faixas pretas). */
    enum class Thumbnail(val fileName: String) {
        /** 320×180: leve, ideal para os cards da lista. */
        MEDIUM("mqdefault"),

        /** 1280×720: para a imagem grande do detalhe. */
        HD("maxresdefault"),
    }

    fun thumbnailUrl(videoId: String, size: Thumbnail): String = "https://img.youtube.com/vi/$videoId/${size.fileName}.jpg"

    fun watchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

    /**
     * Abre o vídeo com uma Intent IMPLÍCITA (ACTION_VIEW): o Android escolhe quem trata o
     * link: o app do YouTube, se instalado, ou o navegador.
     * @return `false` se nenhum app no aparelho conseguir abrir o link.
     */
    fun openVideo(context: Context, videoId: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, watchUrl(videoId).toUri())
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}

/**
 * Miniatura do vídeo, baixada da internet de forma assíncrona (Coil).
 * Enquanto carrega mostra um "brilho" animado; se falhar (sem internet), um ícone neutro.
 */
@Composable
fun VideoThumbnail(
    videoId: String,
    size: YouTube.Thumbnail,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val context = LocalContext.current
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(YouTube.thumbnailUrl(videoId, size))
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .background(AppTheme.colors.surfaceVariant)
            .alpha(if (dimmed) DIMMED_ALPHA else 1f),
        loading = { ThumbnailPlaceholder(loading = true) },
        error = { ThumbnailPlaceholder(loading = false) },
    )
}

private const val DIMMED_ALPHA = 0.5f

@Composable
private fun ThumbnailPlaceholder(loading: Boolean) {
    val alpha = if (loading) {
        val transition = rememberInfiniteTransition(label = "shimmer")
        val value by transition.animateFloat(
            initialValue = SHIMMER_MIN,
            targetValue = SHIMMER_MAX,
            animationSpec = infiniteRepeatable(tween(durationMillis = SHIMMER_MS), RepeatMode.Reverse),
            label = "shimmerAlpha",
        )
        value
    } else {
        1f
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(alpha)
            .background(AppTheme.colors.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (!loading) {
            Icon(
                painter = painterResource(R.drawable.ic_fitness),
                contentDescription = null,
                tint = AppTheme.colors.textSecondary,
                modifier = Modifier.size(Sizes.icon),
            )
        }
    }
}

private const val SHIMMER_MIN = 0.4f
private const val SHIMMER_MAX = 1f
private const val SHIMMER_MS = 700

/** Botão redondo de "play" desenhado sobre a miniatura. */
@Composable
fun PlayBadge(modifier: Modifier = Modifier, size: Dp = Sizes.playButtonSmall) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(AppTheme.colors.scrimStrong),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_play),
            contentDescription = null,
            tint = AppTheme.colors.textOnMedia,
            modifier = Modifier.padding(size / 4),
        )
    }
}
