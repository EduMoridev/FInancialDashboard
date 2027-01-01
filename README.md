# Financial Dashboard

> Nome provisório do projeto. Especificação v1.0 — 2026-12-03. Estado: identidade (F02), ledger (F03), contas (F04) e categorias (F05) implementados; transações (F06) em andamento.

Sistema privado de gestão financeira pessoal, web e PWA online, com Next.js e Java/Spring Boot. O produto reúne contas, receitas, despesas, cartões, planejamento, dívidas, investimentos patrimoniais, projeções, relatórios e alertas. A arquitetura é preparada para múltiplos proprietários no futuro, sem cadastro público nesta versão.

## Comece aqui

1. [AGENTS.md](AGENTS.md) — instruções obrigatórias de implementação.
2. [Registro das decisões](docs/product/DECISION_REGISTER.md) — respostas originais e decisões delegadas.
3. [PRD](docs/product/PRD.md) e [catálogo](docs/product/FEATURES.md).
4. [Regras financeiras](docs/business/BUSINESS_RULES.md).
5. [Arquitetura](docs/architecture/ARCHITECTURE.md), [stack](docs/architecture/TECH_STACK.md), [ADRs](docs/architecture/adr/README.md).
6. [Banco](docs/database/DATABASE.md), [dicionário](docs/database/DATA_DICTIONARY.md), [API](docs/api/API_SPECIFICATION.md).
7. [Interface](docs/design/DESIGN_SYSTEM.md) e [fluxos](docs/design/USER_FLOWS.md).
8. [Segurança](SECURITY.md), [infraestrutura](docs/infrastructure/INFRASTRUCTURE.md), [backup](docs/infrastructure/BACKUP_AND_RECOVERY.md).
9. [Contribuição](CONTRIBUTING.md), [testes](docs/testing/TESTING.md), [aceitação](docs/testing/ACCEPTANCE_CRITERIA.md).
10. [Roadmap](docs/roadmap/ROADMAP.md), [backlog](docs/roadmap/BACKLOG.md), [pendências](docs/product/OPEN_ITEMS.md).
11. [Prompt mestre](MASTER_PROMPT.md) e [diagramas](docs/architecture/diagrams/README.md).

## Ambiente pretendido

Java 25 Temurin, Maven Wrapper, Node 24 LTS, pnpm, Docker, PostgreSQL 18. Iniciar PostgreSQL com `docker compose up -d postgres`, backend com `./mvnw spring-boot:run -Dspring-boot.run.profiles=local` em `apps/api` e frontend com `pnpm install` e `pnpm dev` em `apps/web` (Windows: `mvnw.cmd`). Se a porta 5432 estiver ocupada, definir `FINANCE_PG_PORT` para o compose e a mesma porta em `SPRING_DATASOURCE_URL` para o backend. O perfil `local` cria uma conta fictícia (`apps/api/src/main/resources/application-local.yml`); fora dele, `APP_ALLOWED_EMAIL` é obrigatória e `APP_INITIAL_PASSWORD` é exigida na primeira inicialização. Senha esquecida: usar "Esqueci minha senha" no login (no perfil `local`, o link aparece no log da API) ou definir `APP_INITIAL_PASSWORD`, reiniciar e removê-la em seguida.

Testes E2E: em `apps/api`, `./mvnw package -DskipTests`; em `apps/web`, `pnpm build` e `pnpm e2e`. Exigem Docker, Google Chrome e as portas 3000, 8080 e 5434 livres. Usam um banco próprio em memória, removido com `docker compose -f e2e/compose.yml down`.

## Estrutura de destino

```text
apps/web/                 # Next.js
apps/api/                 # Spring Boot
contracts/openapi/        # contrato gerado e versionado
docs/                     # documentação deste pacote
infrastructure/           # deploy e backup
scripts/                  # automações
bruno/                    # coleção REST
.github/                  # CI e templates
```

Extraia o ZIP na raiz do repositório. Faça revisão de conflitos antes de sobrescrever documentação existente. Não copie segredos ou dados financeiros reais para Git. Licença ainda não definida; repositório público desde o desenvolvimento (ver registro de decisões).
