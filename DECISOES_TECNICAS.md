# Decisões técnicas: perguntas e respostas

Este arquivo explica as principais escolhas do projeto, no formato de perguntas que podem surgir
na apresentação.

---

## Interface e navegação

**1. Por que Jetpack Compose?**
É o requisito do trabalho e o caminho atual do Android. A tela vira uma **função do estado**:
o ViewModel publica um `UiState` e a função `@Composable` desenha esse estado. Não existe a
pasta `res/layout`. Os recursos que continuam em XML são só textos (`strings.xml`), ícones
vetoriais (`drawable`) e o tema da splash screen, porque o Android lê esses arquivos antes de o
Compose existir.

**2. Como funciona o Navigation 3?**
A pilha de navegação é uma lista de rotas que o próprio app controla
(`rememberNavBackStack(HomeRoute)`):
- abrir uma tela = `backStack.add(rota)`;
- voltar = `backStack.removeLastOrNull()`.

O `NavDisplay`, em `ui/navigation/AppNavigation.kt`, mostra sempre a rota do topo e trata o
botão e o gesto de voltar. Tudo roda em uma **única Activity** (`MainActivity`).

**3. O que são as rotas e por que são `@Serializable`?**
Cada tela tem uma rota em `ui/navigation/Routes.kt`, que guarda só os **IDs** de que a tela
precisa. Por exemplo, `StudentDashboardRoute(studentId)` e
`WorkoutEditorRoute(studentId, workoutId: String? = null)`, onde `null` significa "treino novo".
Como são `@Serializable`, a pilha inteira é salva e restaurada quando o Android encerra o
processo em segundo plano.

**4. O que são os "decoradores" do `NavDisplay`?**
São três:
- `rememberSaveableStateHolderNavEntryDecorator` guarda o estado de cada tela da pilha (rolagem,
  aba aberta);
- `rememberViewModelStoreNavEntryDecorator` dá a cada tela o seu próprio `ViewModelStore`, então
  o ViewModel vive enquanto a tela estiver na pilha e é destruído quando ela sai;
- `rememberResultEventBusNavEntryDecorator` é o "barramento de resultados" da pergunta 5.

**5. Como o catálogo devolve o exercício escolhido para o editor?**
O catálogo chama `resultBus.sendResult(CatalogPick(catalogId))` e volta. O editor recebe o
resultado com `ResultEffect<CatalogPick> { viewModel.onExercisePicked(it.catalogId) }`, que abre
a folha de prescrição já com o exercício escolhido. As duas telas não se conhecem: só
compartilham o tipo `CatalogPick`.

**6. Como funcionam as abas da tela inicial?**
A tela inicial (`HomeScreen`) é uma rota só, com uma `NavigationBar`. As abas mudam com o modo:
- **Aluno**: Hoje, Semana e Perfil;
- **Coach**: Alunos e Perfil.

A aba escolhida fica em `rememberSaveable`. Como trocar de aba não empilha nada, o "voltar" sai
do app em vez de passear pelas abas.

**7. Como as listas são feitas?**
Com `LazyColumn` e `LazyRow`, que só compõem os itens visíveis. Cada item tem uma **`key`
estável** (o ID do exercício, do aluno ou da sessão), assim o Compose reaproveita o item certo
quando a lista muda, inclusive ao reordenar exercícios no editor. A `LazyRow` aparece nos chips
de grupo muscular do catálogo.

---

## Estado, ViewModel e coroutines

**8. Como o código está organizado?**
Em três camadas:
- **data**: modelos, arquivos JSON e repositórios;
- **domain**: regras puras, sem Android;
- **ui**: uma pasta por tela, com `…Screen.kt` (Compose) e `…ViewModel.kt` (estado).

O `AppContainer` cria as dependências uma única vez (injeção de dependências manual) e as entrega
às telas pelo `LocalAppContainer`.

