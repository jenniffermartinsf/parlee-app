# Parlee em produção com Firebase (Auth, Firestore e AI Logic)

**Data:** 2026-12-11 · **Status:** aguardando aprovação

## Por que

O Parlee vai para a Play Store como app open-source. A primeira usuária real depois da Jenniffer é a esposa dela, que precisa ver **a mesma casa** no próprio celular. Depois, qualquer pessoa pode instalar e criar a sua casa.

Hoje isso não funciona: a conta e todos os dados ficam só no aparelho (Room + SharedPreferences), e a chave do Gemini vai dentro do APK, onde qualquer pessoa pode extraí-la.

## Objetivos

1. **Conta na nuvem** com Firebase Auth: e-mail e senha, recuperação de senha por e-mail de verdade e login com Google (o botão já existe na tela).
2. **Casa compartilhada** no Firestore: duas ou mais pessoas, cada uma no seu celular, veem e mexem nas mesmas tarefas, nos mesmos pontos e no mesmo prêmio, quase em tempo real.
3. **Entrar por código de convite** (decisão da Jenniffer): quem criou a casa toca em "Convidar" e manda um código curto (ex.: `PRL-4K7Q`). A outra pessoa cria a conta, digita o código e entra.
4. **IA sem chave no app**: o Gemini passa a ser chamado pelo Firebase AI Logic, protegido pelo App Check (Play Integrity em produção). As regras locais continuam como plano B.
5. **Continua funcionando offline**: concluir tarefa sem internet funciona e sincroniza quando a conexão volta.
6. **Excluir conta dentro do app** (exigência da Play Store para apps com criação de conta).

## Não objetivos

- Backend próprio (Cloud Functions). Fica para depois, se precisar.
- Notificações push.
- Migrar as contas e os dados locais de hoje: só existem a conta de teste e os dados de demonstração. O app novo começa do zero.
- Várias casas por conta. Uma pessoa pertence a uma casa por vez.
- Publicar na Play Store (este trabalho deixa o app pronto, mas a ficha da loja é outro passo).

## Antiobjetivos (seria um fracasso mesmo funcionando)

- Qualquer chave ou segredo do Gemini no APK ou no repositório.
- Uma pessoa conseguir ler ou alterar a casa de outra (regras do Firestore fracas).
- O app travar ou ficar em branco sem internet.
- Perder pontos quando as duas pessoas concluem tarefas ao mesmo tempo.

## Restrições

- Android nativo, Kotlin, Compose, MVVM com um `ParleeViewModel` e DI manual (`AppContainer`): manter.
- Repositório público: o `google-services.json` fica fora do git (como o `local.properties` hoje). O README explica como cada fork cria o próprio projeto Firebase.
- Commits só com a identidade git da Jenniffer, sem menção a IA.
- Projeto Firebase novo, criado pelo Firebase CLI que já está logado na conta dela (com o OK dela antes).

## Abordagens consideradas

| | Como funciona | A favor | Contra |
|---|---|---|---|
| **A. Firestore como fonte da verdade** *(escolhida)* | Repositórios observam o Firestore por snapshot listeners e expõem `Flow`. O cache offline do próprio Firestore cobre o modo sem internet. O Room sai. | Uma fonte só, menos código, sincronização e offline já resolvidos pelo SDK. | Reescreve o `ParleeRepository` e troca os IDs `Int` por `String` em todo o app. |
| B. Room local + sincronização com o Firestore | A UI continua no Room; listeners copiam o Firestore para o Room e as escritas vão para os dois. | A UI quase não muda. | Duas fontes da verdade, conflitos e muito código de cópia para manter. |
| C. Backend próprio (Cloud Functions) para IA e regras | O app chama funções que validam e chamam o Gemini. | Controle total, chave no servidor. | Exige plano pago (Blaze), mais infraestrutura para um projeto open-source pequeno. O AI Logic já resolve a chave. |

A Jenniffer deixou o "como" comigo; a escolha da **A** é minha. A B duplica o estado e a C é mais infraestrutura do que o problema pede.

## Desenho

### Modelo no Firestore

```
users/{uid}                     name, email, houseId, createdAt
inviteCodes/{code}              houseId                      (só leitura por get, nunca list)
houses/{houseId}                name, inviteCode, ownerUid, createdAt, currentWeekId
houses/{houseId}/members/{uid}  name, residentId, code, joinedAt   ← quem pode acessar a casa
houses/{houseId}/residents/{id} name, colorHex, weeklyPoints, uid?   (uid vazio = moradora sem conta)
houses/{houseId}/chores/{id}    title, effortPoints, isOutdoor, assignedResidentId?, isCompleted, aiJustification?
houses/{houseId}/weeks/{id}     prize, startedAt, closedAt?, outcome?, winnerNames?, payerNames?, leaderPoints?, gapPoints?, message?, isPaid
houses/{houseId}/history/{id}   choreTitle, residentName, pointsEarned, completedAt
```

