// Arquivo de build da raiz: só declara os plugins usados pelo módulo :app.
plugins {
    alias(libs.plugins.android.application) apply false
    // O AGP 9 já traz Kotlin embutido; declarar o plugin aqui apenas define a VERSÃO do
    // compilador Kotlin, compatível com as bibliotecas AndroidX/Coil mais recentes.
    alias(libs.plugins.kotlin.android) apply false
    // Compilador do Jetpack Compose e da kotlinx.serialization (mesma versão do Kotlin).
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
