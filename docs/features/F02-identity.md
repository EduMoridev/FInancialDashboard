# F02 — Identidade

Milestone v0.1.0 · depende de F01 · autoridade: [DECISION_REGISTER](../product/DECISION_REGISTER.md), [SECURITY](../../SECURITY.md), [ADR-006](../architecture/adr/ADR-006-session-authentication.md).

## Objetivo

Como proprietário, quero entrar com e-mail e senha ou Google em um sistema sem cadastro público, para que só eu acesse meus dados.

## Fatias

| Fatia | Entrega | Depende de |
|---|---|---|
| 1. Login (entregue) | conta do proprietário, login e logout por e-mail/senha, sessão JDBC, CSRF, limite de tentativas, contrato OpenAPI, proxy e tela neutra | — |
| 2. Sessões (entregue) | listar e revogar sessões, máximo absoluto de 24h, inatividade configurável, `traceId` nos erros, E2E Playwright | 1 |
| 3. Google (entregue; falta validar com credenciais reais) | OIDC com state/nonce, vínculo seguro (`auth_identities`) | 1 e credenciais OAuth criadas pelo proprietário |
| 4. Recuperação (entregue; falta validar com credenciais reais) | token de uso único em 15 min (`password_reset_tokens`), envio de e-mail | 1 e P-11 (viabilidade do Gmail) |

F02 só é concluída com as quatro. Cada fatia é uma branch e um PR.

## Fatia 1 — regras

1. Não existe endpoint de cadastro. A única conta permitida é a de `APP_ALLOWED_EMAIL`.
2. `APP_INITIAL_PASSWORD` (12 a 128 caracteres) cria essa conta na primeira inicialização e, se presente nas seguintes, redefine a senha. A redefinição encerra as sessões abertas; se a senha for a mesma, nada muda. O log avisa para remover a variável, porque enquanto existir ela prevalece a cada reinício. Senha fora do tamanho, ou conta inexistente sem senha, impede a inicialização. Aprovado pelo proprietário em 2026-12-31; é o procedimento administrativo de recuperação exigido pelo SECURITY.
3. Trocar `APP_ALLOWED_EMAIL` impede novos logins da conta anterior.
4. E-mail é comparado sem diferenciar maiúsculas e sem espaços nas pontas.
5. Senha com Argon2id: 19 MiB, 2 iterações, paralelismo 1. No máximo dois cálculos simultâneos: 20 threads calculando juntas usariam cerca de 380 MiB e derrubariam o processo no limite de 512 MB. Medido em 2026-12-31: 60 logins simultâneos com heap de 256 MB, sem falta de memória, em 1,4 s.
6. Senha errada, e-mail inexistente e conta fora da allowlist produzem a mesma resposta.
7. Cinco tentativas por e-mail e origem a cada 15 minutos, persistidas; a sexta recebe 429 antes de calcular a senha. Um login correto zera a contagem. A janela conta da primeira tentativa, então insistir não prolonga o bloqueio.
8. O login descarta qualquer sessão anterior do navegador e cria outra, com novo token CSRF. O logout invalida a sessão no servidor.
9. A sessão expira após 30 minutos sem uso.
10. Cookie `__Host-session`: HttpOnly, Secure, SameSite=Lax, Path=/. O perfil `local` usa `session` sem Secure, só para HTTP em localhost.

## Fatia 2 — regras

1. A lista mostra as sessões abertas do usuário, com início, último uso, navegador e qual é a atual. Cada uma é identificada pelo hash SHA-256 do id real, que nunca sai da API porque dá acesso à sessão.
2. Encerrar uma sessão exige login há no máximo 10 minutos; depois disso a API responde 403 `REAUTHENTICATION_REQUIRED` e a tela pede a senha. Confirmar a senha é um novo login, que cria outra sessão.
3. Encerrar sessão inexistente ou de outro usuário responde o mesmo 404.
4. Toda sessão termina 24 horas depois do login, mesmo em uso. A verificação é própria, porque o Spring Session só expira por inatividade.
5. O tempo de inatividade vai de 5 a 240 minutos, com padrão de 30. A mudança vale para as sessões abertas e para as próximas.
6. Quando o tempo termina, a página é recarregada e leva ao login, sem deixar dados na tela. A contagem é única para todas as abas do navegador.
7. Toda resposta de erro traz `traceId`, que também aparece nas linhas de log da requisição.

