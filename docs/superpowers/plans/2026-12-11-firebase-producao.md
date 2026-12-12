# Parlee em produção com Firebase — Plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Trocar conta local, Room e chave do Gemini por Firebase Auth, Firestore (casa compartilhada por código de convite) e Firebase AI Logic com App Check.

**Architecture:** O Firestore vira a fonte única da verdade: repositórios expõem `Flow` a partir de snapshot listeners e o cache offline do SDK cobre o modo sem internet. Escritas de pontos usam `WriteBatch` + `FieldValue.increment`; fechar semana usa transação. O `GeminiJudge` passa a usar `Firebase.ai(GenerativeBackend.googleAI())` com `responseSchema`; o `FallbackJudge` continua.

**Tech Stack:** Kotlin 2.5, Compose/Material 3, Firebase BoM (auth, firestore, ai, appcheck-playintegrity, appcheck-debug), Credential Manager + googleid, kotlinx-coroutines-play-services, Firebase CLI + emulador para as regras.

**Spec:** `docs/superpowers/specs/2026-12-11-firebase-producao-design.md`

## Global Constraints

- Projeto Firebase: `parlee-app`; app Android `com.parlee.app` (App ID `1:470238099774:android:395a446008e081f8a2146f`); Firestore em `southamerica-east1`.
- `app/google-services.json`, `.firebaserc`, `.firebase/` e `firebase-debug.log` fora do git (já no `.gitignore`).
- Nenhuma chave do Gemini no APK, no `BuildConfig` ou no repositório: `GEMINI_API_KEY` e `GeminiApi.kt` saem.
- Código de convite: `PRL-` + 4 caracteres do alfabeto `ABCDEFGHJKLMNPQRSTUVWXYZ23456789`.
- IDs de moradora, tarefa e semana viram `String` (ID do documento no Firestore).
- Textos em português do Brasil, linguagem neutra, componentes e tokens do design system existentes.
- Commits em Conventional Commits em PT-BR, só com a identidade git da Jenniffer, **sem Co-Authored-By nem menção a IA**.
- Manter MVVM com `ParleeViewModel` único e DI manual em `AppContainer`.

## Review Focus

1. **Duas pessoas concluem tarefas ao mesmo tempo** → os pontos das duas entram (incremento atômico, nunca leitura+escrita). Teste em Task 5.
2. **Código de convite digitado com minúsculas, espaços ou sem o `PRL-`** → é normalizado e aceito. Teste em Task 2.
3. **Código errado ou de outra casa** → a regra recusa e a tela diz "Código não encontrado". Teste nas regras (Task 3) e em Task 4.
4. **Sem internet ao abrir o app já logado** → mostra os dados do cache, não tela em branco; fechar semana offline mostra "Conecte-se para fechar a semana". Verificação manual em Task 8.
5. **Última pessoa exclui a conta** → a casa e o código de convite somem; com outra pessoa na casa, só o vínculo dela sai. Teste em Task 4.

---

### Task 1: Firebase no build, App Check e arquivos do projeto

