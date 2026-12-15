---
title: Política de privacidade
subtitle: Como o Parlee usa os seus dados
updated: 15 de dezembro de 2026
---

O Parlee é um app Android de código aberto para dividir as tarefas da casa por pontos. Esta política explica quais dados o app usa, para quê, com quem eles são compartilhados e como você pode pedir a exclusão.

O responsável pelo app (controlador, nos termos da Lei Geral de Proteção de Dados, LGPD) é **Jenniffer Martins**, desenvolvedora do Parlee. Contato: **jennifferdeveloper@gmail.com**.

## 1. Dados que o app usa

### Conta

- **Nome e e-mail**, informados no cadastro ou vindos da sua conta Google quando você entra com o Google.
- **Senha**, se você criar conta com e-mail. Ela é guardada pelo Firebase Authentication, e o Parlee nunca tem acesso a ela.
- Um **identificador interno** da conta, criado pelo Firebase.

### Casa

- **Nome da casa** e **código de convite**.
- **Moradoras**: nome e cor do avatar de cada pessoa cadastrada na casa.
- **Tarefas**: título, esforço em pontos, se é externa, responsável, se foi concluída, quando e por quem.
- **Placar e semanas**: pontos da semana, prêmio combinado, resultado de cada semana e um histórico de quem fez qual tarefa.

Quem participa da mesma casa vê esses dados da casa. Seu e-mail não aparece para as outras pessoas da casa.

### Dados do aparelho

- **Preferência de tema** (claro ou escuro), guardada só no seu celular.
- **Cópia local dos dados da casa**, para o app funcionar sem internet.
- **Verificação de integridade do app** (Firebase App Check com Play Integrity): o Google confere se o app é o original, baixado da Play Store. Isso não envia seus dados pessoais para o Parlee.

### O que o app não usa

O Parlee **não** usa sua localização, contatos, fotos, microfone ou câmera. Ele **não** tem anúncios, **não** usa ferramentas de análise de uso e **não** vende dados.

## 2. Para que os dados são usados

- **Criar sua conta e manter você logada.** Dados: nome, e-mail e senha. Base legal: execução do serviço que você pediu (LGPD, art. 7º, V).
- **Compartilhar a casa entre os celulares.** Dados: os dados da casa. Base legal: execução do serviço (art. 7º, V).
- **Sugerir a divisão de tarefas com IA.** Dados: nomes, tarefas, pontos, histórico recente e clima. Base legal: execução do serviço (art. 7º, V).
- **Proteger o app contra cópias e abuso.** Dados: a verificação de integridade. Base legal: legítimo interesse (art. 7º, IX).

## 3. Com quem os dados são compartilhados

Os dados ficam nos serviços do **Google** que o app usa para funcionar:

- **Firebase Authentication**, para a conta.
- **Cloud Firestore**, para os dados da casa. O banco fica em São Paulo (região `southamerica-east1`).
- **Firebase AI Logic com a Gemini API**, para as sugestões da IA. Quando você pede uma sugestão, o app envia os nomes das moradoras, as tarefas pendentes, os pontos da semana, o histórico recente e o clima do dia. Esses dados podem ser processados fora do Brasil. Dependendo do plano do projeto no Google, os termos da Gemini API permitem que o Google use esse conteúdo para melhorar os próprios serviços. Por isso, evite colocar dados sensíveis nos nomes das tarefas e das moradoras.
- **Firebase App Check e Play Integrity**, para a verificação do app.

O clima vem do **Open-Meteo**. O app pede a previsão de uma cidade fixa, sem enviar dados seus nem a localização do celular.

O Parlee não compartilha seus dados com mais ninguém, a não ser por obrigação legal.

As políticas do Google estão em [policies.google.com/privacy](https://policies.google.com/privacy) e em [firebase.google.com/support/privacy](https://firebase.google.com/support/privacy).

## 4. Por quanto tempo os dados ficam guardados

- Os dados da conta ficam guardados enquanto a conta existir.
- Os dados da casa ficam guardados enquanto houver alguém na casa.
- Quando você exclui a conta, o perfil, o vínculo com a casa e a conta de login são apagados na hora. Os backups e registros do Google seguem os prazos do próprio Google.

## 5. Como excluir a conta e os dados

Você pode excluir a conta **dentro do app**: aba **Casa** → **Excluir conta**. Se não tiver mais o app, peça a exclusão pela [página de exclusão de conta](excluir-conta.md).

Ao excluir a conta:

- são apagados o seu perfil (nome e e-mail), o seu vínculo com a casa e a sua conta de login;
- se você era a última pessoa da casa, a casa inteira é apagada, com tarefas, semanas, histórico e código de convite;
- se ainda há outras pessoas na casa, o seu nome continua no placar e no histórico da casa, porque eles fazem parte do registro compartilhado. Se quiser que o seu nome saia também, peça para quem continua na casa excluir a sua moradora, ou escreva para o contato acima.

## 6. Seus direitos

Pela LGPD, você pode pedir a confirmação de que tratamos seus dados, o acesso a eles, a correção, a exclusão, a portabilidade e informações sobre o compartilhamento. Você também pode revogar o consentimento quando ele for a base do tratamento. Para isso, escreva para **jennifferdeveloper@gmail.com**. A resposta vem em até 15 dias. Você também pode reclamar com a Autoridade Nacional de Proteção de Dados (ANPD).

Boa parte disso você já faz pelo próprio app: editar o seu nome, as moradoras e as tarefas, sair da casa e excluir a conta.

## 7. Crianças

O Parlee não é feito para menores de 13 anos e não coleta dados de crianças de propósito. Se uma criança aparecer como moradora, use só o primeiro nome ou um apelido.

## 8. Segurança

Os dados viajam criptografados (HTTPS). As regras do banco só deixam quem é da casa ler e alterar os dados dela. O app não guarda nenhuma chave secreta. Nenhum sistema é 100% seguro: se descobrirmos um incidente que afete você, avisaremos conforme a LGPD.

## 9. Mudanças nesta política

Quando esta política mudar, a data no topo será atualizada. Se a mudança for importante, avisaremos na página do app na Play Store.

## 10. Código aberto

O código do Parlee é público em [github.com/jenniffermartinsf/parlee-app](https://github.com/jenniffermartinsf/parlee-app). Qualquer pessoa pode conferir o que o app faz com os dados.
