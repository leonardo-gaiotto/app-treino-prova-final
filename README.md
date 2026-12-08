# AppTreino

## Objetivo do aplicativo

O **AppTreino** conecta o personal trainer (**coach**) aos seus **alunos**.

- O **coach** cadastra alunos, monta o treino de cada um escolhendo exercícios em um catálogo com
  vídeos do YouTube e acompanha a evolução das cargas semana a semana.
- O **aluno** abre o app na academia, vê o treino do dia, assiste ao vídeo de execução e
  **registra cada série** (repetições e carga). O app compara o que foi feito com o que o coach
  pediu.

Detalhes técnicos:

- Android nativo em **Kotlin**, com a interface **100% em Jetpack Compose** (nenhum layout XML).
- **Navigation 3** em uma única Activity (`MainActivity`).
- Material Design 3, com tema escuro por padrão e destaque verde-limão.
- Os dados ficam salvos no próprio aparelho, em arquivos JSON gravados com **kotlinx.serialization**.
- **Não usa API, não precisa de login e não tem nenhuma chave ou senha.**

---

## Pré-requisitos

| O quê | Versão | Observação |
|---|---|---|
| **Android Studio** | **2026.1.4** ou mais recente | O projeto usa o Android Gradle Plugin 9.4.1 |
| **Android SDK Platform** | **37.1** (Android 17 QPR) | O Compose 1.13 exige compilar com a API 37.1. Se faltar, instale em *Tools › SDK Manager* ou aceite a instalação sugerida no *Sync* |
| **JDK** | 25 (Gradle) / 17 (bytecode) | Já vem embutido no Android Studio. Se não houver JDK 25, o Gradle baixa um sozinho (`gradle/gradle-daemon-jvm.properties`) |
| **Gradle** | 9.6.0 | Baixado automaticamente pelo *Gradle Wrapper* (`gradlew`) |
| **Internet** | | Na primeira compilação (Gradle e bibliotecas) e no app (miniaturas dos vídeos) |
| **Aparelho** | Android 8.0 (API 26) ou mais novo | Emulador ou celular com depuração USB |

> **Credenciais:** o projeto **não usa** chaves de API, senhas nem nenhuma outra credencial, então
> **não existe** `secrets.properties` para configurar. Mesmo assim, `secrets.properties`,
> `local.properties` e arquivos de assinatura (`*.jks`, `*.keystore`) estão no `.gitignore` por
> segurança.

---

## Como compilar e executar localmente

### Opção 1: Android Studio (recomendado)
1. Clone o repositório:
   ```bash
   git clone https://github.com/leonardo-gaiotto/app-treino-prova-final.git
   ```
2. No Android Studio, use **File › Open** e selecione a pasta `app-treino-prova-final`.
3. Aguarde o **Gradle Sync** terminar. Na primeira vez ele baixa as dependências e pode pedir
   para instalar o SDK 37.1.
4. Escolha um emulador ou um celular e clique em **Run ▶** (configuração `app`).

O `local.properties`, com o caminho do Android SDK, é criado automaticamente pelo Android Studio.
Não é preciso alterar nenhum arquivo do projeto.

### Opção 2: linha de comando
É preciso ter o Android SDK instalado e o `local.properties` (com `sdk.dir=...`) ou a variável
`ANDROID_HOME` apontando para ele.

```bash
# Windows (PowerShell)
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`. Para instalar:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Usando o app

- Na **primeira abertura**, o app mostra a tela de carregamento e cria os dados de demonstração:
  5 alunos, treinos e cerca de 6 semanas de histórico. Esses dados vêm de
  `app/src/main/assets/data/*.json`.
- O app abre no **modo Aluno** (Leonardo), com as abas **Hoje**, **Semana** e **Perfil**.
- Para ver o **modo Coach**, vá em **Perfil › Usar o app como › Coach**. Aparecem as abas
  **Alunos** e **Perfil**.
- Tudo o que é registrado ou alterado é **salvo no aparelho** e continua lá ao reabrir o app.
- A **Área de demonstração** do Perfil serve para ver cada estado da interface:
  - **Recarregar dados** mostra a tela de carregamento;
  - **Simular erro ao carregar** mostra a tela de erro, com o botão **Tentar novamente**;
  - **Restaurar dados de demonstração** volta tudo ao estado inicial.

