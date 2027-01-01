# ADR-006 — Sessão JDBC e OIDC

**Status:** aprovado em planejamento; validação prática pendente quando aplicável.

## Contexto
Projeto pessoal, portfólio, custo reduzido e integridade financeira; requisitos no DECISION_REGISTER.

## Alternativas consideradas
JWT localStorage, Auth.js/Clerk.

## Decisão
Spring Security, sessão JDBC, Argon2id, Google allowlist, proxy same-origin.

## Consequências
Revogação simples; testar CSRF/callback/cookies.

## Revisão
Alterações materiais exigem novo ADR com justificativa, testes e aprovação do proprietário. Não reescrever histórico da decisão.