**9. Como o ViewModel gerencia o estado da tela?**
Cada ViewModel combina os `StateFlow`s do repositório (`combine`, `map`) e expõe um
`StateFlow<…UiState>` com `stateIn(viewModelScope, WhileSubscribed(5_000), inicial)`. A tela
coleta com `collectAsStateWithLifecycle()`, que só observa enquanto a tela está visível. Os
5 segundos evitam refazer o trabalho numa rotação. As ações do usuário viram chamadas de função
no ViewModel (`changeLoad`, `toggleDay`, `save`…). A tela nunca altera dados diretamente.

**10. O que acontece ao girar a tela ou quando o Android encerra o app em segundo plano?**
- Ao **girar**, o ViewModel sobrevive e nada se perde.
- No **fim do processo**, o rascunho do editor de treino (`WorkoutDraft`) volta inteiro, porque é
  serializado em JSON dentro do `SavedStateHandle`.
- Os campos de texto usam `rememberSaveable`.
- Os dados já registrados estão gravados em arquivo.

**11. Onde estão as operações assíncronas com coroutines?**
No `GymRepository`:
- `load()` faz um `scope.launch` que lê o arquivo salvo e os assets em `Dispatchers.IO`
  (`JsonFileStore.read()` e `SeedDataSource`, com `withContext`). Enquanto isso, o status é
  `Loading`; no fim, vira `Ready` ou `Failed(erro)`.
- Cada alteração chama `scheduleSave()`, que cancela a gravação pendente e agenda outra para
  400 ms depois (*debounce*). Assim, tocar dez vezes no **+** gera **uma** gravação só.

As coroutines usam o escopo da aplicação (`applicationScope` com `SupervisorJob`), para que a
gravação não seja cancelada quando a tela fecha.

**12. Como cada estado (carregando, erro, sucesso, vazio) aparece na tela?**
O `AppRoot` observa o `DataStatus` do repositório e troca de tela com uma animação
(`AnimatedContent`):

| Estado | O que aparece |
|---|---|
| `Loading` | `LoadingScreen`, com indicador e texto. Fica no mínimo 700 ms para não "piscar" |
| `Failed` | `ErrorScreen`, com a mensagem do erro (dados danificados, falha de leitura ou erro simulado) e os botões **Tentar novamente** e **Restaurar dados de demonstração** |
| `Ready` | O app. Ações bem-sucedidas confirmam com *snackbar* (ex.: "Treino salvo"), e uma falha ao gravar também avisa por *snackbar* |
| Lista vazia | `EmptyState`, com ícone e texto: nenhum aluno, busca sem resultado, catálogo filtrado sem exercícios, aluno sem treinos, sem histórico de evolução |
| Item inexistente | `NotFoundScreen` (ex.: o coach apagou o exercício que estava aberto) |

O Perfil tem uma **Área de demonstração** com **Recarregar dados** e **Simular erro ao
carregar**, para mostrar esses estados na apresentação.

**13. Como o modo Aluno e o modo Coach enxergam os mesmos dados?**
Existe **um único** `GymRepository`. Quando o Leonardo registra uma série, o `StateFlow` emite
um novo `GymState` e o painel do coach se atualiza na hora. O mesmo vale ao contrário.

**14. Por que as data classes são imutáveis?**
Todas as propriedades são `val` e as listas são somente leitura. Para mudar algo, cria-se uma
cópia (`copy()`). Um estado novo é um objeto novo: é isso que faz o `StateFlow` emitir e o
Compose recompor só o que mudou.

---

## Dados e serialização

**15. Como os dados são guardados?**
Em dois arquivos JSON na pasta privada do app (`filesDir/data`):
- `gym_data.json`: alunos, treinos e registros;
- `preferences.json`: modo e tema.

O `JsonFileStore` grava primeiro num arquivo `.tmp` e depois o renomeia. Se o app fechar no
meio da gravação, o arquivo anterior continua inteiro. O arquivo tem um `schemaVersion`: uma
versão desconhecida é tratada como dado inválido, sem travar o app.