### Telas
| Tela | O que faz |
|---|---|
| **Início** (abas Hoje, Semana, Alunos, Perfil) | Treino do dia com progresso, visão da semana, lista de alunos com busca, perfil e preferências |
| **Detalhe do exercício** | Vídeo, prescrição do coach e **registro das séries** com − / + e ✓, comparando com o previsto |
| **Cadastro de aluno** | Formulário validado (nome, objetivo, idade, peso, altura e observação opcional), com cálculo de IMC |
| **Painel do aluno** | Abas Resumo, Treinos e Evolução (gráficos de carga por exercício) |
| **Histórico do exercício** | Números principais, gráfico com grade e todas as sessões |
| **Editor de treino** | Nome, dias da semana, exercícios (reordenar, editar, remover) e cardio, com validação |
| **Catálogo de exercícios** | 29 exercícios, com busca por nome e filtro por grupo muscular; devolve o escolhido ao editor |

---

## Onde está cada requisito do trabalho

| Requisito | Onde está no código |
|---|---|
| **No mínimo 3 telas conectadas, todas em Compose, sem XML** | 7 telas em `ui/*/…Screen.kt`, conectadas em `ui/navigation/AppNavigation.kt`. Não existe a pasta `res/layout`, e o `build.gradle.kts` usa `buildFeatures.compose = true` |
| **LazyColumn / LazyRow** | `LazyColumn` em todas as listas (`TodayTab`, `WeekTab`, `StudentsTab`, `ProfileTab`, `ExerciseDetailScreen`, `StudentDashboardScreen`, `ExerciseHistoryScreen`, `WorkoutEditorScreen`, `ExerciseCatalogScreen`). `LazyRow` nos chips de grupo muscular de `ExerciseCatalogScreen` |
| **ViewModel gerenciando o estado da UI** | Um ViewModel por tela (`…ViewModel.kt`), cada um com `StateFlow<…UiState>` coletado por `collectAsStateWithLifecycle()`. O editor guarda o rascunho no `SavedStateHandle` e sobrevive à rotação e ao fim do processo |
| **Operação assíncrona com coroutine** | `data/GymRepository.kt`: `load()` lê o JSON salvo e os assets em `Dispatchers.IO` (`data/local/JsonFileStore.kt` e `SeedDataSource.kt`). Cada alteração agenda uma gravação com *debounce* (`scheduleSave()`) |
| **Feedback para cada estado (carregando, erro, sucesso, lista vazia)** | Carregando e erro: `ui/AppRoot.kt`, com `LoadingScreen` e `ErrorScreen` em `ui/components/States.kt`. Sucesso: o conteúdo de cada tela e as mensagens (*snackbar*) de `UserMessages.kt`. Lista vazia: `EmptyState` (nenhum aluno, busca sem resultado, catálogo filtrado, aluno sem treinos, sem evolução), além do cartão de dia de descanso. Item não encontrado: `NotFoundScreen` |
| **Navigation 3 em uma única Activity** | `ui/MainActivity.kt` é a única Activity do `AndroidManifest.xml`. Usa `rememberNavBackStack` + `NavDisplay`, com rotas `@Serializable` em `ui/navigation/Routes.kt` e resultado do catálogo para o editor via `ResultEventBus` |
| **Valores opcionais (`String?`, `Int?`)** | `Student.notes: String?`, `PrescribedExercise.coachNote: String?`, `Cardio.note: String?`, `WorkoutEditorRoute.workoutId: String?` (`null` = treino novo), `StudentInput.goal: Goal?`, mensagens de erro `Int?` nos validadores, `StudentFormUiState.bmi: Double?`. São tratados com `?.`, `?:`, `let` e `toIntOrNull()`, sem nenhum `!!` |
| **kotlinx.serialization** | Modelos `@Serializable` em `data/model/`, serializadores próprios para `LocalDate` e `DayOfWeek` em `data/serialization/Serializers.kt`, leitura e gravação em `JsonFileStore`, rotas de navegação e rascunho do editor |
| **Dados sensíveis fora do repositório** | O app não tem nenhuma credencial. `secrets.properties`, `local.properties`, `*.jks` e `*.keystore` estão no `.gitignore` |
| **Dados sensíveis fora dos logs (Logcat)** | O código não tem nenhuma chamada de log: nenhum `Log.*`, `println` ou `printStackTrace` |

---

## Arquitetura

