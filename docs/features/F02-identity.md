# F02 — Identidade

Milestone v0.1.0 · depende de F01 · autoridade: [DECISION_REGISTER](../product/DECISION_REGISTER.md), [SECURITY](../../SECURITY.md), [ADR-006](../architecture/adr/ADR-006-session-authentication.md).

## Objetivo

Como proprietário, quero entrar com e-mail e senha ou Google em um sistema sem cadastro público, para que só eu acesse meus dados.

## Fatias

| Fatia | Entrega | Depende de |
|---|---|---|
| **1. Login** | conta do proprietário, login e logout por e-mail/senha, sessão JDBC, CSRF, limite de tentativas, contrato OpenAPI, proxy e tela neutra | — |
| 2. Sessões | listar e revogar sessões, máximo absoluto de 24h, inatividade configurável, `traceId` nos erros, E2E Playwright | 1 |
| 3. Google | OIDC com state/nonce, vínculo seguro (`auth_identities`) | 1 e credenciais OAuth criadas pelo proprietário |
| 4. Recuperação | token de uso único em 15 min (`password_reset_tokens`), envio de e-mail | 1 e P-11 (viabilidade do Gmail) |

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

## Fatia 2 — requisitos já definidos

- A lista de sessões devolve identificadores derivados, nunca o id real, que dá acesso à sessão.
- Revogar sessão de outro usuário responde 404. O teste com dois usuários fictícios é a evidência de "propriedade validada".
- O máximo de 24h conta a partir do login e exige verificação própria: o Spring Session só expira por inatividade.

## API

| Método e caminho | Sucesso | Erros |
|---|---|---|
| GET /api/v1/auth/csrf | 204 e cookie `XSRF-TOKEN` | — |
| POST /api/v1/auth/login | 204 e cookie de sessão | 400, 401 `INVALID_CREDENTIALS`, 403, 429 com `Retry-After` |
| POST /api/v1/auth/logout | 204 | 401, 403 |
| GET /api/v1/auth/me | 200 `{id, email}` | 401 `UNAUTHENTICATED` |

Mutações enviam o valor do cookie `XSRF-TOKEN` no cabeçalho `X-XSRF-TOKEN`. Erros seguem Problem Details com `code`. O contrato gerado fica em `contracts/openapi/finance-api.json`.

## Dados

- `users`: id, email único normalizado, password_hash, created_at, updated_at, version. `name`, `status` e `email_verified_at` do dicionário entram com a fatia que os usar.
- `login_attempts`: chave (e-mail e origem), contagem e início da janela. Não estava no dicionário; atende a "persistir limites críticos" do SECURITY. Linhas vencidas são apagadas na próxima tentativa.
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

Scenario: Mutação sem CSRF
 When envio o login sem o token
 Then recebo 403
```

## Pendências

- **Resolver antes do primeiro deploy:** atrás da Vercel, a API tende a ver o mesmo IP para todos os visitantes. Quem souber o e-mail do proprietário poderia mantê-lo bloqueado com cinco erros a cada 15 minutos. Definir como obter a origem real (P-12).
- Muitos logins simultâneos com e-mails diferentes ocupam as 20 threads à espera do cálculo de senha e atrasam os demais pedidos. Tratar em F31.
- CSP completa de scripts fica para F31; nesta fatia o frontend já proíbe ser embutido em outra página.
- Identidade visual (P-01): a tela de login é neutra.