**Suposições a confirmar pelo proprietário:** os 10 minutos da regra 2 e os limites de 5 e 240 minutos da regra 5. Os documentos pedem "reautenticação recente" e inatividade "configurável", sem valores.

## Fatia 3 — regras

1. O login com Google só existe com o perfil `google` ativo e as três variáveis abaixo. Sem ele, a tela não mostra o botão.
2. Nenhuma conta Google entra sem vínculo prévio, nem com o e-mail do proprietário: o SECURITY exige prova de identidade para vincular.
3. O vínculo é feito em Configurações, depois de confirmar a senha. A API só aceita com login há no máximo 10 minutos, e-mail verificado pelo Google e igual a `APP_ALLOWED_EMAIL`.
4. A conta é reconhecida pelo `sub`, que não muda se o e-mail mudar. Há uma conta Google por usuário; vincular de novo troca a anterior.
5. State, nonce, assinatura, emissor, destinatário e validade são verificados pelo Spring Security. O e-mail vem do `id_token` assinado, sem outra chamada ao Google. O endereço de retorno é fixo e não depende do cabeçalho Host.
6. O login com Google cria uma sessão igual à do login com senha, em nome do id do usuário. Tokens e dados do Google não são gravados na sessão.
7. Toda recusa volta para a tela com a mesma mensagem; o motivo fica só no log.
8. A troca do código e o envio pelo Gmail esperam o Google por no máximo 15 segundos. Sem esse limite, 20 logins presos ocupariam todas as threads da API. A busca das chaves públicas usa o limite do Spring Security: 30 segundos para conectar e 30 para ler.

### Ativar

