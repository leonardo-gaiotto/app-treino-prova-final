package com.leonardo.apptreino

import android.app.Application

/**
 * Ponto de entrada do app, criado antes de qualquer tela.
 * Cria o [AppContainer] e já dispara o carregamento assíncrono dos dados.
 */
class AppTreinoApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.gymRepository.load()
    }
}