**Files:**
- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`
- Modify: `app/src/main/java/com/parlee/app/ParleeApp.kt`
- Create: `firebase.json`, `firestore.rules` (versão mínima: nega tudo), `firestore.indexes.json`

**Interfaces:**
- Produces: `Firebase` inicializado no `ParleeApp.onCreate()` com App Check: `DebugAppCheckProviderFactory` quando `BuildConfig.DEBUG`, senão `PlayIntegrityAppCheckProviderFactory`.

- [ ] **Step 1:** Adicionar ao catálogo: plugin `com.google.gms.google-services`, `firebase-bom` (última estável), `firebase-auth`, `firebase-firestore`, `firebase-ai`, `firebase-appcheck-playintegrity`, `firebase-appcheck-debug` (só `debugImplementation`), `androidx.credentials`, `credentials-play-services-auth`, `googleid`, `kotlinx-coroutines-play-services`. Conferir versões no Context7/Maven antes.
- [ ] **Step 2:** Aplicar o plugin no `app/build.gradle.kts`; remover os `buildConfigField` `GEMINI_API_KEY` e `GEMINI_MODEL` (o modelo vira constante `GEMINI_MODEL` em `GeminiJudge`, valor atual `gemini-3.5-flash`).
- [ ] **Step 3:** Inicializar App Check em `ParleeApp`.
- [ ] **Step 4:** `./gradlew assembleDebug` → BUILD SUCCESSFUL (o resto do app ainda compila: o Gemini antigo fica até a Task 6).
- [ ] **Step 5:** Commit `build: adiciona Firebase, App Check e configuração do projeto`.

### Task 2: Modelos com IDs String, mapeamento Firestore e código de convite

**Files:**
- Create: `app/src/main/java/com/parlee/app/data/model/HouseModels.kt` (substitui `data/local/Entities.kt`)
- Create: `app/src/main/java/com/parlee/app/data/remote/FirestoreMapping.kt`
- Create: `app/src/main/java/com/parlee/app/data/house/InviteCode.kt`
- Test: `app/src/test/java/com/parlee/app/data/FirestoreMappingTest.kt`, `app/src/test/java/com/parlee/app/data/InviteCodeTest.kt`
- Modify: `data/model/Models.kt` (`Assignment.choreId/residentId`, `SwapOption.givenChoreId/withResidentId/receivedChoreId` → `String`), `data/week/WeekReferee.kt` e seu teste (import novo)

**Interfaces:**
- Produces: `ResidentEntity(id: String, name: String, avatarColorHex: String, weeklyPoints: Int = 0, uid: String? = null)`, `ChoreEntity(id: String, title, effortPoints, isOutdoor, assignedResidentId: String?, isCompleted, aiJustification: String?)`, `WeekEntity(id: String, …mesmos campos de hoje…)`, `HistoryEntity(id: String, choreTitle, residentName, pointsEarned, completedAt)`, `House(id: String, name: String, inviteCode: String, ownerUid: String, currentWeekId: String?)`, `UserProfile(uid: String, name: String, email: String, houseId: String?)`. Nomes `*Entity` mantidos para reduzir mudança na UI; `Effort` e `WeekOutcome` se mudam para o mesmo arquivo.
- Produces: em `FirestoreMapping.kt`, para cada modelo `fun X.toMap(): Map<String, Any?>` e `fun DocumentSnapshot.toX(): X?` (o `id` vem de `snapshot.id`, nunca do mapa).
- Produces: `object InviteCode { fun generate(random: Random = Random.Default): String; fun normalize(input: String): String? }`.

- [ ] **Step 1: Testes que falham**

```kotlin
@Test fun generate_hasPrefixAndUnambiguousChars() {
    val code = InviteCode.generate(Random(42))
    assertTrue(Regex("^PRL-[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{4}$").matches(code))
}
@Test fun normalize_acceptsLowercaseSpacesAndMissingPrefix() {
    assertEquals("PRL-4K7Q", InviteCode.normalize(" prl-4k7q "))
    assertEquals("PRL-4K7Q", InviteCode.normalize("4k7q"))
    assertEquals("PRL-4K7Q", InviteCode.normalize("PRL 4K7Q"))
}
@Test fun normalize_rejectsInvalid() {
    assertNull(InviteCode.normalize("PRL-4K7"))
    assertNull(InviteCode.normalize("PRL-0O1I"))
    assertNull(InviteCode.normalize(""))
}
@Test fun chore_roundTripsThroughMap() {
    val chore = ChoreEntity("c1", "Lavar quintal", 40, isOutdoor = true, assignedResidentId = "r2")
    assertEquals(chore, choreFromMap("c1", chore.toMap()))
}
```

(`choreFromMap(id, map)` é a função pura usada por `DocumentSnapshot.toChore()`; idem para os outros modelos, com um teste de ida e volta para cada um, incluindo `uid = null` e `assignedResidentId = null`.)

- [ ] **Step 2:** `./gradlew testDebugUnitTest` → falha por símbolos inexistentes.
- [ ] **Step 3:** Implementar modelos, mapeamento e `InviteCode`; trocar os imports em `WeekReferee` e no teste.
- [ ] **Step 4:** `./gradlew testDebugUnitTest --tests '*InviteCodeTest' --tests '*FirestoreMappingTest' --tests '*WeekRefereeTest'` → PASS. (O app em si só volta a compilar na Task 5.)
- [ ] **Step 5:** Commit `feat(dados): cria modelos da casa com IDs do Firestore e código de convite`.

### Task 3: Regras de segurança do Firestore com testes no emulador

**Files:**
- Modify: `firestore.rules`
- Create: `firestore-tests/package.json`, `firestore-tests/rules.test.mjs`

**Interfaces:**
- Produces: as regras do spec (seção "Regras de segurança"). Pertencer à casa = existir `houses/{h}/members/{uid}`. Criar o próprio `members/{uid}` só com `code == get(/houses/h).data.inviteCode` **ou** sendo o `ownerUid` da casa. `inviteCodes/{code}`: `get` para logados, `create` só por quem é dono da casa apontada, sem `list`/`update`. `houses/{h}`: `create` com `ownerUid == auth.uid`; `read/update` por membros; `delete` por membros. `users/{uid}`: só o dono.

- [ ] **Step 1: Testes que falham** (`@firebase/rules-unit-testing` + `node:test`), cada um com `assertSucceeds`/`assertFails`:
  - `dono cria casa, membro de si mesmo e código de convite` → sucesso.
  - `pessoa de fora não lê a casa nem as tarefas` → falha.
  - `entra com o código certo` → sucesso; `entra com código errado` → falha.
  - `membro conclui tarefa e incrementa pontos` → sucesso.
  - `pessoa de fora não lista inviteCodes, mas faz get de um código` → `list` falha, `get` sucesso.
  - `ninguém lê users/{outro uid}` → falha.
- [ ] **Step 2:** `cd firestore-tests && npm install && npx firebase emulators:exec --only firestore --project demo-parlee "node --test"` → testes falham (regra nega tudo).
- [ ] **Step 3:** Escrever as regras.
- [ ] **Step 4:** Mesmo comando → todos PASS. (Se o emulador não rodar no Mac, registrar o motivo no commit e seguir; a verificação vira manual na Task 8.)
- [ ] **Step 5:** Commit `feat(firestore): adiciona regras de segurança da casa compartilhada`.

### Task 4: Conta (Firebase Auth) e casa (criar, entrar com código, convidar, excluir)

**Files:**
- Create: `app/src/main/java/com/parlee/app/data/AuthRepository.kt` (substitui `AccountRepository.kt`)
- Create: `app/src/main/java/com/parlee/app/data/house/HouseRepository.kt`
- Create: `app/src/main/java/com/parlee/app/data/house/StarterChores.kt` (as 8 tarefas de hoje do `SeedData`)
- Test: `app/src/test/java/com/parlee/app/data/HouseRulesTest.kt`

**Interfaces:**
- Produces `AuthRepository`:
  - `val session: Flow<SessionState>` com `sealed interface SessionState { Loading; SignedOut; NeedsHouse(profile: UserProfile); Ready(profile: UserProfile, houseId: String) }`
  - `suspend fun signUp(name: String, email: String, password: String): AuthResult`
  - `suspend fun signIn(email: String, password: String): AuthResult`
  - `suspend fun signInWithGoogle(activity: Activity): AuthResult` (Credential Manager, `GetGoogleIdOption` com `default_web_client_id` do `google-services.json`)
  - `suspend fun sendPasswordReset(email: String): AuthResult`
  - `fun signOut()`
  - `suspend fun deleteAccount(): AuthResult` (usa `HouseRepository.leaveHouse` antes de apagar o usuário; se o Auth pedir login recente, devolve `AuthResult.Error("Entre de novo para excluir a conta.")`)
  - `AuthResult` mantém `Success`/`Error(message)`; mensagens de erro do Firebase traduzidas (e-mail em uso, senha fraca, credencial inválida, sem rede).
- Produces `HouseRepository`:
  - `suspend fun createHouse(profile: UserProfile, houseName: String): String` (casa, `members/{uid}`, moradora ligada ao `uid` com a primeira cor da paleta, semana aberta, `StarterChores`, `inviteCodes/{code}` sem colisão — até 5 tentativas — e `users/{uid}.houseId`, tudo num `WriteBatch` depois de achar o código livre)
  - `suspend fun findHouseByCode(rawCode: String): JoinPreview?` com `JoinPreview(houseId: String, houseName: String, code: String, unclaimedResidents: List<ResidentEntity>)` (usa `InviteCode.normalize`; `null` = "Código não encontrado")
  - `suspend fun joinHouse(profile: UserProfile, preview: JoinPreview, claimResidentId: String?)` (`null` = cria moradora nova com a primeira cor livre)
  - `suspend fun leaveHouse(uid: String, houseId: String)` (desliga `uid` da moradora, apaga `members/{uid}`; se não sobrar membro, apaga a casa, subcoleções e `inviteCodes/{code}`)
  - `fun observeHouse(houseId: String): Flow<House?>`
- Funções puras testáveis em `HouseRules` (mesmo arquivo do repositório ou `house/HouseRules.kt`): `fun firstFreeColor(used: Set<String>): String`, `fun shouldDeleteHouse(remainingMembers: Int): Boolean`.

- [ ] **Step 1: Testes que falham**

```kotlin
@Test fun firstFreeColor_skipsUsed() {
    assertEquals(PALETTE[1], HouseRules.firstFreeColor(setOf(PALETTE[0])))
    assertEquals(PALETTE[0], HouseRules.firstFreeColor(PALETTE.toSet()))  // todas usadas: volta ao início
}
@Test fun lastMemberLeaving_deletesHouse() {
    assertTrue(HouseRules.shouldDeleteHouse(remainingMembers = 0))
    assertFalse(HouseRules.shouldDeleteHouse(remainingMembers = 1))
}
```

(`PALETTE` = as cores de avatar que a tela de moradora já oferece, movidas para `HouseRules`.)
- [ ] **Step 2:** Rodar → falha.
- [ ] **Step 3:** Implementar `HouseRules`, `AuthRepository`, `HouseRepository`, `StarterChores`.
- [ ] **Step 4:** `./gradlew testDebugUnitTest --tests '*HouseRulesTest'` → PASS.
- [ ] **Step 5:** Commit `feat(conta): adiciona conta no Firebase Auth e casa com código de convite`.

### Task 5: ParleeRepository no Firestore e remoção do Room

**Files:**
- Modify: `app/src/main/java/com/parlee/app/data/ParleeRepository.kt`
- Create: `app/src/main/java/com/parlee/app/data/house/PointsMath.kt`
- Test: `app/src/test/java/com/parlee/app/data/PointsMathTest.kt`
- Delete: `data/local/` (Daos, Entities, ParleeDatabase, SeedData), schemas do Room, plugins/dependências `room` e `ksp` se não houver outro uso
- Modify: `AppContainer.kt` (sem banco; cria `FirebaseAuth`, `FirebaseFirestore`, repositórios)

**Interfaces:**
- Consumes: modelos e `FirestoreMapping` (Task 2), `HouseRepository` (Task 4).
- Produces `ParleeRepository(firestore, houseId: String, judge: FairJudge, weatherApi, …)` com as mesmas operações de hoje, IDs `String`: `residents: Flow<List<ResidentEntity>>`, `chores`, `currentWeek: Flow<WeekEntity?>`, `closedWeeks`, `history`; `setChoreCompleted(choreId: String, completed: Boolean)`, `setPrize`, `closeWeek(): WeekEntity`, `setWeekPaid(weekId: String, paid)`, `saveResident`, `deleteResident`, `saveChore`, `deleteChore`, `fetchWeather`, `balanceWeek`, `applyPlan`, `suggestSwap(choreId: String)`, `applySwap`.
- Produces em `PointsMath`: `fun pointsDelta(chore: ChoreEntity, completed: Boolean): Int` (só a parte pura; o repositório aplica com `FieldValue.increment(delta)` num `WriteBatch` junto do `isCompleted` e da entrada/remoção no `history`).
- `closeWeek` roda em `runTransaction`; sem rede lança `OfflineException` e o ViewModel mostra "Conecte-se para fechar a semana".

- [ ] **Step 1: Teste que falha**

```kotlin
@Test fun completingAddsAndReopeningRemovesPoints() {
    val chore = ChoreEntity("c1", "Faxina", 40, assignedResidentId = "r1")
    assertEquals(40, pointsDelta(chore, completed = true))
    assertEquals(-40, pointsDelta(chore.copy(isCompleted = true), completed = false))
    assertEquals(0, pointsDelta(chore.copy(isCompleted = true), completed = true))   // já concluída: nada muda
    assertEquals(0, pointsDelta(chore.copy(assignedResidentId = null), completed = true))
}
```

- [ ] **Step 2:** Rodar → falha.
- [ ] **Step 3:** Implementar `PointsMath` e reescrever o repositório; remover o Room.
- [ ] **Step 4:** `./gradlew testDebugUnitTest` → todos PASS.
- [ ] **Step 5:** Commit `refactor(dados): troca o Room pelo Firestore como fonte da verdade`.

### Task 6: Gemini pelo Firebase AI Logic

**Files:**
- Modify: `app/src/main/java/com/parlee/app/data/ai/GeminiJudge.kt`
- Delete: `app/src/main/java/com/parlee/app/data/remote/GeminiApi.kt`
- Modify: `AppContainer.kt`, `README.md` (seção Configuração)

**Interfaces:**
- Produces: `GeminiJudge(model: GenerativeModel)` implementando `FairJudge` com os mesmos prompts; esquemas `Schema.obj` equivalentes aos `responseSchema` atuais, com IDs `string`. Validação dos IDs devolvidos contra os IDs da casa continua. `const val GEMINI_MODEL = "gemini-3.5-flash"`.
- `AppContainer.isAiAvailable: Boolean` = `FirebaseApp` inicializado (substitui o antigo "chave configurada"); o ViewModel usa isso em `isGeminiConfigured`.

- [ ] **Step 1:** Ajustar o teste de parsing existente (se houver) ou criar `GeminiJudgeParsingTest` cobrindo: JSON válido vira `BalancePlan` com `source = AI`; ID de tarefa desconhecido é descartado.
- [ ] **Step 2:** Rodar → falha.
- [ ] **Step 3:** Implementar com `Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(GEMINI_MODEL, generationConfig { responseMimeType = "application/json"; responseSchema = … })`.
- [ ] **Step 4:** `./gradlew testDebugUnitTest` → PASS; `grep -rn "GEMINI_API_KEY" app/` → nada.
- [ ] **Step 5:** Commit `feat(ia): chama o Gemini pelo Firebase AI Logic com App Check`.

### Task 7: ViewModel e telas (conta, "Sua casa", convite, excluir conta)

**Files:**
- Modify: `ui/ParleeViewModel.kt`, `ui/ParleeRoot.kt`, `ui/auth/AuthScreens.kt`, `ui/house/HouseSetupScreen.kt`, `ui/home/HomeScreen.kt`, `ui/judge/AiJudgeScreen.kt`, `MainActivity.kt`
- Create: `ui/onboarding/HouseOnboardingScreen.kt`

**Interfaces:**
- Consumes: `AuthRepository.session`, `HouseRepository` (Task 4), `ParleeRepository` (Task 5).
- `ParleeViewModel` observa `session`: `SignedOut` → telas de conta; `NeedsHouse` → `HouseOnboardingScreen`; `Ready` → cria o `ParleeRepository(houseId)` e mostra as abas. Todos os `Int?` de ID viram `String?` (`filterResidentId`, `swapChoreId`, callbacks das telas).
- `accountResidentId` = moradora com `uid == profile.uid`; `userFirstName` = primeiro nome de `profile.name`.
- Cadastro perde o campo "nome da casa" (vai para "Criar casa").
- `HouseOnboardingScreen`: duas opções "Criar casa" (campo nome da casa) e "Entrar com código" (campo código → mostra `JoinPreview.houseName` e a lista "Sou a {nome}" + "Sou nova aqui" → entrar). Erros: "Código não encontrado", sem rede.
- Aba Casa: botão "Convidar para a casa" abre diálogo com o código, "Copiar" e "Compartilhar" (`Intent.ACTION_SEND`, texto: "Entre na nossa casa no Parlee com o código {code}"); "Excluir conta" com confirmação ("Sua conta e o seu vínculo com a casa serão apagados. Isso não pode ser desfeito.").
- "Esqueci a senha" chama `sendPasswordReset` e mostra "Enviamos um link para {email}".
- "Continuar com Google" chama `signInWithGoogle(activity)`.

- [ ] **Step 1:** `./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL, testes PASS.
- [ ] **Step 2:** Commit `feat(conta): adiciona telas de casa, convite e exclusão de conta`.

