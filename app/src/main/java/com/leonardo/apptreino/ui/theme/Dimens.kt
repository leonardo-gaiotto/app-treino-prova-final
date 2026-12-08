package com.leonardo.apptreino.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Espaçamentos em escala de 4dp. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val huge = 48.dp

    /** Margem lateral das telas. */
    val screen = 20.dp

    /** Espaço no fim das listas que têm botão flutuante por cima. */
    val fabClearance = 96.dp
}

/** Cantos arredondados. */
object Shapes {
    val card = RoundedCornerShape(20.dp)
    val medium = RoundedCornerShape(14.dp)
    val small = RoundedCornerShape(10.dp)
    val pill = RoundedCornerShape(percent = 50)
}

/** Tamanhos fixos de componentes. */
object Sizes {
    val touchTarget = 48.dp
    val iconSmall = 16.dp
    val iconMedium = 20.dp
    val icon = 24.dp
    val checkButton = 40.dp
    val thumbnailCardWidth = 100.dp
    val thumbnailCardHeight = 68.dp
    val thumbnailSmallWidth = 64.dp
    val thumbnailSmallHeight = 40.dp
    val heroHeight = 248.dp
    val avatarLarge = 84.dp
    val avatarMedium = 48.dp
    val letterBadge = 56.dp
    val indexBadge = 22.dp
    val stepNumber = 28.dp
    val progressTrack = 8.dp
    val progressTrackSmall = 4.dp
    val sparklineHeight = 56.dp
    val chartHeight = 200.dp
    val playButtonSmall = 32.dp
    val playButtonLarge = 72.dp
    val weekDayColumn = 52.dp
    val stepperButton = 40.dp
    val strokeThin = 1.dp
    val strokeSelected = 2.dp
    val loadingLogo = 96.dp
}
