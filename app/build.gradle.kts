plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.leonardo.apptreino"
    compileSdk {
        // O Compose 1.13 exige compilar com o Android 17 QPR (API 37.1).
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.leonardo.apptreino"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        // As versões do AGP e do Kotlin estão fixadas DE PROPÓSITO nas versões compatíveis com o
        // Android Studio 2026.1 (usado no desenvolvimento e na correção). Não avisar sobre versões novas.
        disable += setOf("AndroidGradlePluginVersion", "NewerVersionAvailable", "GradleDependency")
        warningsAsErrors = true
    }

    buildFeatures {
        // Toda a interface é feita em Jetpack Compose (nenhum layout XML).
        compose = true
        // Gera BuildConfig.VERSION_NAME (mostrado no Perfil).
        buildConfig = true
    }

    testOptions {
        unitTests {
            // O Robolectric precisa dos recursos (strings, temas) para rodar as telas nos testes.
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    // Base AndroidX + Splash Screen
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose + Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // ViewModel + coleta de estado ciente do ciclo de vida
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Navigation 3 (+ ViewModels com escopo de cada tela da pilha)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    // kotlinx.serialization (JSON dos dados e das rotas)
    implementation(libs.kotlinx.serialization.json)

    // Miniaturas dos vídeos do YouTube
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Testes unitários e de interface (rodam no computador, sem emulador)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