### Task 8: Console, verificação no celular e documentação

**Files:**
- Modify: `README.md` (arquitetura, modelo de dados, integrações, configuração para forks, segurança), `docs/design-system.md` se algum componente novo entrar

- [ ] **Step 1:** Guiar a Jenniffer no console: ativar Firestore (API + banco em `southamerica-east1`) se ainda não estiver; Authentication (E-mail/senha e Google); Firebase AI Logic (Gemini Developer API); App Check (Play Integrity + token de debug que o app imprime no Logcat como `DebugAppCheckProvider`).
- [ ] **Step 2:** `firebase deploy --only firestore:rules,firestore:indexes --project parlee-app` → "Deploy complete!".
- [ ] **Step 3:** No Galaxy A06 (`R9QY6017NBZ`): cadastrar conta A → criar casa → ver 8 tarefas → copiar o código → sair → cadastrar conta B → entrar com o código em minúsculas → escolher "Sou a {moradora}" → concluir tarefa → sair e entrar como A e ver os pontos → modo avião: concluir tarefa, voltar a rede e ver sincronizar; tentar fechar semana offline e ver a mensagem → pedir sugestão à IA (origem "Sugestão do Gemini") → excluir conta B → A continua com a casa.
- [ ] **Step 4:** Ligar a exigência do App Check para o AI Logic no console e repetir "pedir sugestão à IA".
- [ ] **Step 5:** Atualizar o README; commit `docs: documenta Firebase, casa compartilhada e configuração para forks`.
