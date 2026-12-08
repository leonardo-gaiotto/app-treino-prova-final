package com.leonardo.apptreino.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.leonardo.apptreino.AppTreinoApplication

/**
 * A ÚNICA Activity do app. Toda a interface é feita em Jetpack Compose e a troca de telas
 * é feita pelo Navigation 3 (ver [com.leonardo.apptreino.ui.navigation.AppNavigation]).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AppTreinoApplication).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AppRoot()
            }
        }
    }
}