```
AppContainer.kt      Injeção de dependências manual: cria o repositório e as preferências uma vez
data/model/          Modelos imutáveis e @Serializable (Student, Workout, PrescribedExercise, Cardio,
                     CatalogExercise, logs das séries) e enums
data/local/          JsonFileStore (lê/grava JSON de forma atômica em Dispatchers.IO) e
                     SeedDataSource (lê os assets)
data/                GymRepository (estado único + status Loading/Ready/Failed), GymState,
                     PreferencesRepository, DemoDataFactory
domain/              Regras puras e testáveis: progresso, sequência, evolução, comparação
                     coach × aluno, busca no catálogo e validações
ui/navigation/       Rotas (@Serializable) e o NavDisplay do Navigation 3
ui/<tela>/           Uma pasta por tela: …Screen.kt (Compose) + …ViewModel.kt (estado)
ui/components/       Componentes reutilizáveis: cards, controles, gráfico (Canvas), estados
ui/theme/            Cores, tipografia, dimensões e tema Material 3
ui/format/           Formatação de números, datas e textos; filtros dos campos numéricos
```

Os dados fluem em uma só direção:

1. o **repositório** expõe `StateFlow<GymState>` e `StateFlow<DataStatus>`;
2. cada **ViewModel** combina esses fluxos e gera o `UiState` da tela;
3. a **tela** Compose apenas desenha o estado e repassa as ações do usuário ao ViewModel.

As decisões técnicas estão explicadas em perguntas e respostas no arquivo
[`DECISOES_TECNICAS.md`](DECISOES_TECNICAS.md).

---

## Bibliotecas

Todas vêm do Google Maven e do Maven Central e estão declaradas em `gradle/libs.versions.toml`.

| Biblioteca | Versão | Para que serve |
|---|---|---|
| Jetpack Compose (BOM) + Material 3 | 2026.12.00 | Toda a interface |
| Navigation 3 (`navigation3-runtime` e `navigation3-ui`) | 1.2.2 | Pilha de navegação em uma única Activity |
| Lifecycle (`viewmodel-compose`, `runtime-compose`, `viewmodel-navigation3`) | 2.11.1 | ViewModel por tela, `collectAsStateWithLifecycle` e `SavedStateHandle` |
| Activity Compose | 1.13.0 | `setContent`, `enableEdgeToEdge`, `BackHandler` |
| kotlinx.serialization JSON | 1.13.0 | Arquivos de dados, rotas e rascunho do editor |
| Core KTX / Core SplashScreen | 1.19.1 / 1.2.0 | Extensões do Android e splash screen |
| Coil 3 (`coil-compose` + `coil-network-okhttp`) | 3.6.3 | Miniaturas dos vídeos do YouTube |
| JUnit 4, kotlinx-coroutines-test, Robolectric, Compose UI Test | 4.13.2 / 1.11.0 / 4.18.1 / BOM | Testes (rodam no computador, sem emulador) |

Plugins de build: **Android Gradle Plugin 9.4.1** e **Kotlin 2.4.20** (com os plugins Compose e
Serialization). O gráfico de evolução é desenhado à mão com `Canvas`, sem biblioteca de gráficos.

---

## Testes

```bash
./gradlew testDebugUnitTest   # 84 testes (JVM + Robolectric, sem emulador)
./gradlew lintDebug           # análise estática: 0 problemas, com avisos tratados como erro
```

| Arquivo | O que testa |
|---|---|
| `domain/*Test.kt` | Progresso do dia e da semana, sequência, evolução, comparação coach × aluno, busca no catálogo, validações |
| `data/SerializationTest.kt` | Ida e volta JSON de todos os modelos, campos opcionais e serializadores de data |
| `data/SeedDataTest.kt` | Os arquivos reais de `assets/data` são válidos e coerentes |
| `data/GymRepositoryTest.kt` | Carregamento assíncrono (carregando → pronto), JSON corrompido → erro, tentar novamente, alterações e gravação com *debounce* |
| `data/LocalStorageTest.kt` | Gravação atômica dos arquivos e preferências |
| `ui/ViewModelsTest.kt` | Estados de tela dos ViewModels (formulário, editor, registro das séries, catálogo) |
| `ui/AppFlowTest.kt` | A interface real em Robolectric: carregamento → app, abrir o detalhe e voltar, modo coach → painel do aluno, erro simulado → tentar novamente, erros de validação do cadastro |
