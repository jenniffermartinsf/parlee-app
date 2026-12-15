<div align="center">

<img src="app/src/main/res/drawable-nodpi/parlee_logo.png" width="112" alt="Logo do Parlee" />

# Parlee

**Menos briga pela louça, mais acordo na casa.**

App Android nativo que divide as tarefas domésticas de forma justa, com uma casa compartilhada entre os celulares, placar semanal,<br/>
um Juiz com IA (Gemini) que equilibra a escala e um prêmio combinado para quem carregar a casa.

![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%C2%B7%20Firestore%20%C2%B7%20AI%20Logic-FFCA28?logo=firebase&logoColor=black)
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

Cada pessoa usa o próprio celular e todas veem **a mesma casa**: quem cria a casa manda um código de convite (`PRL-4K7QAB23`) e quem recebe entra com ele. O app continua funcionando sem internet: concluir tarefa offline sincroniza quando a conexão volta, e, se a IA falhar, o app cai para um Juiz por regras locais, sem quebrar nada.

---

## Telas

> Capturas de um Samsung Galaxy A06 (Android 16), com uma casa de teste e dados de exemplo.
> O tema claro é o padrão; o escuro é opcional e a escolha fica salva.

### Splash e conta

| Splash | Login | Cadastro | Recuperar senha |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/light/splash_app.png" width="200"/> | <img src="docs/screenshots/light/login.png" width="200"/> | <img src="docs/screenshots/light/signup.png" width="200"/> | <img src="docs/screenshots/light/forgot.png" width="200"/> |
| <img src="docs/screenshots/dark/splash_app.png" width="200"/> | <img src="docs/screenshots/dark/login.png" width="200"/> | <img src="docs/screenshots/dark/signup.png" width="200"/> | <img src="docs/screenshots/dark/forgot.png" width="200"/> |

| Sua casa | Entrar com código |
|:---:|:---:|
| <img src="docs/screenshots/light/onboarding_house.png" width="200"/> | <img src="docs/screenshots/light/onboarding_code.png" width="200"/> |
| <img src="docs/screenshots/dark/onboarding_house.png" width="200"/> | <img src="docs/screenshots/dark/onboarding_code.png" width="200"/> |

O app tem três abas no dock flutuante: **Hoje**, **Acordo** e **Casa**. Todas dividem o mesmo cabeçalho terracota: logo e primeiro nome de quem entrou (um toque volta para Hoje), a plaquinha com o nome da casa e a semana, o botão de tema e, logo abaixo, o título e o cartão principal da aba.

### Hoje

| Equilíbrio, clima e tarefas | Chance de chuva por hora | Concluídas e fechar a semana |
|:---:|:---:|:---:|
| <img src="docs/screenshots/light/home_1.png" width="220"/> | <img src="docs/screenshots/light/home_2.png" width="220"/> | <img src="docs/screenshots/light/home_3.png" width="220"/> |
| <img src="docs/screenshots/dark/home_1.png" width="220"/> | <img src="docs/screenshots/dark/home_2.png" width="220"/> | <img src="docs/screenshots/dark/home_3.png" width="220"/> |

### Acordo

| Diagnóstico da semana | Prévia da divisão | Trocar uma tarefa |
|:---:|:---:|:---:|
| <img src="docs/screenshots/light/judge_1.png" width="220"/> | <img src="docs/screenshots/light/judge_2.png" width="220"/> | <img src="docs/screenshots/light/swap.png" width="220"/> |
| <img src="docs/screenshots/dark/judge_1.png" width="220"/> | <img src="docs/screenshots/dark/judge_2.png" width="220"/> | <img src="docs/screenshots/dark/swap.png" width="220"/> |

### Casa

| Tarefas | Moradores | Editar tarefa |
|:---:|:---:|:---:|
| <img src="docs/screenshots/light/house.png" width="220"/> | <img src="docs/screenshots/light/house_residents.png" width="220"/> | <img src="docs/screenshots/light/chore_dialog.png" width="220"/> |
| <img src="docs/screenshots/dark/house.png" width="220"/> | <img src="docs/screenshots/dark/house_residents.png" width="220"/> | <img src="docs/screenshots/dark/chore_dialog.png" width="220"/> |

### Prêmio da semana

| Combinar o prêmio | Resultado da semana |
|:---:|:---:|
| <img src="docs/screenshots/light/prize.png" width="220"/> | <img src="docs/screenshots/light/week_result.png" width="220"/> |
| <img src="docs/screenshots/dark/prize.png" width="220"/> | <img src="docs/screenshots/dark/week_result.png" width="220"/> |

---

## Funcionalidades

### Conta e onboarding
- **Splash** com a marca, a balança de tarefas ("Toque para equilibrar" nivela os pontos) e o convite "Entrar no acordo" (além da splash nativa do Android 12+, com o ícone do app).
- **Conta na nuvem** (Firebase Auth): cadastro com nome, e-mail e senha (mínimo de 8 caracteres), login com validação e mensagens de erro em linguagem de gente.
- **Continuar com Google** pelo seletor de contas do Android (Credential Manager).
- **Recuperar senha** manda um link de verdade por e-mail ("Enviamos um link para {e-mail}").
- **Sua casa**: depois do cadastro, **Criar casa** (só o nome; já vem com você no placar, 8 tarefas sugeridas e o código de convite) ou **Entrar com código**. Ao entrar, a pessoa vê o nome da casa e escolhe "Sou {nome}" (moradora que ainda não tem conta) ou "Ainda não estou na lista".