- IDs viram `String` (IDs do Firestore). As entidades atuais viram data classes simples, sem anotações do Room.
- **Concluir/reabrir tarefa** = escrita em lote (`WriteBatch`) com `FieldValue.increment` nos pontos: funciona offline e não perde pontos com duas pessoas ao mesmo tempo.
- **Fechar a semana** = transação (precisa de internet; offline mostra "Conecte-se para fechar a semana"). Evita que os dois celulares fechem a mesma semana.

### Regras de segurança

- `isMember(h)` = existe `houses/h/members/{request.auth.uid}`.
- Membros leem e escrevem tudo dentro da casa; ninguém lista casas.
- **Entrar na casa:** a pessoa cria `houses/h/members/{seu uid}` contendo o `code`; a regra só permite se `code == get(houses/h).inviteCode`. Assim só entra quem sabe o código.
- `inviteCodes/{code}`: `get` para qualquer pessoa logada, sem `list`.
- `users/{uid}`: só o próprio dono.
- Regras ficam em `firestore.rules` no repositório, com `firebase.json`, e são publicadas pelo CLI.

### Fluxos de conta

- **Cadastro:** nome, e-mail e senha → depois, uma tela "Sua casa" com duas opções: **Criar casa** (nome da casa; já cria a moradora ligada à conta, a semana aberta e o código de convite) ou **Entrar com código**.
- **Entrar com código:** digita o código → o app mostra as moradoras da casa que ainda não têm conta ("Sou a Paloma") e a opção "Sou nova aqui". Escolher liga a conta àquela moradora; "nova" cria uma moradora com cor livre.
- **Login com Google:** Credential Manager + `GoogleAuthProvider`. Conta nova cai na mesma tela "Sua casa".
- **Recuperar senha:** `sendPasswordResetEmail` (o aviso "chega na próxima fase" sai).
- **Convidar:** na aba Casa, botão "Convidar para a casa" mostra o código, com copiar e compartilhar (Intent de compartilhamento do Android).
- **Sair** e **Excluir conta** (na aba Casa). Excluir apaga `users/{uid}`, o `members/{uid}`, desliga o `uid` da moradora e apaga a conta do Auth. Se for a última pessoa da casa, apaga a casa.
- O nome no cabeçalho e o filtro "Minhas" passam a usar a moradora ligada ao `uid`, não a comparação por nome.

### IA

- `GeminiJudge` troca Retrofit + chave por `Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(...)` com `responseMimeType = "application/json"` e `responseSchema` (`Schema.obj`), mantendo os mesmos prompts e o mesmo formato de resposta.
- **App Check:** Play Integrity no build de release; provedor de debug no build de debug (o token de debug é registrado no console uma vez).
- `FallbackJudge` continua: se o AI Logic falhar (sem internet, App Check recusou, cota), usa as regras locais e a tela já mostra "o Gemini não respondeu agora".
- "Gemini configurado" passa a significar "Firebase configurado e AI Logic disponível". `GEMINI_API_KEY`, `GeminiApi.kt` e a parte da chave no `BuildConfig` saem.
- O clima (Open-Meteo) não muda.

### Passos no console que só a Jenniffer pode fazer

O CLI cria o projeto, registra o app Android, cria o Firestore e publica as regras. Ficam com ela (eu guio com o passo a passo):

1. Ativar **Authentication** → provedores E-mail/senha e Google.
2. Ativar **Firebase AI Logic** (Gemini Developer API).
3. Ativar **App Check** com Play Integrity e registrar o token de debug do celular dela.
4. Cadastrar a impressão digital **SHA-1/SHA-256** da chave de debug (eu gero o valor) e, mais tarde, a da chave de release da Play Store.
5. Ligar a exigência (enforcement) do App Check para o AI Logic depois de testar.

### Testes

- Unitários: `WeekReferee` (já existe), mapeamento Firestore ↔ modelos, validação do código de convite, regra de quem pode entrar.
- Regras do Firestore com o emulador do Firebase (`@firebase/rules-unit-testing`) se o emulador rodar no Mac; senão, testes manuais documentados.
- No celular: criar conta, criar casa, convidar, entrar com o código numa segunda conta (no mesmo celular, saindo e entrando, já que só há um aparelho), concluir tarefa offline e ver sincronizar, pedir sugestão à IA via AI Logic, excluir conta.

## Decisões que deixei para quem constrói (minhas, marcadas)

- Formato do código: `PRL-` + 4 caracteres sem ambiguidade (sem 0/O, 1/I), gerado no app, com nova tentativa se já existir.
- Cor da moradora nova: a primeira cor da paleta ainda não usada na casa.
- Tela "Sua casa" segue o visual do cadastro (mesmos componentes).
- Seed de demonstração sai do app; a casa nova começa com algumas tarefas sugeridas (as 8 de hoje), que dá para apagar.
- Room, `SeedData`, `AccountRepository` atual e a dependência do Retrofit para o Gemini são removidos (Retrofit continua para o Open-Meteo).