**16. Onde a kotlinx.serialization é usada?**
Em quatro lugares:
- nos modelos (`@Serializable` em `data/model/`);
- nos arquivos de demonstração (`assets/data/catalog.json` e `students.json`);
- nas rotas de navegação;
- no rascunho do editor.

Os tipos que a biblioteca não conhece ganharam serializadores próprios
(`LocalDateSerializer`, `DayOfWeekSerializer`). As classes seladas `Reps` e `Load` usam um campo
`type` para saber qual subtipo ler. A configuração do `AppJson` ignora campos desconhecidos
(`ignoreUnknownKeys`) e não grava campos `null` (`explicitNulls = false`), o que deixa o arquivo
menor e compatível com versões futuras.

**17. Como os valores opcionais (`String?`, `Int?`) são tratados?**
`null` tem significado:
- `Student.notes`, `PrescribedExercise.coachNote` e `Cardio.note` são `null` quando não há
  observação; um texto em branco vira `null` ao salvar (`ifEmpty { null }`);
- `WorkoutEditorRoute.workoutId` é `null` quando o treino é novo;
- os validadores devolvem `Int?` (o ID da mensagem de erro, ou `null` se está tudo certo);
- `toIntOrNull()` e `toDoubleOrNull()` convertem o que foi digitado sem lançar exceção.

O código usa `?.`, `?:` e `let` e **não usa `!!`** em nenhum lugar. A tela só mostra o bloco de
observação quando o valor não é `null`.

**18. Como os dados de demonstração são gerados?**
O catálogo e os alunos vêm dos arquivos JSON em `assets`. O histórico de cerca de 6 semanas é
gerado pelo `DemoDataFactory` com um `Random` de **semente fixa**, então os números são sempre os
mesmos. As cargas antigas são um pouco menores, com pequenas oscilações, para o gráfico de
evolução ficar realista.

**19. Por que não usar API ou banco de dados?**
O app não precisa de servidor: coach e aluno usam o mesmo aparelho na demonstração. Arquivos
JSON com kotlinx.serialization bastam e não exigem nenhuma credencial. A arquitetura facilita a
troca: só o `GymRepository` precisaria mudar para ler de um banco (Room) ou de uma API. As telas
continuariam iguais.

---

## Segurança e privacidade

**20. Como os dados sensíveis ficam fora do repositório?**
O app **não tem** chaves de API, senhas nem tokens, então não há nada a esconder no código.
Mesmo assim, o `.gitignore` bloqueia:
- `secrets.properties`;
- `local.properties`, que tem o caminho do SDK da máquina;
- arquivos de assinatura (`*.jks`, `*.keystore`).

O histórico do Git foi conferido e nunca teve credenciais.

**21. E os logs (Logcat)?**
O app **não escreve nenhum log**: não há `Log.d/e/i`, `println` nem `printStackTrace`. Os erros
são tratados e viram estados de tela. Por exemplo, um `IOException` ao gravar vira o evento
`SaveFailed` e uma *snackbar*. Assim, nenhum dado do aluno vai parar no Logcat.

---

## Regras de negócio

**22. Quando um exercício fica "feito"?**
Quando **todas as séries** prescritas foram registradas (`ProgressCalculator.isExerciseDone`).
Por isso registrar a última série marca o exercício sozinho. O botão **Concluir exercício**
registra as séries que faltam com os valores do coach.

**23. Como funciona a comparação "coach × aluno"?**
Em `SetComparator`. Nas repetições vale a **faixa** pedida: se o coach pediu 8–10, então 9 está
no alvo, 7 está abaixo e 11 está acima. Na carga, compara-se com o valor prescrito. A tela
mostra um selo em cada série registrada, como "↑ +2 kg" quando passou do previsto.

**24. Como é calculada a sequência de treinos?**
A contagem volta de hoje para trás, somando os dias de treino concluídos. Dias de descanso não
quebram a sequência, e o treino de hoje ainda em andamento também não. Um treino perdido
encerra a contagem (`ProgressCalculator.streak`).