1. No [Google Cloud Console](https://console.cloud.google.com/apis/credentials), criar um ID do cliente OAuth do tipo aplicativo da Web, com o URI de redirecionamento `<endereço do frontend>/login/oauth2/code/google` (local: `http://localhost:3000/login/oauth2/code/google`).
2. Definir `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` e `APP_PUBLIC_URL` no ambiente da API.
3. Incluir `google` em `SPRING_PROFILES_ACTIVE` (local: `local,google`).

## Fatia 4 — regras

1. A recuperação só existe com um meio de enviar e-mail: o perfil `gmail` em produção ou o simulado do perfil `local`, que escreve a mensagem no log. Sem nenhum dos dois, a tela não mostra a opção.
2. O pedido recebe sempre a mesma resposta, sem revelar se a conta existe. O envio ocorre em segundo plano, para que o tempo de resposta também não revele.
3. O link vale 15 minutos e uma única vez. Pedir outro invalida o anterior. O banco guarda só o hash do token.
4. O token vai no fragmento do endereço (`#`), que o navegador não envia ao servidor nem deixa em logs de acesso.
5. São no máximo cinco pedidos por e-mail a cada 15 minutos, sem considerar a origem, para que trocar de IP não permita encher a caixa de entrada do proprietário.
6. Trocar a senha encerra todas as sessões e libera o bloqueio por tentativas erradas. Uma senha fora do tamanho é recusada sem gastar o link.
7. Falha no envio fica no log com o motivo dado pelo Google. A alternativa continua sendo `APP_INITIAL_PASSWORD` (fatia 1, regra 2).

### Por que a API do Gmail e não SMTP

O plano gratuito do Render [bloqueia as portas 25, 465 e 587](https://render.com/docs/outbound-connections) (consultado em 2026-12-31). O registro de decisões prevê a API HTTPS do Gmail nesse caso.

### Ativar

1. No mesmo projeto do Google Cloud da fatia 3, ativar a Gmail API e adicionar o escopo `https://www.googleapis.com/auth/gmail.send`, que só permite enviar.
2. Em Google Auth Platform → Audience, publicar o app como **In production**. Em **Testing**, o token [expira em 7 dias](https://developers.google.com/identity/protocols/oauth2#expiration).
3. Obter o refresh token no [OAuth Playground](https://developers.google.com/oauthplayground): na engrenagem, marcar "Use your own OAuth credentials"; autorizar só o escopo acima. O cliente OAuth precisa aceitar o redirecionamento `https://developers.google.com/oauthplayground`, que pode ser removido depois.
4. Definir `GMAIL_REFRESH_TOKEN`, além de `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` e `APP_PUBLIC_URL`, e incluir `gmail` em `SPRING_PROFILES_ACTIVE`.

O token também deixa de valer se a senha da conta Google mudar ou se ficar seis meses sem uso.

## API

| Método e caminho | Sucesso | Erros |
|---|---|---|
| GET /api/v1/auth/csrf | 204 e cookie `XSRF-TOKEN` | — |
| POST /api/v1/auth/login | 204 e cookie de sessão | 400, 401 `INVALID_CREDENTIALS`, 403, 429 com `Retry-After` |
| POST /api/v1/auth/logout | 204 | 401, 403 |
| GET /api/v1/auth/me | 200 `{id, email}` | 401 `UNAUTHENTICATED` |
| GET /api/v1/auth/sessions | 200, da mais recente para a mais antiga | 401 |
| DELETE /api/v1/auth/sessions/{id} | 204 | 401, 403 `REAUTHENTICATION_REQUIRED`, 404 |
| GET /api/v1/auth/google | 200 `{enabled, linked}`, público | — |
| GET /oauth2/authorization/google | 302 para o Google | 401 sem o perfil `google` |
| GET /login/oauth2/code/google | 302 para `/` ou `/settings?google=linked` | 302 com `?google=failed` |
| GET /api/v1/auth/forgot-password | 200 `{enabled}`, público | — |
| POST /api/v1/auth/forgot-password | 204 | 400, 403, 404 sem envio configurado, 429 com `Retry-After` |
| POST /api/v1/auth/reset-password | 204 | 400 (`INVALID_RESET_TOKEN` para o link), 403 |
| GET /api/v1/settings | 200 `{idleMinutes}` | 401 |
| PATCH /api/v1/settings | 200 `{idleMinutes}` | 400, 401, 403 |

Mutações enviam o valor do cookie `XSRF-TOKEN` no cabeçalho `X-XSRF-TOKEN`. Erros seguem Problem Details com `code`. O contrato gerado fica em `contracts/openapi/finance-api.json`.

## Dados

- `users`: id, email único normalizado, password_hash, created_at, updated_at, version. `name`, `status` e `email_verified_at` do dicionário entram com a fatia que os usar.
- `login_attempts`: chave (e-mail e origem), contagem e início da janela. Não estava no dicionário; atende a "persistir limites críticos" do SECURITY. Linhas vencidas são apagadas na próxima tentativa.
- `user_settings`: por ora só `idle_minutes`. Os demais campos do dicionário entram com a feature que os usar.
- `auth_identities`: conta Google vinculada (`sub` e e-mail verificado).
- `password_reset_tokens`: no máximo um por usuário, apagado ao ser usado.
- `spring_session` e `spring_session_attributes`: schema oficial.

## Cenários

```gherkin
Scenario: Login válido
 Given a conta autorizada existe
 When envio e-mail e senha corretos
 Then recebo 204 e um cookie de sessão novo
 And GET /auth/me devolve meu e-mail, sem a senha

Scenario: Credencial recusada sem revelar o motivo
 When envio senha errada, e-mail inexistente ou conta fora da allowlist
 Then recebo a mesma resposta 401 nos três casos

Scenario: Senha esquecida
 Given a conta existe e há uma sessão aberta
 When a aplicação inicia com outra senha em APP_INITIAL_PASSWORD
 Then só a nova senha entra
 And a sessão anterior recebe 401

Scenario: Força bruta
 Given cinco tentativas erradas da mesma origem
 When envio a senha correta
 Then recebo 429 com Retry-After
 And outra origem continua podendo entrar
 And após 15 minutos a origem bloqueada pode tentar de novo

Scenario: Logout revoga a sessão
 Given uma sessão ativa
 When faço logout
 Then o cookie antigo recebe 401

Scenario: Encerrar outra sessão
 Given duas sessões abertas e login recente na atual
 When encerro a outra
 Then ela recebe 401 e a atual continua

Scenario: Sessão de outro usuário
 When tento encerrar a sessão de outro usuário
 Then recebo 404 e ela continua aberta

Scenario: Limite de 24 horas
 Given um login feito há 24 horas e a sessão em uso
 When faço qualquer requisição
 Then recebo 401

Scenario: Inatividade
 Given o tempo de inatividade em 5 minutos
 When passo 5 minutos sem usar nenhuma aba
 Then a tela volta para o login

Scenario: Conta Google sem vínculo
 When entro com o Google usando o e-mail do proprietário
 Then volto ao login sem sessão

Scenario: Vincular e entrar
 Given confirmei a senha há menos de 10 minutos
 When vinculo a conta Google do meu e-mail
 Then o próximo login com ela abre uma sessão nova

Scenario: Google fora do ar
 Given a conta Google está vinculada
 When o Google recusa a troca do código, falha ou não responde a tempo
 Then volto à tela com a mensagem de falha
 And nenhuma sessão é aberta e a que estava aberta continua

Scenario: Recuperar a senha
 Given pedi o link e o recebi por e-mail
 When defino uma nova senha em até 15 minutos
 Then só a nova senha entra
 And as sessões abertas recebem 401
 And o mesmo link não funciona de novo

Scenario: E-mail desconhecido
 When peço o link com um e-mail sem conta
 Then recebo a mesma resposta e nenhum e-mail é enviado

Scenario: Mutação sem CSRF
 When envio o login sem o token
 Then recebo 403
```

## Pendências

- **Resolver antes do primeiro deploy:** atrás da Vercel, a API tende a ver o mesmo IP para todos os visitantes. Quem souber o e-mail do proprietário poderia mantê-lo bloqueado com cinco erros a cada 15 minutos. Definir como obter a origem real (P-12).
- Tratar junto com o item anterior: quem souber o e-mail do proprietário também pode gastar os cinco pedidos de recuperação a cada 15 minutos, e cada pedido invalida o link anterior. O último link enviado continua valendo, e `APP_INITIAL_PASSWORD` é a saída.
- `user_settings` usa `user_id` como chave, sem `id`, `created_at` e `version` da convenção de DATABASE.md. Confirmar antes de V002 chegar a um banco com dados reais.
- Muitos logins simultâneos com e-mails diferentes ocupam as 20 threads à espera do cálculo de senha e atrasam os demais pedidos. Tratar em F31.
- A tela só renova a sessão no servidor quando faz uma requisição. Tratar quando houver formulários longos (F06), para não perder o que foi digitado.
- CSP completa de scripts fica para F31; nesta fatia o frontend já proíbe ser embutido em outra página.
- **Falta validar com o Google real**, com credenciais criadas pelo proprietário. Os testes usam um provedor falso que assina os tokens. Em 2026-12-31, os endereços usados responderam a credenciais fictícias com `invalid_client`, no formato que os testes simulam.
- **Falta validar o envio com o Gmail real** (P-11), com as credenciais do proprietário. Os testes simulam a API do Google.
- Não há botão para desvincular; por ora só é possível trocar a conta.
- Identidade visual (P-01): o login usa o tema escuro do protótipo; falta o tema claro.