### Hoje
- **Prêmio da semana** no cabeçalho, com **Ver regras** ou **Combinar prêmio** quando ainda não há prêmio. Os dois abrem o diálogo do prêmio, com ideias rápidas e as regras do acordo.
- **Equilíbrio da semana** no cartão do cabeçalho: diferença entre quem somou mais e quem somou menos, a barra que inclina com o placar, os pontos de cada moradora e a regra do prêmio coletivo.
- **Clima**: cidade, temperatura e a próxima janela de sol ou chuva. **Por hora** abre a chance de chuva das próximas 12 horas e diz se vale adiantar ou adiar as tarefas externas pendentes. Tem estados de carregando e de previsão indisponível, com toque para tentar de novo.
- **Tarefas combinadas** com contador de pendentes que acompanha o filtro por moradora.
- A **linha inteira** da tarefa conclui ou reabre. As concluídas ficam no fim da lista, riscadas, com os pontos ganhos.
- **Fechar semana e ver resultado** no fim da tela, com confirmação.

### Acordo
- **Diagnóstico da Semana** no cartão do cabeçalho: a diferença agora e, depois de uma sugestão, a diferença com a nova escala.
- **Reequilibrar a escala**: o botão diz **Pedir sugestão à IA** quando o Gemini está configurado e **Ver sugestão de divisão** quando não está.
- A sugestão mostra a **origem real**: Gemini, regras locais ou "o Gemini não respondeu agora; esta sugestão veio das regras locais".
- **Prévia antes de aplicar**: diferença agora × com a nova escala, projeção de pontos e esforço de cada pessoa, e cada ajuste como "responsável atual → sugerido", com o motivo e uma etiqueta do clima nas tarefas externas.
- A escala só muda em **Aplicar divisão**. **Cancelar** descarta a prévia.
- **Trocar uma tarefa**: escolha a tarefa que você não consegue fazer e veja trocas equivalentes, com o esforço que cada pessoa passa a assumir.
- **Prêmio da semana** e prêmios a entregar no fim da tela.
- Linguagem neutra em todo o fluxo: "60 pts de diferença na semana", sem apontar culpados.

### Casa
- Duas seções selecionáveis, **Tarefas** e **Moradores**, com o botão de adicionar da seção escolhida em destaque.
- Cadastro, edição e exclusão de **moradoras** (com cor de avatar). Excluir pede confirmação.
- Cadastro, edição e exclusão de **tarefas**: esforço (Leve 10 / Média 25 / Pesada 40), se é externa (depende do clima) e responsável, que pode ser uma moradora ou "Juiz decide". Excluir pede confirmação.
- **Convidar para a casa**: o código de convite fica no cabeçalho, com **Copiar**. O ícone ao lado abre o convite completo, com **Compartilhar** (folha de compartilhamento do Android). A dona da casa também pode **Trocar código** (com confirmação): o antigo para de funcionar e quem já está na casa continua.
- **Remover da casa** (só a dona, com confirmação): tira o acesso de quem tem conta. A moradora, os pontos e o histórico ficam; a pessoa removida volta para "Sua casa" no celular dela.
- **Sair da conta** e **Excluir conta** (com confirmação). Excluir apaga a conta e o vínculo com a casa; a casa só some se for a última pessoa. Precisa de internet: sem rede, aparece "Sem internet" e nada é apagado.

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

O Parlee segue **MVVM com fonte única da verdade (SSOT)**: o **Firestore** é a fonte da verdade da casa, e a UI observa os documentos por *snapshot listeners* expostos como `Flow`. O cache offline do próprio SDK do Firestore cobre o modo sem internet: as leituras saem do cache e as escritas ficam na fila até a conexão voltar. A rede e a IA nunca escrevem direto na tela, só alimentam o Firestore ou o estado.

```mermaid
flowchart TB
    subgraph UI["UI · Jetpack Compose"]
        Root[ParleeRoot<br/>navegação pela sessão + dock]
        Screens[Hoje · Acordo · Casa<br/>Splash · Login · Cadastro · Recuperar senha<br/>Sua casa · Entrar com código]
    end

    VM[ParleeViewModel<br/>StateFlow&lt;ParleeUiState&gt;]

    subgraph Data["Camada de dados"]
        Auth[AuthRepository<br/>sessão · e-mail/senha · Google]
        House[HouseRepository<br/>criar, entrar, sair da casa]
        Repo[ParleeRepository<br/>tarefas, placar, semana]
        Set[SettingsRepository<br/>tema]
        Ref[WeekReferee · PointsMath<br/>regras puras]
        Map[WeatherMapper<br/>códigos WMO → PT-BR]
        subgraph Judge["Juiz Justo"]
            FB[FallbackJudge]
            GJ[GeminiJudge]
            RJ[RuleBasedJudge<br/>offline]
        end
    end

    FAuth[[Firebase Auth]]
    FS[(Cloud Firestore<br/>users · inviteCodes · houses/…<br/>+ cache offline)]
    AI[[Firebase AI Logic<br/>Gemini + App Check]]
    Meteo[[Open-Meteo<br/>/v1/forecast]]

    Screens --> Root --> VM
    VM --> Auth & House & Repo & Set
    Auth --> FAuth
    Auth & House & Repo --> FS
    Repo --> FB
    FB -->|tenta primeiro| GJ --> AI
    FB -->|sem rede, App Check recusou ou erro| RJ
    Repo --> Map --> Meteo
    Repo --> Ref
    FS -. snapshot listeners .-> Repo -. Flow .-> VM -. StateFlow .-> Screens
```

