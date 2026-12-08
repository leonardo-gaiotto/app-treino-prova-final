package com.leonardo.apptreino.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.leonardo.apptreino.AppContainer

/**
 * Dá acesso ao [AppContainer] (repositórios) dentro da interface, para criar os ViewModels.
 * É fornecido uma única vez pela [MainActivity].
 */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer não foi fornecido") }