**25. Por que um treino por dia no máximo?**
Para a aba Hoje saber exatamente qual treino mostrar. O cardio faz parte do treino do dia. No
editor, os dias ocupados por outro treino aparecem desativados, com a letra do treino
(ex.: "Seg · A"), e o `WorkoutValidator` também rejeita conflitos.

**26. Onde ficam as validações?**
Na camada `domain` (`StudentValidator`, `WorkoutValidator`, `PrescriptionValidator` e
`CardioValidator`), em funções puras e testadas. Elas devolvem o **ID da mensagem** em
`strings.xml`, e a tela mostra o erro no campo certo, só depois da primeira tentativa de salvar.
Os campos numéricos aceitam apenas dígitos (`digitsOnly` e `decimalOnly`), e valores vazios ou
fora da faixa são rejeitados.

---

## Visual

**27. Como o tema escuro com verde-limão foi feito?**
O `AppTreinoTheme` monta o `ColorScheme` do Material 3 a partir de uma paleta fixa (`AppColors`),
clara e escura. Não há Dynamic Color. As superfícies elevadas usam a mesma cor dos cards, para o
Material 3 não tingir a barra inferior de verde-oliva. O app abre no escuro, e o tema pode ser
trocado no Perfil (a escolha fica em `preferences.json`).

**28. O que é edge-to-edge e como foi tratado?**
O app desenha atrás da status bar e da barra de navegação (`enableEdgeToEdge()`). O `Scaffold`
de cada tela entrega o espaço dessas barras em `innerPadding`. Nos formulários, `imePadding()`
mantém o campo visível acima do teclado. A cor dos ícones das barras acompanha o tema claro ou
escuro.

**29. Por que o gráfico foi feito à mão?**
Para não depender de biblioteca externa. O `LoadChart` usa o `Canvas` do Compose para desenhar a
linha, os pontos, o degradê e, no histórico, a grade com os valores. Ele tem
`contentDescription` com o resumo da evolução para leitores de tela.

**30. E a acessibilidade?**
- Botões de ícone e imagens têm `contentDescription` (ex.: "Aumentar carga da série 2").
- Os títulos de seção são marcados como `heading()`.
- As áreas de toque têm no mínimo 48dp.
- Os textos usam `sp` e respeitam o tamanho de fonte do sistema.
- Os textos ficam em `strings.xml`, com *plurals* ("1 série", "4 séries").

---

## Build e qualidade

**31. Por que compilar com a API 37.1?**
O Compose 1.13 (BOM 2026.12.00) exige `compileSdk` 37.1, que é o Android 17 QPR. No
`build.gradle.kts` isso aparece como `release(37) { minorApiLevel = 1 }`. O `minSdk` continua
26, então o app roda do Android 8.0 em diante.

**32. Por que o plugin Kotlin 2.4.20 aparece no `build.gradle.kts` da raiz?**
O AGP 9 já traz o Kotlin embutido, mas numa versão que não lê as bibliotecas mais recentes,
compiladas com Kotlin 2.4. Declarar o plugin com `apply false` só fixa a versão do compilador,
que também é a versão dos plugins Compose e Serialization.

**33. Como o projeto foi testado?**
Com **84 testes** que rodam no computador, sem emulador:
- **domínio**: progresso, sequência, evolução, comparação e validações;
- **dados**: serialização JSON, arquivos de `assets`, repositório e gravação;
- **ViewModels**: estados de tela, com `kotlinx-coroutines-test` e relógio virtual;
- **interface**: fluxos reais com Compose UI Test + Robolectric (abrir telas, voltar, trocar de
  modo, erro → tentar novamente, validação do cadastro).

O **lint** do Android roda com avisos tratados como erro, e o resultado é **0 problemas**.

**34. O projeto roda em outro computador sem alterações?**
Sim:
- o Gradle Wrapper baixa a versão certa do Gradle;
- as bibliotecas vêm de repositórios públicos;
- o SDK 37.1 é instalado pelo Android Studio;
- arquivos específicos da máquina (`local.properties`, `.idea`, `build`) não vão para o Git.