### Camadas

| Camada | Responsabilidade | Onde |
|---|---|---|
| **UI** | Composables sem estado de negócio. Recebem `ParleeUiState` e emitem eventos (lambdas). `ParleeRoot` escolhe a tela pela sessão: sem conta → telas de conta; sem casa → "Sua casa"; pronta → abas. | `ui/` |
| **ViewModel** | Observa a sessão e, quando há casa, cria o `ParleeRepository(houseId)`. Junta os `Flow`s (`combine`) em um único `StateFlow<ParleeUiState>` e traduz erros em mensagens (snackbar). | `ui/ParleeViewModel.kt` |
| **Conta** | Firebase Auth (e-mail e senha, Google pelo Credential Manager, recuperação de senha) e o perfil em `users/{uid}`. Expõe `session`: `Loading`, `SignedOut`, `Offline`, `NeedsHouse` ou `Ready`. Sem o perfil confirmado pelo servidor em 10 s (e sem cache), a sessão vira `Offline`: a tela mostra "Sem internet" com **Tentar de novo**, e a casa só abre depois da confirmação. | `data/AuthRepository.kt` |
| **Casa** | Criar casa (lote único com moradora, semana, tarefas sugeridas e código), entrar por código, sair e excluir conta. | `data/house/` |
| **Repositório** | Tarefas, placar, prêmio e semana da casa, sempre por `houseId`. Concluir tarefa é um `WriteBatch` com `FieldValue.increment`; fechar a semana é uma transação. | `data/ParleeRepository.kt` |
| **Domínio puro** | Regras sem Android, testáveis em JVM: `WeekReferee`, `PointsMath`, `HouseRules`, `InviteCode`, `WeatherMapper`. | `data/week/`, `data/house/`, `data/WeatherMapper.kt` |
| **IA** | Interface `FairJudge` com três implementações (Gemini, regras e fallback). O Gemini é chamado por um `JsonModel` sobre o Firebase AI Logic. | `data/ai/` |
| **Remoto** | Mapeamento Firestore ↔ modelos e Retrofit + kotlinx.serialization para o Open-Meteo. | `data/remote/` |

### Fluxo de uma ação (concluir tarefa)

1. O usuário toca na linha da tarefa → `HomeScreen` chama `onToggleChore(chore)`.
2. `ParleeViewModel.toggleChore` valida (a tarefa tem responsável?) e chama o repositório.
3. `ParleeRepository.setChoreCompleted` lê a tarefa e a moradora do cache local (`Source.CACHE`, que os listeners mantêm atualizado; só vai à rede se o dado não estiver lá), calcula quem ganha ou perde pontos (`PointsMath`) e grava **um lote**: marca a tarefa e quem ganhou os pontos (`completedBy`), soma os pontos na moradora com `FieldValue.increment` e cria (ou desfaz) a entrada do histórico. Reabrir desconta de quem ganhou, mesmo que a tarefa tenha sido reatribuída depois. O lote não espera o servidor, então funciona offline.
4. O Firestore aplica a escrita no cache na hora e dispara os listeners → o `combine` do ViewModel gera um novo `ParleeUiState` → o Compose recompõe só o que mudou. No outro celular da casa, o mesmo listener recebe a mudança quase em tempo real.

O incremento atômico garante que, se duas pessoas concluírem tarefas diferentes ao mesmo tempo, os pontos das duas entram. Fechar a semana precisa de internet: é uma transação que lê o placar no servidor, para dois celulares não fecharem a mesma semana. Offline, o app mostra "Conecte-se para fechar a semana."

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
    alt Firebase configurado
        F->>G: balance(ctx)
        G-->>F: JSON validado (IDs existem?)
    end
    alt sem rede / App Check recusou / cota / JSON inválido
        F->>O: balance(ctx)
        O-->>F: plano guloso por menor placar projetado
    end
    F-->>VM: BalancePlan(source = AI | OFFLINE)
