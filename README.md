# Financial Dashboard

> Nome provisório do projeto. Especificação v1.0 — 2026-12-03. Estado: identidade (F02) e ledger (F03) implementados; contas (F04) em andamento.

Sistema privado de gestão financeira pessoal, web e PWA online, com Next.js e Java/Spring Boot. O produto reúne contas, receitas, despesas, cartões, planejamento, dívidas, investimentos patrimoniais, projeções, relatórios e alertas. A arquitetura é preparada para múltiplos proprietários no futuro, sem cadastro público nesta versão.

## Comece aqui

1. [AGENTS.md](AGENTS.md) — instruções obrigatórias de implementação.
2. [Segurança](SECURITY.md) — política de segurança e privacidade.
3. [Contribuição](CONTRIBUTING.md) — fluxo de trabalho e critérios de pronto.
4. [Prompt mestre](MASTER_PROMPT.md) — texto inicial para agentes de programação.
5. [Histórico de mudanças](CHANGELOG.md).

A documentação detalhada (requisitos, regras financeiras, arquitetura, banco e design) fica em `docs/`, só no computador do proprietário.

## Ambiente pretendido

Java 25 Temurin, Maven Wrapper, Node 24 LTS, pnpm, Docker, PostgreSQL 18. Iniciar PostgreSQL com `docker compose up -d postgres`, backend com `./mvnw spring-boot:run -Dspring-boot.run.profiles=local` em `apps/api` e frontend com `pnpm install` e `pnpm dev` em `apps/web` (Windows: `mvnw.cmd`). Se a porta 5432 estiver ocupada, definir `FINANCE_PG_PORT` para o compose e a mesma porta em `SPRING_DATASOURCE_URL` para o backend. O perfil `local` cria uma conta fictícia (`apps/api/src/main/resources/application-local.yml`); fora dele, `APP_ALLOWED_EMAIL` é obrigatória e `APP_INITIAL_PASSWORD` é exigida na primeira inicialização. Senha esquecida: usar "Esqueci minha senha" no login (no perfil `local`, o link aparece no log da API) ou definir `APP_INITIAL_PASSWORD`, reiniciar e removê-la em seguida.

Testes E2E: em `apps/api`, `./mvnw package -DskipTests`; em `apps/web`, `pnpm build` e `pnpm e2e`. Exigem Docker, Google Chrome e as portas 3000, 8080 e 5434 livres. Usam um banco próprio em memória, removido com `docker compose -f e2e/compose.yml down`.

## Estrutura de destino

```text
apps/web/                 # Next.js
apps/api/                 # Spring Boot
contracts/openapi/        # contrato gerado e versionado
docs/                     # documentação local, fora do Git
infrastructure/           # deploy e backup
scripts/                  # automações
bruno/                    # coleção REST
.github/                  # CI e templates
```

Extraia o ZIP na raiz do repositório. Faça revisão de conflitos antes de sobrescrever documentação existente. Não copie segredos ou dados financeiros reais para Git. Licença ainda não definida; repositório público desde o desenvolvimento.
