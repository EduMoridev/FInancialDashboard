# Guia de desenvolvimento

Kanban: Backlog → Ready → In Progress → Review → Testing → Done. WIP máximo 2, ideal 1 slice. GitHub Projects e Issues: Epic → Feature → Story → Tasks; labels type, area, domain, priority, blocked/needs-review/technical-debt. MoSCoW para sequência, não remoção de requisito aprovado. Sem Scrum completo.

## Git

Trunk-Based Development, main estável, branches curtas `feat/042-account-management`, `fix/`, `refactor/`, `docs/`, `test/`, `chore/`, `perf/`, `ci/`, `hotfix/`. `git switch main; git pull --ff-only origin main; git switch -c feat/<issue>-<name>`. PR, revisão própria, checks, Rebase and merge e excluir branch; vários commits pequenos por PR, um por mudança lógica, cada um compilando sozinho; sem force push/direct commits. Proteções conforme plano GitHub; se indisponíveis, convenção + CI. Nunca executar Git destrutivo sem autorização. Conventional Commits inglês `feat(accounts): implement opening balance`, `fix(ledger): prevent duplicate postings`, `feat(api)!: change contract` + BREAKING CHANGE. Commitlint. SemVer 0.x marcos, 1.0 estável, CHANGELOG e Release Please. Deploy apenas autorizado.

## Vertical Slice

Especificar regras e BDD → migração → domínio/teste TDD para cálculos → caso de uso transacional → REST/OpenAPI → tipos TS → UI responsiva → integração/E2E → documentação → PR. Não criar abstrações/tabelas antecipadas sem caso de uso. DDD/Clean Architecture pragmáticos. Código inglês; UI e documentação funcional PT-BR. Java PascalCase/camelCase/UPPER_SNAKE_CASE, construtor injection, DTOs `CreateAccountRequest`, `AccountResponse`, use cases e testes `*Test`, `*IT`. TS strict, componentes PascalCase, arquivos kebab-case, hooks useCamelCase, `*.test.ts`, E2E `*.spec.ts`; evitar any e suppressions. Formatação ESLint/Prettier, Spotless/Checkstyle/SpotBugs sem regras conflitantes. Comentários explicam decisões. ADR para mudanças relevantes.

## Definition of Ready

Objetivo, regras, critérios verificáveis, dependências, contrato preliminar, impacto DB, comportamento visual, extremos, escopo e estratégia de testes. Bloquear se dependência não resolvida.

## Definition of Done

- [ ] Regras e critérios cumpridos; migrações versionadas e atomicidade quando aplicável.
- [ ] Ownership, segurança, contratos OpenAPI e tipos TS sincronizados.
- [ ] UI responsiva e loading/empty/error/success/offline/unauthorized aplicáveis.
- [ ] Testes unitários, integração e E2E aplicáveis aprovados; lint/build verdes.
- [ ] Sem vulnerabilidade crítica não tratada, segredo ou dados reais.
- [ ] Documentação/ADR atualizados, PR revisado, CI aprovado, merge na main.

Aplicar conforme natureza da tarefa; docs não exigem migração. Não marcar concluído com mock apresentado como real. Reportar testes realmente executados. Dívida técnica: segurança/integridade imediatamente, erro grave antes de release, performance após medição, refatoração dedicada, cosmético priorizado. Métricas: features, aceitação, cobertura, defeitos, CVEs, CI, memória, p95, backup, dívida técnica; não linhas/commits.