```

- **GeminiJudge**: envia o contexto em texto estruturado pelo Firebase AI Logic e exige a resposta via `responseSchema` (`Schema.obj`). Antes de aceitar a resposta, descarta IDs de tarefas ou moradoras que não existem na casa (`GeminiParsing`).
- **RuleBasedJudge**: algoritmo guloso. Ordena as tarefas (com sol, as externas vêm primeiro; depois, as mais pesadas) e entrega cada uma a quem tem o **menor placar projetado**, com justificativas geradas por regras ("tinha o menor placar previsto (40 pts)").
- **FallbackJudge**: tenta o Gemini e, em qualquer falha (exceto cancelamento de corrotina), usa as regras. O usuário sempre recebe uma resposta, e a tela diz de onde ela veio.

### Injeção de dependências

DI manual e explícita em `AppContainer` (criado em `ParleeApp`, depois de `Firebase.initialize` e da instalação do App Check): `FirebaseAuth`, `FirebaseFirestore`, `Json`, `OkHttpClient` e `Retrofit` do clima, os juízes e os repositórios. O `ViewModel` é criado por um `viewModelFactory`. Com um único módulo de app, isso evita a complexidade do Hilt sem perder testabilidade (tudo é injetado por construtor).

### Estrutura de pastas

```
parlee-app/
├── app/
│   ├── google-services.json             # Do seu projeto Firebase (fora do git)
│   └── src/
│       ├── main/
│       │   ├── java/com/parlee/app/
│       │   │   ├── ParleeApp.kt         # Application: Firebase, App Check e AppContainer
│       │   │   ├── AppContainer.kt      # DI manual (Firebase, rede, juízes, repositórios)
│       │   │   ├── MainActivity.kt      # Edge-to-edge, tema e barras do sistema
│       │   │   ├── data/
│       │   │   │   ├── AuthRepository.kt     # Sessão, e-mail/senha, Google, excluir conta
│       │   │   │   ├── AuthErrors.kt         # Erros do Firebase em português
│       │   │   │   ├── ParleeRepository.kt   # Tarefas, placar, semana e Juiz da casa
│       │   │   │   ├── SettingsRepository.kt # Preferência de tema
│       │   │   │   ├── WeatherMapper.kt      # Open-Meteo → WeatherInfo (PT-BR)
│       │   │   │   ├── ai/                   # FairJudge, GeminiJudge, JsonModel, RuleBasedJudge
│       │   │   │   ├── house/                # HouseRepository, código de convite, regras da casa
│       │   │   │   ├── model/                # Modelos da casa (IDs do Firestore) e de domínio
│       │   │   │   ├── remote/               # FirestoreMapping, OpenMeteoApi
│       │   │   │   └── week/                 # WeekReferee (regras do Acordo)
│       │   │   └── ui/
│       │   │       ├── ParleeRoot.kt         # Navegação pela sessão, dock, snackbar
│       │   │       ├── ParleeViewModel.kt    # Estado único da tela
│       │   │       ├── auth/  onboarding/  home/  judge/  house/  week/
│       │   │       ├── components/           # Componentes do design system
│       │   │       └── theme/                # Cores, tipografia, formas, espaçamento, motion
│       │   └── res/                          # Fontes, ícones, splash, temas
│       ├── debug/                            # App Check com provedor de debug
│       ├── release/                          # App Check com Play Integrity
│       └── test/                             # Testes unitários (JVM)
├── firestore.rules                           # Regras de segurança do Firestore
├── firestore.indexes.json
├── firebase.json
├── firestore-tests/                          # Testes das regras no emulador (Node)
├── docs/
│   ├── design-system.md                      # Design system completo
│   └── screenshots/{light,dark}/
└── gradle/libs.versions.toml                 # Version catalog
```

---

## Modelo de dados

Cloud Firestore. Cada casa é um documento, e tudo o que pertence a ela fica nas subcoleções. IDs são os IDs de documento do Firestore (`String`).

```
users/{uid}                     name, email, houseId, createdAt
inviteCodes/{code}              houseId                      (só get, nunca list)
houses/{houseId}                name, inviteCode, ownerUid, createdAt, currentWeekId
houses/{houseId}/members/{uid}  name, residentId, code, joinedAt   ← quem pode acessar a casa
houses/{houseId}/residents/{id} name, colorHex, weeklyPoints, uid? (sem uid = moradora sem conta)
houses/{houseId}/chores/{id}    title, effortPoints, isOutdoor, assignedResidentId?, isCompleted, completedBy?, aiJustification?
houses/{houseId}/weeks/{id}     prize, startedAt, closedAt?, outcome?, winnerNames?, payerNames?, leaderPoints?, gapPoints?, message?, isPaid
houses/{houseId}/history/{id}   choreTitle, residentName, pointsEarned, completedAt
```

```mermaid
erDiagram
    users ||--o| houses : "houseId"
    inviteCodes ||--|| houses : "aponta para"
    houses ||--o{ members : "quem acessa"
    houses ||--o{ residents : "placar"
    houses ||--o{ chores : "tarefas"
    houses ||--o{ weeks : "semanas"
    houses ||--o{ history : "histórico"
    members |o--o| residents : "residentId"
    residents ||--o{ chores : "responsável por"
```

- **Moradora × membro**: `residents` é quem aparece no placar; `members` é quem tem conta e acesso à casa. Uma moradora pode existir sem conta (alguém que ainda não instalou o app) e, ao entrar com o código, a pessoa escolhe "Sou {nome}" e liga a conta a ela, ou "Ainda não estou na lista" e vira uma moradora nova.
- **Código de convite**: `PRL-` + 8 caracteres de `ABCDEFGHJKLMNPQRSTUVWXYZ23456789` (sem 0/O e 1/I), cerca de 10¹² combinações. O app aceita o código digitado em minúsculas, com espaços ou sem o `PRL-`. Casas criadas antes têm código de 4 caracteres, que continua valendo até a dona trocar o código.
- **Dona da casa** (`ownerUid`): só ela troca o código, remove pessoas e apaga a casa. Se ela sai com gente na casa, a posse passa para outra pessoa no mesmo lote, então a última pessoa da casa é sempre a dona.
- **Semana aberta** é a de `houses/{h}.currentWeekId` (sem `closedAt`). Fechar a semana grava o resultado, zera os pontos, reabre as tarefas e cria a próxima semana com o mesmo prêmio, tudo numa transação. Se outro celular fechou primeiro, a transação devolve a semana que ele fechou e não grava nada. Transação do Firestore não faz consulta, então as listas de moradoras e tarefas são lidas logo antes dela; depois do commit o app relê as listas do servidor e zera (ou reabre) o que foi criado nesse intervalo.
- **`history`** guarda nome e título (e não IDs) de propósito: o histórico continua legível mesmo se a moradora ou a tarefa forem excluídas.
- **Casa nova** já começa com a moradora de quem criou, a semana aberta e 8 tarefas sugeridas (`StarterChores`), que dá para editar ou apagar.
- **Excluir conta**: apaga `users/{uid}` e `members/{uid}` e desliga o `uid` da moradora, que continua no placar. Se for a última pessoa da casa, a casa inteira e o código de convite são apagados. Quem conta como "última pessoa" é decidido com leituras do servidor (nunca do cache offline), e um membro provisório (alguém que digitou o código e desistiu) não conta.

---

## Integrações externas

### Firebase Authentication (conta)

- **E-mail e senha**, com recuperação de senha por e-mail (`sendPasswordResetEmail`).
- **Login com Google** pelo Credential Manager (`GetGoogleIdOption`) + `GoogleAuthProvider`. Conta nova cai na mesma tela "Sua casa".
- Os erros do Firebase viram mensagens em português (`AuthErrors`), e excluir a conta pede login recente (até 5 minutos).

### Cloud Firestore (casa compartilhada)

- Fonte da verdade da casa, com **cache offline persistente**: o app abre com os dados do cache sem internet e as escritas sincronizam quando a conexão volta.
- Leituras por *snapshot listeners* (`callbackFlow`), então os dois celulares da casa veem as mudanças quase em tempo real.
- Escritas de pontos em `WriteBatch` + `FieldValue.increment`; fechar a semana em `runTransaction`.
- Regras de segurança em [`firestore.rules`](firestore.rules) (veja [Segurança](#segurança-e-privacidade)).

### Firebase AI Logic + App Check (Juiz IA)

- O Gemini é chamado com `Firebase.ai(backend = GenerativeBackend.googleAI())` (Gemini Developer API), sem nenhuma chave no app.
- **Saída estruturada**: `responseMimeType = application/json` + `responseSchema`, então a resposta já chega no formato das data classes do app.
- **Modelo**: `gemini-3.5-flash` (constante `GEMINI_MODEL` em `data/ai/JsonModel.kt`).
- **Três usos**: equilibrar a semana, sugerir trocas de tarefa e anunciar o resultado do Acordo da Semana.
- **Prompts** em português, com a persona "Juiz Justo": tom de amigo de casa, curto, sem humilhar ninguém. Recebem moradoras e pontos, tarefas pendentes, histórico de 7 dias e previsão hora a hora.
- **App Check**: Play Integrity no build de release e provedor de debug no build de debug. Com a exigência ligada no console, só o app verdadeiro consegue chamar o Gemini pelo projeto.

### Open-Meteo (clima)

- **Endpoint**: `GET https://api.open-meteo.com/v1/forecast`, **sem chave**.
- Pede `current=temperature_2m,weather_code,is_day` e `hourly=temperature_2m,precipitation_probability,weather_code,is_day` para 30 horas, com `timezone=auto` e `timeformat=unixtime`.
- `WeatherMapper` traduz os **códigos WMO** para português ("Garoa", "Pancadas de chuva", "Trovoada") e gera a leitura das próximas 12 horas: até quando vai o sol, quando a chuva para e a próxima chuva prevista.
- Se a rede cair, o app usa o último clima válido e, sem nenhum, mostra o card em modo offline.
- **Atribuição**: o card exibe "Dados: Open-Meteo.com", como pede a licença CC BY 4.0 do plano gratuito.

---

## Design system

O design system completo, com tokens, motivação e voz, está em **[`docs/design-system.md`](docs/design-system.md)**. Ele está implementado em `ui/theme/Theme.kt` e `ui/components/`.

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
| `BrandPage`, `BrandHeader`, `BrandPanel` | Telas de conta e de entrada na casa: cabeçalho terracota em degradê e painel arredondado que sobe sobre ele |
| `TabPage`, `TabHeader`, `TabHeaderAction` | Cabeçalho das abas: logo, plaquinha com casa e semana, botão de tema, título e cartão principal |
| `ParleeCard`, `StatTile` | Card branco elevado e bloco com rótulo e número grande |
| `PrimaryButton`, `SecondaryButton`, `PillButton`, `CircleAction` | Pílula terracota com estado de carregamento, pílula com contorno, pílula compacta e ação em círculo |
| `ParleeTextField` | Rótulo acima, fundo rosado, borda em pílula, ícone, mostrar/ocultar senha |
| `PillSwitcher`, `ChoiceChip` | Seletor de seção e chips de escolha |
| `ParleeDialog`, `ConfirmDialog` | Diálogos com ícone, botões em pílula e confirmação em vermelho para o que não tem volta |
| `Tag`, `EffortTag`, `OutdoorTag`, `HandoverTag` | Selos de esforço, "Externa" e "de → para" na divisão |
| `PersonAvatar`, `AvatarStack`, `ColorDot` | Identidade de cada moradora por cor |
| `PrizeDialog`, `WeekResultDialog` | Prêmio da semana com as regras do acordo, e o resultado |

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
| Backend | Firebase (BoM): Auth, Cloud Firestore, AI Logic, App Check | 35.3.0 |
| Login com Google | Credential Manager + Google ID | 1.6.0 / 1.2.1 |
| Rede | Retrofit + OkHttp (logging BASIC) | 3.0.0 / 5.5.1 |
| Serialização | kotlinx.serialization (JSON) | 1.13.0 |
| Build | Android Gradle Plugin + Gradle (Kotlin DSL, version catalog) | 9.5.3 / 9.9.3 |
| IA | Gemini pelo Firebase AI Logic (Gemini Developer API, structured output) | `gemini-3.5-flash` |
| Clima | Open-Meteo Forecast API | `v1` |
| Testes | JUnit 4 · `@firebase/rules-unit-testing` no emulador do Firestore | 4.13.2 / 6 |

**SDK:** `minSdk 26` (Android 8.0) · `targetSdk 36` · `compileSdk 37` · Java 17.

---

## Como rodar

### Pré-requisitos

- **Android Studio** recente, com a **SDK Platform 37** instalada
- **JDK 17** (o embutido no Android Studio serve) para o Gradle
- Um **projeto Firebase** seu, com o `google-services.json` (veja [Configuração para forks](#configuração-para-forks)). Sem ele o build não roda.
- Um aparelho com Android 8.0+ e Google Play Services (depuração USB ativada) ou um emulador com Google Play
- *(Só para os testes das regras)* **Node.js** e **Java 21+**

### Passo a passo

```bash
git clone https://github.com/jenniffermartinsf/parlee-app.git
cd parlee-app
```

1. Crie o seu projeto Firebase e coloque o `google-services.json` em `app/` ([passo a passo](#configuração-para-forks)).
2. Abra a pasta no Android Studio e deixe o Gradle sincronizar. O `local.properties` com `sdk.dir` é criado sozinho.
3. Rode o app (▶ Run) ou, pelo terminal:

```bash
./gradlew installDebug
```

4. Na primeira abertura, toque em **Entrar no acordo** → **Criar conta** e depois em **Criar casa**. A casa já começa com 8 tarefas sugeridas e um código de convite para chamar quem mora com você.

### Outros comandos

```bash
./gradlew assembleDebug        # gera o APK de debug em app/build/outputs/apk/debug/
```

```bash
./gradlew testDebugUnitTest    # roda os testes unitários
```

```bash
./gradlew bundleRelease        # .aab de release com R8, para a Play Store
```

```bash
./gradlew assembleRelease -Pparlee.signReleaseWithDebug=true   # release assinado com a chave de debug
```

O último serve para testar o build de release (R8 ligado) num aparelho que já tem o debug instalado: a assinatura é a mesma, então `adb install -r -d` atualiza o app sem apagar os dados nem o token de debug do App Check. Nesse build o App Check usa o Play Integrity, que só valida apps instalados pela Play; fora dela a IA cai no juiz por regras.

### Assinatura de release

O release é assinado com uma **chave de upload** que fica fora do repositório. Crie a sua e um `keystore.properties` na raiz do projeto (já ignorado pelo Git):

```bash
keytool -genkeypair -v -keystore ~/.android/parlee/upload-keystore.jks -storetype PKCS12 -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

```properties
storeFile=/Users/voce/.android/parlee/upload-keystore.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

Sem o `keystore.properties` o release sai sem assinatura (o build continua funcionando). Guarde a chave e as senhas num lugar seguro: com o Play App Signing a Play assina o app com a própria chave, e a de upload só pode ser trocada com um pedido no Play Console. Depois da primeira publicação, cadastre no Firebase (Configurações do projeto → seu app Android) a **SHA-256 da chave de assinatura do app**, que aparece no Play Console em *Integridade do app*, para o Play Integrity e o login com Google funcionarem no app baixado da loja.

---

## Configuração

### Configuração para forks

O repositório não traz nenhum arquivo do projeto Firebase da autora: `app/google-services.json`, `.firebaserc`, `.firebase/` e os logs do Firebase estão no `.gitignore`. Cada fork usa o próprio projeto:

1. **Crie um projeto** no [console do Firebase](https://console.firebase.google.com/) e registre um app Android com o pacote `com.parlee.app` (ou o `applicationId` do seu fork).
2. **Cadastre as impressões digitais SHA-1 e SHA-256** da sua chave de debug (`./gradlew signingReport`) e, para publicar, as da chave de release ou da Play App Signing. O login com Google e o Play Integrity dependem delas.
3. **Authentication** → ative os provedores **E-mail/senha** e **Google**.
4. **Firestore Database** → crie o banco em **modo produção** (o Parlee usa `southamerica-east1`; escolha a região mais perto de quem vai usar).
5. **Firebase AI Logic** → ative com a **Gemini Developer API**.
6. **App Check** → registre o app com **Play Integrity**. Rode o build de debug uma vez, copie o token que aparece no Logcat com a tag `DebugAppCheckProvider` e cadastre-o em *App Check → Apps → Gerenciar tokens de debug*.
7. **Baixe o `google-services.json`** de novo (depois de ativar o Google, para ele trazer o cliente OAuth web) e coloque em `app/`.
8. **Publique as regras e os índices** com o [Firebase CLI](https://firebase.google.com/docs/cli):

```bash
firebase deploy --only firestore:rules,firestore:indexes --project SEU_PROJETO
```

9. **Antes de distribuir o app para outras pessoas**, ligue a **exigência (enforcement) do App Check** para o Firebase AI Logic em *App Check → APIs → Firebase AI Logic → Exigir*. Faça isso depois de usar o Juiz uma vez e conferir nas métricas dessa API que as chamadas chegam verificadas (no debug, só com o token do passo 6 cadastrado). Sem a exigência, o AI Logic aceita chamadas sem App Check, e a cota do Gemini do projeto fica aberta a quem copiar a configuração do APK.
10. **Antes de publicar**, ligue também a exigência do App Check para o **Cloud Firestore** (*App Check → APIs → Cloud Firestore*), depois de conferir nas métricas do App Check que as chamadas do app chegam verificadas. Sem isso, qualquer conta criada fora do app (pela API do Auth) pode chamar o Firestore direto; as regras continuam valendo, mas o App Check tira o acesso de scripts.

Sem o AI Logic ativo, sem rede ou com o App Check recusando (por exemplo, exigência ligada e token de debug não cadastrado), o Juiz usa as regras locais e a tela avisa, na divisão e na troca de tarefa, que a sugestão veio delas ("O Gemini não respondeu agora; esta sugestão veio das regras locais do Parlee."). Para trocar o modelo, mude a constante `GEMINI_MODEL` em `data/ai/JsonModel.kt`.

### Clima (`local.properties`)

As configurações locais ficam em **`local.properties`**, que está no `.gitignore` e **nunca** vai para o repositório. Elas viram campos do `BuildConfig` na compilação. O app **não usa chave do Gemini**: as antigas `GEMINI_API_KEY` e `GEMINI_MODEL` não são mais lidas e podem ser apagadas.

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

---

## Testes

### Unitários (JVM)

```bash
./gradlew testDebugUnitTest
```

103 testes em `app/src/test`, sem Android nem Firebase de verdade:

| Teste | O que cobre |
|---|---|
| `WeekRefereeTest` | Regras do Acordo da Semana: quem ficou atrás paga, diferença pequena vira prêmio coletivo, limite de 30 pts, meta não batida, empates e nomes unidos em português |
| `PointsMathTest` | Quem ganha ou perde pontos ao concluir ou reabrir (reabrir desconta de quem ganhou, mesmo com a tarefa reatribuída) |
| `InviteCodeTest` | Código de 8 caracteres (e o antigo de 4) digitado em minúsculas, com espaços ou sem o `PRL-` é normalizado; códigos inválidos são recusados |
| `HouseRulesTest` | Cor livre para a moradora nova e regras da casa |
| `LeavePlanTest` | Sair ou excluir a conta: nunca decide "última pessoa" pelo cache, passa a posse quando a dona sai, ignora membro provisório |
| `WeekClosingTest` | Fechar a semana em dois celulares ao mesmo tempo, reabrir tarefa concluída durante o fechamento e zerar moradora ou tarefa criada depois da leitura das listas |
| `ServerCallsTest` | Ação de conta ou casa sem resposta do servidor vira "Sem internet" em 15 s |
| `FirestoreMappingTest` | Mapeamento Firestore ↔ modelos (campos ausentes, números como `Long`) |
| `GeminiJudgeParsingTest` | JSON do Gemini vira plano com origem "IA"; IDs desconhecidos são descartados |
| `SessionStatesTest` | Quando a sessão pede casa, espera o servidor, abre a casa (inclusive offline pelo cache) ou mostra "Sem internet" |
| `CacheFirstTest` | Concluir tarefa lê do cache e só vai à rede quando o dado não está lá |
| `JudgeTextsTest` | A divisão e a troca dizem se a sugestão veio do Gemini ou das regras locais |
| `PlanPreviewTest` | Prévia da divisão: projeção do placar, só o que muda de mão, e ignora tarefas concluídas ou desconhecidas |
| `TabTextsTest` | Textos das abas (singular e plural, regra do equilíbrio, clima bom para tarefa externa) e a inclinação da barra de equilíbrio |
| `BalanceScaleTest` | Inclinação da balança da splash |
| `AccountTextsTest`, `ParleeUiStateTest` | Textos de conta e convite e o estado da tela |

### Regras do Firestore (emulador)

```bash
cd firestore-tests
npm install
JAVA_HOME=/caminho/do/jdk-21 npx firebase emulators:exec --only firestore --project demo-parlee "node --test"
```

42 testes com `@firebase/rules-unit-testing` no emulador do Firestore (projeto `demo-parlee`, sem tocar no projeto real): criar casa, acesso de quem não é membro, entrar com código certo e errado, códigos de convite, perfil, apagar a casa (só a dona), passar a posse, a dona trocando o código e removendo alguém, os lotes que o app grava (entrar, sair, excluir conta) e o placar (duas pessoas somando pontos ao mesmo tempo, reabrir tarefa reatribuída, fechar a semana e zerar quem foi criado durante o fechamento). O emulador do `firebase-tools` atual exige **Java 21 ou mais novo**; o Gradle do app continua no Java 17.

### No aparelho

O fluxo completo foi verificado num Galaxy A06 (Android 16) com o projeto Firebase de verdade: criar conta e casa, convidar, entrar com o código numa segunda conta, concluir tarefas e ver os pontos na outra conta, concluir offline e sincronizar, fechar a semana offline (mensagem "Conecte-se para fechar a semana."), sugestão do Gemini pelo AI Logic, seletor de contas do login com Google e excluir conta.

> **Testando offline num Samsung:** o modo avião pode deixar o Wi-Fi ligado. Desligue o Wi-Fi também (ou rode `adb shell cmd wifi set-wifi-enabled disabled`) antes de concluir que o app está sem rede.

---

## Segurança e privacidade

- **Nenhuma chave no APK nem no repositório**: o Gemini é chamado pelo Firebase AI Logic, e o `google-services.json` (que só identifica o projeto, não é segredo) fica fora do git para cada fork usar o seu.
- **App Check**: Play Integrity no release e token de debug no debug. Com a exigência ligada, chamadas ao AI Logic (e, antes de publicar, ao Firestore; ver passo 10 da configuração) que não vêm do app verdadeiro são recusadas.
- **Regras do Firestore** ([`firestore.rules`](firestore.rules)), testadas no emulador:
  - só quem tem `houses/{h}/members/{uid}` lê ou escreve a casa; ninguém lista casas nem códigos;
  - para entrar, a pessoa cria o próprio `members/{uid}` com o `code`, e a regra só aceita se ele for igual ao `inviteCode` da casa;
  - código de convite novo com 8 caracteres (não dá para adivinhar com um script);
  - `users/{uid}` só pelo próprio dono; só a dona da casa troca o código (o novo e o antigo no mesmo lote), passa a posse para outro membro, remove alguém e apaga a casa;
  - cada pessoa só altera o próprio vínculo e pode sair quando quiser.
- **Senhas** ficam com o Firebase Authentication: o app nunca guarda senha.
- **Excluir conta** dentro do app (exigência da Play Store): apaga o perfil, o vínculo com a casa e a conta do Auth; a última pessoa leva a casa junto.
- **Dados enviados**: o contexto da casa (primeiros nomes, tarefas e pontos) vai ao Gemini quando alguém pede uma sugestão. Nada de localização: as coordenadas do clima vêm da configuração.
- **Logs de rede** do clima em nível `BASIC` (método, URL e status), sem corpo nem headers.
- **Permissões**: apenas `INTERNET`.
- **Release** com R8 (minify). As bibliotecas trazem as próprias regras de consumo.

### Política de privacidade e exclusão de conta

- [Política de privacidade](https://jenniffermartinsf.github.io/parlee-app/privacidade)
- [Excluir sua conta](https://jenniffermartinsf.github.io/parlee-app/excluir-conta)

As páginas ficam em `docs/` e são publicadas pelo GitHub Pages. Num fork, troque o nome e o e-mail de contato antes de publicar o seu app.

---

## Decisões técnicas

| Decisão | Por quê |
|---|---|
| **Firestore como fonte única da verdade** | Uma fonte só para os celulares da casa; sincronização e offline já vêm do SDK, sem copiar dados entre Room e nuvem. |
| **Incremento atômico nos pontos** | Duas pessoas concluindo tarefas ao mesmo tempo nunca perdem pontos, e funciona offline. |
| **Transação para fechar a semana** | Dois celulares não fecham a mesma semana; exige internet, e o app diz isso. |
| **Casa por código de convite** | Simples de passar por mensagem, e a regra do Firestore valida o código sem backend. |
| **Firebase AI Logic + App Check em vez de backend próprio** | Tira a chave do APK sem Cloud Functions nem plano pago. |
| **Juiz com fallback por regras** | A IA é o diferencial, mas nunca um ponto único de falha. |
| **`responseSchema` + validação dos IDs** | Contrato tipado; a resposta do Gemini nunca aponta para uma tarefa ou moradora que não existe. |
| **Open-Meteo em vez de OpenWeather** | Sem chave, previsão hora a hora com chance de chuva, ideal para "faça antes da chuva". |
| **Regras puras (`WeekReferee`, `PointsMath`, `InviteCode`, `WeatherMapper`)** | Lógica de negócio testável sem Android. |
| **DI manual** | Um módulo, poucas dependências: clareza sem o custo do Hilt. |
| **Um `ParleeUiState` imutável** | Estado previsível, fácil de depurar e de recompor. |
| **Fontes empacotadas** | Identidade visual garantida offline e sem atraso no primeiro frame. |
| **Prêmio coletivo quando equilibrado** | Premia o equilíbrio, que é a proposta do app, e não só a competição. |

---

## Limitações e próximos passos

- [x] Chave de upload, assinatura de release e build com R8 testado no aparelho (clima, Firestore e respostas do Gemini).
- [ ] **Publicação na Play Store**: ficha da loja, política de privacidade, segurança dos dados, teste fechado e a SHA-256 da chave de assinatura do Play no Firebase.
- [ ] Várias casas por conta (hoje uma pessoa pertence a uma casa por vez).
- [ ] Localização automática para o clima (opcional, com permissão).
- [ ] Notificações: lembrete de tarefa e aviso de "vai chover, recolha a roupa".
- [ ] Testes de UI (Compose) instrumentados.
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
