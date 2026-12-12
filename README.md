<div align="center">

<img src="app/src/main/res/drawable-nodpi/parlee_logo.png" width="112" alt="Logo do Parlee" />

# Parlee

**Menos briga pela louça, mais acordo na casa.**

App Android nativo que divide as tarefas domésticas de forma justa, com placar semanal,<br/>
um Juiz com IA (Gemini) que equilibra a escala e um prêmio combinado para quem carregar a casa.

![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room-offline--first-9B2F00)
![Gemini](https://img.shields.io/badge/Gemini-structured%20output-8E75B2?logo=googlegemini&logoColor=white)

</div>

---

## Sumário

1. [Sobre o projeto](#sobre-o-projeto)
2. [Telas](#telas)
3. [Funcionalidades](#funcionalidades)
4. [Regras do jogo](#regras-do-jogo)
5. [Arquitetura](#arquitetura)
6. [Modelo de dados](#modelo-de-dados)
7. [Integrações externas](#integrações-externas)
8. [Design system](#design-system)
9. [Tecnologias](#tecnologias)
10. [Como rodar](#como-rodar)
11. [Configuração](#configuração)
12. [Testes](#testes)
13. [Segurança e privacidade](#segurança-e-privacidade)
14. [Decisões técnicas](#decisões-técnicas)
15. [Limitações e próximos passos](#limitações-e-próximos-passos)
16. [Créditos e licenças de terceiros](#créditos-e-licenças-de-terceiros)

---

## Sobre o projeto

Em casa compartilhada, a briga raramente é sobre *a* louça: é sobre a sensação de que alguém sempre faz mais. O Parlee transforma essa sensação em números e em acordo:

- **Cada tarefa vale pontos** de acordo com o esforço (leve, média ou pesada).
- **O equilíbrio da semana** mostra, sem discussão, a diferença de pontos entre as moradoras.
- **O Juiz IA** olha os pontos, as tarefas pendentes, o histórico e a previsão do tempo, e propõe uma escala equilibrada. Antes de aplicar, você vê a diferença atual, a projetada e o motivo de cada ajuste.
- **A troca de tarefas** resolve o "hoje não consigo" com uma troca de peso equivalente.
- **O Acordo da Semana** coloca um prêmio em jogo (um brigadeiro, um açaí, a escolha do filme): no fim da semana, quem somou menos oferece o prêmio a quem somou mais. Se a casa ficar equilibrada, todo mundo ganha junto.

O app é **offline-first**: tudo funciona sem internet. A rede só *enriquece* a experiência (clima e IA) e, quando falha, o app cai para um Juiz por regras locais, sem quebrar nada.

---

## Telas

> Capturas reais de um Samsung Galaxy A06 (Android 16), com os dados de demonstração.
> O tema claro é o padrão; o escuro é opcional e a escolha fica salva.

### Splash e conta

| Splash | Login | Cadastro | Recuperar senha |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/light/splash_app.png" width="200"/> | <img src="docs/screenshots/light/login.png" width="200"/> | <img src="docs/screenshots/light/signup.png" width="200"/> | <img src="docs/screenshots/light/forgot.png" width="200"/> |
| | <img src="docs/screenshots/dark/login.png" width="200"/> | <img src="docs/screenshots/dark/signup.png" width="200"/> | <img src="docs/screenshots/dark/forgot.png" width="200"/> |

O app tem três abas no dock flutuante: **Hoje**, **Acordo** e **Casa**. Todas dividem o mesmo cabeçalho compacto: logo e nome à esquerda (um toque volta para Hoje), a plaquinha com o nome da casa e a semana, e o botão de tema.

### Hoje

| Prêmio, tarefas e clima | Chance de chuva por hora | Equilíbrio da semana |
|:---:|:---:|:---:|
| <img src="docs/screenshots/light/home_1.png" width="220"/> | <img src="docs/screenshots/light/home_2.png" width="220"/> | <img src="docs/screenshots/light/home_3.png" width="220"/> |
| <img src="docs/screenshots/dark/home_1.png" width="220"/> | <img src="docs/screenshots/dark/home_2.png" width="220"/> | <img src="docs/screenshots/dark/home_3.png" width="220"/> |

### Acordo

| Prêmio e regra vigente | Prévia da divisão | Trocar uma tarefa |
|:---:|:---:|:---:|
| <img src="docs/screenshots/light/judge_1.png" width="220"/> | <img src="docs/screenshots/light/judge_2.png" width="220"/> | <img src="docs/screenshots/light/swap.png" width="220"/> |
| <img src="docs/screenshots/dark/judge_1.png" width="220"/> | <img src="docs/screenshots/dark/judge_2.png" width="220"/> | <img src="docs/screenshots/dark/swap.png" width="220"/> |

### Casa

| Tarefas | Moradores | Nova tarefa |
|:---:|:---:|:---:|
| <img src="docs/screenshots/light/house.png" width="220"/> | <img src="docs/screenshots/light/house_residents.png" width="220"/> | <img src="docs/screenshots/light/chore_dialog.png" width="220"/> |
| <img src="docs/screenshots/dark/house.png" width="220"/> | <img src="docs/screenshots/dark/house_residents.png" width="220"/> | <img src="docs/screenshots/dark/chore_dialog.png" width="220"/> |

### Prêmio da semana

| Combinar o prêmio | Resultado da semana |
|:---:|:---:|
| <img src="docs/screenshots/light/prize.png" width="220"/> | <img src="docs/screenshots/light/week_result.png" width="220"/> |
| <img src="docs/screenshots/dark/prize.png" width="220"/> | |

---

## Funcionalidades

### Conta e onboarding
- **Splash** com a marca e o convite "Começar acordo" (além da splash nativa do Android 12+, com o ícone do app).
- **Cadastro** em segundos: nome, nome da casa, e-mail e senha (mínimo de 8 caracteres). Quem cria a conta já entra como moradora da casa.
- **Login** com validação e mensagens de erro em linguagem de gente.
- **Recuperar senha** valida o e-mail cadastrado. Como a conta ainda é local (sem backend), o app explica com honestidade que o envio por e-mail chega junto com a sincronização na nuvem.
- **Continuar com Google** já está na interface, com o logo oficial, e avisa que chega na próxima fase.

### Hoje
- **Faixa do prêmio da semana** logo abaixo do título, com **Ver regras** (abre o Acordo) ou **Combinar prêmio** quando ainda não há prêmio.
- **Tarefas combinadas** com contador de pendentes que acompanha o filtro: Todos, **Minhas** (quando a conta está ligada a uma moradora) ou outra moradora.
- **Clima junto das tarefas**: cidade, temperatura e a próxima janela de sol ou chuva. **Por hora** abre a chance de chuva das próximas 12 horas e diz se vale adiantar ou adiar as tarefas externas pendentes. Tem estados de carregando e de previsão indisponível, com toque para tentar de novo.
- A **linha inteira** da tarefa conclui ou reabre. As concluídas ficam em uma seção recolhível.
- **Equilíbrio da semana**: balança animada, diferença entre quem somou mais e quem somou menos, barra por moradora, a regra do prêmio coletivo e o botão de fechar a semana (com confirmação).

### Acordo
- **Prêmio e regra vigente** no topo, com **Editar prêmio** e a lista de prêmios a entregar.
- **Reequilibrar a escala**: o botão diz **Pedir sugestão à IA** quando o Gemini está configurado e **Ver sugestão de divisão** quando não está.
- A sugestão mostra a **origem real**: Gemini, regras locais ou "o Gemini não respondeu agora; esta sugestão veio das regras locais".
- **Prévia antes de aplicar**: diferença agora × com a nova escala, projeção de pontos e esforço de cada pessoa, e cada ajuste como "responsável atual → sugerido", com o motivo e uma etiqueta do clima nas tarefas externas.
- A escala só muda em **Aplicar divisão**. **Cancelar** descarta a prévia.
- **Trocar uma tarefa**: escolha a tarefa que você não consegue fazer e veja trocas equivalentes, com o esforço que cada pessoa passa a assumir.
- Linguagem neutra em todo o fluxo: "60 pts de diferença na semana", sem apontar culpados.

### Casa
- Duas seções selecionáveis, **Tarefas** e **Moradores**, com o botão de adicionar da seção escolhida em destaque.
- Cadastro, edição e exclusão de **moradoras** (com cor de avatar).
- Cadastro, edição e exclusão de **tarefas**: esforço (Leve 10 / Média 25 / Pesada 40), se é externa (depende do clima) e responsável, que pode ser uma moradora ou "Juiz decide".
- Sair da conta.

### Tema claro e escuro
- O claro é o padrão. O botão do cabeçalho (lua no claro, sol no escuro) alterna o tema, que fica salvo entre aberturas.
- As barras de status e de navegação acompanham o tema.

---

## Regras do jogo

### Pontuação por esforço

| Esforço | Pontos | Exemplos |
|---|:---:|---|
| Leve | **10** | Tirar o lixo, lavar a louça do café |
| Média | **25** | Passar aspirador, estender roupa, cozinhar |
| Pesada | **40** | Limpar banheiro, lavar quintal, faxina da cozinha |

### Acordo da Semana

As regras ficam em uma função pura (`WeekReferee`), coberta por testes:

1. **Ninguém chegou à meta (150 pts)** → *sem prêmio*: ele fica guardado para a próxima semana.
2. **Diferença entre quem fez mais e quem fez menos de até 30 pts** → *prêmio coletivo*: a casa toda ganha junto, porque o objetivo do app é equilíbrio, não competição.
3. **Caso contrário** → *quem somou menos oferece o prêmio a quem somou mais*. Empates entram dos dois lados.

Ao fechar a semana, o Juiz anuncia o resultado com uma frase bem-humorada (Gemini, ou um texto pronto quando offline). O resultado vai para o histórico, os pontos zeram, as tarefas reabrem e a próxima semana começa com o mesmo prêmio combinado. O prêmio pendente fica na aba Acordo até alguém tocar em **Entregue**.

### Clima e tarefas externas

Uma tarefa externa (varal, quintal, janelas) só é recomendada quando **não está chovendo agora e não há chuva prevista nas próximas 3 horas** (chance ≥ 50% ou código de chuva). Se houver chuva mais tarde, a dica vira "faça antes da chuva das 15h".

---

## Arquitetura

O Parlee segue **MVVM com fonte única da verdade (SSOT)**: a UI observa o Room, e a rede e a IA nunca escrevem direto na tela, só alimentam o banco ou o estado.

```mermaid
flowchart TB
    subgraph UI["UI · Jetpack Compose"]
        Root[ParleeRoot<br/>navegação + dock]
        Screens[Hoje · Acordo · Casa<br/>Splash · Login · Cadastro · Recuperar senha]
    end

    VM[ParleeViewModel<br/>StateFlow&lt;ParleeUiState&gt;]

    subgraph Data["Camada de dados"]
        Repo[ParleeRepository<br/>fonte única da verdade]
        Acc[AccountRepository<br/>conta local · PBKDF2]
        Set[SettingsRepository<br/>tema]
        Ref[WeekReferee<br/>regras do Acordo]
        Map[WeatherMapper<br/>códigos WMO → PT-BR]
        subgraph Judge["Juiz Justo"]
            FB[FallbackJudge]
            GJ[GeminiJudge]
            RJ[RuleBasedJudge<br/>offline]
        end
    end

    DB[(Room · parlee.db<br/>residents · chores · history · weeks)]
    Gemini[[Gemini API<br/>generateContent + JSON Schema]]
    Meteo[[Open-Meteo<br/>/v1/forecast]]

    Screens --> Root --> VM
    VM --> Repo & Acc & Set
    Repo --> DB
    Repo --> FB
    FB -->|tenta primeiro| GJ --> Gemini
    FB -->|sem chave, sem rede ou erro| RJ
    Repo --> Map --> Meteo
    Repo --> Ref
    DB -. Flow .-> Repo -. Flow .-> VM -. StateFlow .-> Screens
```

### Camadas

| Camada | Responsabilidade | Onde |
|---|---|---|
| **UI** | Composables sem estado de negócio. Recebem `ParleeUiState` e emitem eventos (lambdas). | `ui/` |
| **ViewModel** | Junta os `Flow`s do Room com o estado local (`combine`) em um único `StateFlow<ParleeUiState>`. Orquestra ações e mensagens (snackbar). | `ui/ParleeViewModel.kt` |
| **Repositório** | Fonte única da verdade. Transações Room, regras de pontuação, fechamento de semana, clima e Juiz. | `data/ParleeRepository.kt` |
| **Domínio puro** | Regras sem Android, testáveis em JVM: `WeekReferee` e `WeatherMapper`. | `data/week/`, `data/WeatherMapper.kt` |
| **IA** | Interface `FairJudge` com três implementações (Gemini, regras e fallback). | `data/ai/` |
| **Remoto** | Retrofit + kotlinx.serialization. | `data/remote/` |
| **Local** | Room: entidades, DAOs, banco, seed e migração. | `data/local/` |

### Fluxo de uma ação (concluir tarefa)

1. O usuário toca na linha da tarefa → `HomeScreen` chama `onToggleChore(chore)`.
2. `ParleeViewModel.toggleChore` valida (a tarefa tem responsável?) e chama o repositório.
3. `ParleeRepository.setChoreCompleted` abre **uma transação**: marca a tarefa, soma os pontos na moradora e grava o histórico.
4. O Room emite os novos `Flow`s → o `combine` do ViewModel gera um novo `ParleeUiState` → o Compose recompõe só o que mudou (barra, anel, contador e card).

### Juiz com fallback (resiliência)

```mermaid
sequenceDiagram
    participant VM as ViewModel
    participant R as Repository
    participant F as FallbackJudge
    participant G as GeminiJudge
    participant O as RuleBasedJudge
    VM->>R: balanceWeek()
    R->>R: monta JudgeContext (moradoras, pendentes, histórico 7d, clima)
    R->>F: balance(ctx)
    alt chave configurada
        F->>G: balance(ctx)
        G-->>F: JSON validado (IDs existem?)
    end
    alt sem chave / sem rede / JSON inválido
        F->>O: balance(ctx)
        O-->>F: plano guloso por menor placar projetado
    end
    F-->>VM: BalancePlan(source = AI | OFFLINE)
```

- **GeminiJudge**: envia o contexto em texto estruturado e exige a resposta via `responseSchema`. Antes de aceitar a resposta, descarta IDs de tarefas ou moradoras que não existem.
- **RuleBasedJudge**: algoritmo guloso. Ordena as tarefas (com sol, as externas vêm primeiro; depois, as mais pesadas) e entrega cada uma a quem tem o **menor placar projetado**, com justificativas geradas por regras ("tinha o menor placar previsto (40 pts)").
- **FallbackJudge**: tenta o Gemini e, em qualquer falha (exceto cancelamento de corrotina), usa as regras. O usuário sempre recebe uma resposta.

### Injeção de dependências

DI manual e explícita em `AppContainer` (criado em `ParleeApp`): `Json`, `OkHttpClient`, `Retrofit` por base URL, `ParleeDatabase`, os juízes e os repositórios. O `ViewModel` é criado por um `viewModelFactory`. Com um único módulo de app, isso evita a complexidade do Hilt sem perder testabilidade (tudo é injetado por construtor).

### Estrutura de pastas

```
parlee-app/
├── app/
│   ├── schemas/                         # Schemas exportados do Room (v1, v2), base das migrações
│   └── src/
│       ├── main/
│       │   ├── java/com/parlee/app/
│       │   │   ├── ParleeApp.kt         # Application: cria o AppContainer
│       │   │   ├── AppContainer.kt      # DI manual (rede, banco, juízes, repositórios)
│       │   │   ├── MainActivity.kt      # Edge-to-edge, tema e barras do sistema
│       │   │   ├── data/
│       │   │   │   ├── ParleeRepository.kt   # SSOT: tarefas, semana, clima, Juiz
│       │   │   │   ├── AccountRepository.kt  # Conta local com PBKDF2
│       │   │   │   ├── SettingsRepository.kt # Preferência de tema
│       │   │   │   ├── WeatherMapper.kt      # Open-Meteo → WeatherInfo (PT-BR)
│       │   │   │   ├── ai/                   # FairJudge, GeminiJudge, RuleBasedJudge
│       │   │   │   ├── local/                # Entidades, DAOs, banco, seed
│       │   │   │   ├── model/                # Modelos de domínio (clima, plano, troca)
│       │   │   │   ├── remote/               # OpenMeteoApi, FirestoreMapping
│       │   │   │   └── week/                 # WeekReferee (regras do Acordo)
│       │   │   └── ui/
│       │   │       ├── ParleeRoot.kt         # Navegação, dock flutuante, snackbar
│       │   │       ├── ParleeViewModel.kt    # Estado único da tela
│       │   │       ├── auth/  home/  judge/  house/  week/
│       │   │       ├── components/           # Componentes do design system
│       │   │       └── theme/                # Cores, tipografia, formas, espaçamento, motion
│       │   └── res/                          # Fontes, ícones, splash, temas
│       └── test/                             # Testes unitários (JVM)
├── docs/
│   ├── design-system.md                      # Design system completo
│   └── screenshots/{light,dark}/
└── gradle/libs.versions.toml                 # Version catalog
```

---

## Modelo de dados

Banco Room `parlee.db`, versão **2**.

```mermaid
erDiagram
    residents ||--o{ chores : "responsável por"
    residents {
        int id PK
        string name
        string avatarColorHex
        int weeklyPoints
    }
    chores {
        int id PK
        string title
        int effortPoints "10 | 25 | 40"
        bool isOutdoor
        int assignedResidentId FK "nulo = Juiz decide"
        bool isCompleted
        string aiJustification
    }
    history {
        int id PK
        string choreTitle
        string residentName
        int pointsEarned
        long completedAt
    }
    weeks {
        int id PK
        string prize
        long startedAt
        long closedAt "nulo = semana aberta"
        string outcome "WINNER | COLLECTIVE | NO_PRIZE"
        string winnerNames
        string payerNames
        int leaderPoints
        int gapPoints
        string message
        bool isPaid
    }
```

- **`history`** guarda nome e título (e não IDs) de propósito: o histórico continua legível mesmo se a moradora ou a tarefa forem excluídas.
- **Migração 1 → 2** com `AutoMigration`, que só adiciona a tabela `weeks`. Testada instalando por cima de uma versão com dados reais, sem perda.
- **Seed da demo** (`SeedData`) é inserido só se o banco estiver vazio: Jenniffer e Paloma, 8 tarefas e um histórico coerente com o placar.
- Os schemas exportados em `app/schemas/` são a base das próximas migrações.

---

## Integrações externas

### Gemini (Juiz IA)

- **Endpoint**: `POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent`
- **Autenticação**: header `x-goog-api-key` (fora da URL e, portanto, fora dos logs).
- **Saída estruturada**: `responseMimeType = application/json` + `responseSchema`, então a resposta já chega no formato das data classes do app.
- **Modelo padrão**: `gemini-3.5-flash` (configurável).
- **Três usos**: equilibrar a semana, sugerir trocas de tarefa e anunciar o resultado do Acordo da Semana.
- **Prompts** em português, com a persona "Juiz Justo": tom de amigo de casa, curto, sem humilhar ninguém. Recebem moradoras e pontos, tarefas pendentes, histórico de 7 dias e previsão hora a hora.
- Usa a API REST direto (Retrofit) em vez de SDK, para ter controle total do contrato e não depender de uma biblioteca descontinuada.

### Open-Meteo (clima)

- **Endpoint**: `GET https://api.open-meteo.com/v1/forecast`, **sem chave**.
- Pede `current=temperature_2m,weather_code,is_day` e `hourly=temperature_2m,precipitation_probability,weather_code,is_day` para 30 horas, com `timezone=auto` e `timeformat=unixtime`.
- `WeatherMapper` traduz os **códigos WMO** para português ("Garoa", "Pancadas de chuva", "Trovoada") e gera a leitura das próximas 12 horas: até quando vai o sol, quando a chuva para e a próxima chuva prevista.
- Se a rede cair, o app usa o último clima válido e, sem nenhum, mostra o card em modo offline.
- **Atribuição**: o card exibe "Dados: Open-Meteo.com", como pede a licença CC BY 4.0 do plano gratuito.

---

## Design system

O design system completo, com tokens, motivação e voz, está em **[`docs/design-system.md`](docs/design-system.md)**. Ele está implementado em `ui/theme/Theme.kt` e `ui/components/Components.kt`.

**Conceito:** metodologia **3S**: *Simples* (hierarquia clara, onboarding de 10 segundos), *Sexy* (terracota e verde-azulado com calor editorial) e *Surpreendente* (cards de IA interativos e priorização pelo clima). Geometria "Soft Pill & Bento": cards arredondados e pílulas.

### Cores

| Token | Claro | Escuro | Uso |
|---|---|---|---|
| `primary` | ![](https://img.shields.io/badge/-%239B2F00-9B2F00) | ![](https://img.shields.io/badge/-%23FFB59D-FFB59D) | CTAs, destaques, ícones de ação |
| `primary-container` | ![](https://img.shields.io/badge/-%23C2410C-C2410C) | ![](https://img.shields.io/badge/-%23C2410C-C2410C) | Marca, avatar da Jenniffer |
| `secondary` | ![](https://img.shields.io/badge/-%23006A63-006A63) | ![](https://img.shields.io/badge/-%2380D5CB-80D5CB) | Equilíbrio, chuva, avatar da Paloma |
| `tertiary` | ![](https://img.shields.io/badge/-%230051AF-0051AF) | ![](https://img.shields.io/badge/-%23ADC6FF-ADC6FF) | Terceira moradora, céu nublado e noite |
| `background` | ![](https://img.shields.io/badge/-%23FFF8F6-FFF8F6) | ![](https://img.shields.io/badge/-%231D100C-1D100C) | Fundo creme quente / marrom profundo |
| `surface-container-lowest` | ![](https://img.shields.io/badge/-%23FFFFFF-FFFFFF) | ![](https://img.shields.io/badge/-%23170B08-170B08) | Cards elevados |
| `sun-amber` | ![](https://img.shields.io/badge/-%23B45309-B45309) | ![](https://img.shields.io/badge/-%23FBBF24-FBBF24) | Sol, tarefas externas, troféu |
| `error` | ![](https://img.shields.io/badge/-%23BA1A1A-BA1A1A) | ![](https://img.shields.io/badge/-%23FFB4AB-FFB4AB) | Erros de formulário |

O esquema completo do Material 3 (claro e escuro, incluindo todos os `surface-container-*`, `outline` e `inverse-*`) está definido em `Theme.kt`. As cores das moradoras ficam mais claras no tema escuro para manter o contraste.

### Tipografia

| Papel | Fonte | Tamanho / peso | Uso |
|---|---|---|---|
| Display | **Sora** | 36 / 28 sp, Bold | Títulos de tela ("Hoje", "Acordo") |
| Headline | **Sora** | 24 / 20 sp, Bold–SemiBold | Títulos de card e seção |
| Title | **Sora** | 18 / 16 / 14 sp, SemiBold | Nome de tarefa, moradora |
| Body | **Work Sans** | 16 / 14 / 12 sp, Regular | Texto corrido, justificativas da IA |
| Label | **Work Sans** | 14 / 12 / 11 sp, SemiBold | Botões, chips, etiquetas |
| Mono | **Spline Sans Mono** | 13 sp, SemiBold | Pontos (`+40 pts`, `125 pts na semana`) |

As três são **fontes variáveis** empacotadas no app (`res/font`), com o peso escolhido via `FontVariation`. Não há download em tempo de execução, então tudo funciona offline.

### Formas, espaçamento e movimento

| Formas | | Espaçamento | | Movimento | |
|---|---|---|---|---|---|
| `extraSmall` | 8dp | `xs` | 4dp | `state-change` | 120 ms, ease-out (checkbox, contadores) |
| `small` | 12dp | `sm` | 8dp | `surface-enter` | 220 ms, `cubic-bezier(0.2, 0, 0, 1)` (cards da IA, troca de aba) |
| `medium` | 16dp | `md` | 12dp | | |
| `large` (cards) | 20dp | `lg` (margem da tela) | 16dp | | |
| `extraLarge` (diálogos) | 24dp | `xl` · `2xl` · `3xl` | 20 · 24 · 32dp | | |
| Pílula (CTA, chips, dock) | 100% | | | | |

### Componentes

| Componente | Descrição |
|---|---|
| `ParleeTopBar` | Cabeçalho compartilhado: logo, plaquinha com casa e semana, botão de tema de 48dp |
| `ScreenHeading` | Título da tela com semântica de cabeçalho |
| `ParleeCard` | Card branco elevado, 20dp, sombra difusa quente |
| `PrimaryButton` | Pílula terracota de 54dp, com estado de carregamento |
| `SecondaryButton` | Pílula com contorno, aceita ícone tingido ou de marca (logo do Google) |
| `ParleeTextField` | Rótulo acima, fundo rosado, borda em pílula, mostrar/ocultar senha |
| `Tag`, `EffortTag`, `OutdoorTag`, `OutlinePill` | Selos de esforço, "Externa", contadores |
| `Avatar`, `ColorDot` | Identidade de cada moradora por cor |
| `FloatingDock` | Navegação inferior em pílula flutuante com degradê de proteção |
| `PrizeCard`, `PrizeDialog`, `WeekResultDialog` | Prêmio da semana, regra vigente e resultado |
| `BalancePanel` | Card verde de equilíbrio: balança, diferença e barras por moradora |

### Voz e conteúdo

Voz de **amiga de casa** em português do Brasil: calorosa, espirituosa e direta, nunca moralista. Frases com só a primeira letra maiúscula, verbos de ação claros nos botões ("Pedir sugestão à IA", "Aplicar divisão", "Fechar semana e ver resultado") e números tabulares nos pontos.

### Acessibilidade

- Descrições para o TalkBack ("Concluir Lavar quintal, Paloma, 40 pontos", "Ativar modo escuro", "Editar Paloma"), títulos marcados como cabeçalho e estado de expandido/recolhido nas seções.
- Contraste ajustado nos dois temas, com cores de moradora mais claras no escuro.
- Alvos de toque de pelo menos 48dp (a linha inteira da tarefa é tocável) e layout edge-to-edge respeitando as barras do sistema.

---

## Tecnologias

| Área | Tecnologia | Versão |
|---|---|---|
| Linguagem | Kotlin | 2.5.0 |
| UI | Jetpack Compose (BOM) + Material 3 | 2026.12.00 |
| Ícones | Material Icons Extended | 1.7.8 |
| Arquitetura | AndroidX Lifecycle (ViewModel, `collectAsStateWithLifecycle`) | 2.11.1 |
| Assincronia | Kotlin Coroutines + Flow | 1.11.0 |
| Persistência | Room (KSP, `AutoMigration`, schemas exportados) | 2.8.5 |
| Rede | Retrofit + OkHttp (logging BASIC) | 3.0.0 / 5.5.1 |
| Serialização | kotlinx.serialization (JSON) | 1.13.0 |
| Processamento | KSP | 2.3.15 |
| Build | Android Gradle Plugin + Gradle (Kotlin DSL, version catalog) | 9.5.3 / 9.9.3 |
| IA | Google Gemini API (REST, structured output) | `v1beta` |
| Clima | Open-Meteo Forecast API | `v1` |
| Testes | JUnit 4 | 4.13.2 |

**SDK:** `minSdk 26` (Android 8.0) · `targetSdk 36` · `compileSdk 37` · Java 17.

---

## Como rodar

### Pré-requisitos

- **Android Studio** recente, com a **SDK Platform 37** instalada
- **JDK 17** (o embutido no Android Studio serve)
- Um aparelho com Android 8.0+ (depuração USB ativada) ou um emulador

### Passo a passo

```bash
git clone https://github.com/jenniffermartinsf/parlee-app.git
cd parlee-app
```

1. Abra a pasta no Android Studio e deixe o Gradle sincronizar. O `local.properties` com `sdk.dir` é criado sozinho.
2. *(Opcional)* Ative o Firebase AI Logic no seu projeto Firebase (veja [Configuração](#configuração)). Sem ele, o app usa o Juiz offline.
3. Rode o app (▶ Run) ou, pelo terminal:

```bash
./gradlew installDebug
```

4. Na primeira abertura, toque em **Começar acordo** → **Criar conta**. A casa já vem com os dados de demonstração.

### Outros comandos

```bash
./gradlew assembleDebug        # gera o APK de debug em app/build/outputs/apk/debug/
```

```bash
./gradlew testDebugUnitTest    # roda os testes unitários
```

```bash
./gradlew assembleRelease      # build de release com R8 (minify) — requer assinatura
```

---

## Configuração

As configurações locais ficam em **`local.properties`**, que está no `.gitignore` e **nunca** vai para o repositório. Elas viram campos do `BuildConfig` na compilação.

```properties
# Clima via Open-Meteo (sem chave): cidade exibida e coordenadas da casa.
WEATHER_CITY=São Paulo
WEATHER_LATITUDE=-23.5505
WEATHER_LONGITUDE=-46.6333
```

| Variável | Obrigatória | Padrão | Efeito |
|---|:---:|---|---|
| `WEATHER_CITY` | não | `São Paulo` | Nome exibido no card de clima |
| `WEATHER_LATITUDE` / `WEATHER_LONGITUDE` | não | centro de SP | Local da previsão |

### Juiz IA (Gemini pelo Firebase AI Logic)

O app **não usa chave do Gemini**: as antigas `GEMINI_API_KEY` e `GEMINI_MODEL` do `local.properties` não são mais lidas e podem ser apagadas. O Juiz chama o Gemini pelo **Firebase AI Logic** do projeto Firebase de cada pessoa (o do `app/google-services.json`), e o **App Check** garante que só o app verdadeiro faz as chamadas. Nenhuma chave fica no APK.

Para ligar a IA no seu fork:

1. No console do Firebase do seu projeto, ative o **Firebase AI Logic** com a **Gemini Developer API**.
2. Ative o **App Check**: Play Integrity para o build de release e o provedor de debug para o de debug (o token aparece no Logcat como `DebugAppCheckProvider`; registre-o no console uma vez).
3. Coloque o `google-services.json` do seu projeto em `app/`.

O modelo é a constante `GEMINI_MODEL` (`gemini-3.5-flash`) em `data/ai/JsonModel.kt`. Sem o AI Logic ativo, sem rede ou com o App Check recusando, o Juiz usa as regras locais e a tela avisa que a sugestão veio delas.

---

## Testes

```bash
./gradlew testDebugUnitTest
```

Testes unitários (JVM) em `app/src/test`, cobrindo as regras do **Acordo da Semana** (`WeekRefereeTest`):

- quem ficou atrás paga a quem ficou na frente;
- diferença pequena vira prêmio coletivo;
- diferença exatamente no limite (30 pts) ainda é coletiva, e 31 já não é;
- sem bater a meta não há prêmio, mesmo com a casa equilibrada;
- empates entram dos dois lados;
- nomes unidos em português ("Ana, Bia e Caio").

Além dos testes automatizados, todas as telas e fluxos foram verificados em um aparelho físico (Galaxy A06): login, cadastro, conclusão de tarefas, Juiz com Gemini e offline, prévia e aplicação da divisão, troca de tarefas, previsão por hora, temas claro e escuro, fechamento de semana e migração do banco v1 → v2 com dados.

---

## Segurança e privacidade

- **Senhas** nunca ficam em texto puro: hash **PBKDF2WithHmacSHA256**, 120 mil iterações, sal aleatório de 16 bytes, comparação em tempo constante e cálculo fora da main thread.
- **Chaves de API** só no `local.properties` (ignorado pelo git) → `BuildConfig`. A chave do Gemini vai em header, nunca na URL.
- **Logs de rede** em nível `BASIC` (método, URL e status), sem corpo nem headers.
- **Dados locais**: tudo fica no aparelho (Room + SharedPreferences privadas). Nenhum dado pessoal é enviado a terceiros além do contexto da casa (primeiros nomes, tarefas e pontos) mandado ao Gemini quando a IA está ligada.
- **Permissões**: apenas `INTERNET`. Nada de localização: as coordenadas vêm da configuração.
- **Release** com R8 (minify). Retrofit, OkHttp, kotlinx.serialization e Room trazem as próprias regras de consumo.

---

## Decisões técnicas

| Decisão | Por quê |
|---|---|
| **Offline-first com Room como SSOT** | O app de uma casa precisa funcionar no Wi-Fi ruim. A rede só enriquece. |
| **Juiz com fallback por regras** | A IA é o diferencial, mas nunca um ponto único de falha. |
| **Gemini via REST + `responseSchema`** | Contrato tipado, validação dos IDs e sem SDK descontinuado. |
| **Open-Meteo em vez de OpenWeather** | Sem chave, previsão hora a hora com chance de chuva, ideal para "faça antes da chuva". |
| **Regras puras (`WeekReferee`, `WeatherMapper`)** | Lógica de negócio testável sem Android. |
| **DI manual** | Um módulo, poucas dependências: clareza sem o custo do Hilt. |
| **Um `ParleeUiState` imutável** | Estado previsível, fácil de depurar e de recompor. |
| **Fontes empacotadas** | Identidade visual garantida offline e sem atraso no primeiro frame. |
| **Prêmio coletivo quando equilibrado** | Premia o equilíbrio, que é a proposta do app, e não só a competição. |

---

## Limitações e próximos passos

- [ ] **Sincronização na nuvem** entre os celulares da casa (hoje cada aparelho tem seu banco).
- [ ] **Login com Google** e **recuperação de senha por e-mail** (já previstos na interface).
- [ ] **Backend intermediário** para o Gemini, tirando a chave do APK.
- [ ] Localização automática para o clima (opcional, com permissão).
- [ ] Notificações: lembrete de tarefa e aviso de "vai chover, recolha a roupa".
- [ ] Testes de UI (Compose) e de DAO/migração instrumentados.
- [ ] Histórico de semanas navegável, com quem mais venceu e dívidas quitadas.

---

## Créditos e licenças de terceiros

- **Fontes** [Sora](https://fonts.google.com/specimen/Sora), [Work Sans](https://fonts.google.com/specimen/Work+Sans) e [Spline Sans Mono](https://fonts.google.com/specimen/Spline+Sans+Mono), sob a SIL Open Font License 1.1.
- **Dados de clima** por [Open-Meteo.com](https://open-meteo.com/), sob CC BY 4.0 (uso não comercial no plano gratuito).
- **Ícones** Material Symbols / Material Icons (Apache 2.0).
- **Logo do Google** usado só no botão "Continuar com Google", conforme as diretrizes de marca do Google Sign-In.

---

<div align="center">

Feito por **Jenniffer Martins** · Android nativo com Kotlin e Jetpack Compose

</div>
