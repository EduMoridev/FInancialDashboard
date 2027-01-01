# Instruções obrigatórias para agentes de programação

Projeto de gestão financeira pessoal. Leia README e registro de decisões antes de qualquer trabalho. Autoridade: requisitos aprovados no DECISION_REGISTER e PRD; BUSINESS_RULES para invariantes; ARCHITECTURE/ADRs para limites; contrato/migrações para implementação existente; issue para escopo. Em conflito, pare no trecho afetado, explicite divergência e peça decisão quando material. Não invente requisito nem sobrescreva decisões do proprietário.

## Regras

1. Inspecione o repositório e arquivos existentes; não reestruture indiscriminadamente. Planeje slice pequeno e critérios BDD antes de editar.
2. Respeite Next.js/Java/Spring Boot/PostgreSQL e versões aprovadas; não substituir frameworks sem autorização. Validar dependências antes de fixar versões. DDD pragmático, módulos por feature, sem ciclos, API REST/OpenAPI, TypeScript strict.
3. Ledger imutável e balanceado, BigDecimal/Money no Java, decimal strings na API, decimal.js quando necessário no cliente. Não modificar saldo diretamente; pagamentos, reservas, transfers, reversões e idempotência transacionais. Não usar float/double financeiro. Não somar consumo/caixa/parcelas ou duplicar passivo.
4. Sempre verificar ownership, sessão, CSRF e validações backend; não relaxar segurança, não gravar segredos/dados reais. Não alterar migração aplicada; nova Flyway. Não executar deploy, restore, mudanças em produção, contratação ou Git destrutivo sem autorização.
5. Preserve interface original; se referência indisponível, registrar bloqueio visual e usar componentes neutros somente onde permitido. Não inventar identidade. UI responsiva, loading/empty/error/success/offline/unauthorized; acessibilidade.
6. TDD para cálculos, testes unitários/integração/E2E aplicáveis, Testcontainers PostgreSQL, fixtures fictícias. Não excluir ou enfraquecer testes para aprovar CI. Não afirmar execução inexistente. Mocks explicitamente rotulados.
7. Atualizar OpenAPI e tipos TS, docs, ADR se necessário, critérios e backlog. Não instalar dependências redundantes. Limitar mudanças à issue. Conventional Commits, branch curta, commits pequenos (um por mudança lógica), PR e Rebase and merge.
8. Ao terminar: listar mudanças/arquivos, regras, migrações/contratos, testes executados e resultados, bloqueios e riscos. Não marcar Done sem evidência e DoD.

## Referências por tarefa

A pasta `docs/` é local e fica fora do Git por decisão do proprietário: não a adicione com `git add -f`. Antes de ir para um commit que ainda a contém, como uma `main` antiga, copie a pasta: o Git sobrescreve arquivos ignorados sem avisar. Ela não existe em outro clone ou worktree; leia a do checkout principal.

- Financeiro: docs/business/BUSINESS_RULES.md, docs/database/, docs/testing/ACCEPTANCE_CRITERIA.md.
- Frontend: docs/design/, apps/web/AGENTS.md.
- Backend: docs/architecture/, docs/api/, apps/api/AGENTS.md.
- Infra: SECURITY.md, docs/infrastructure/, OPEN_ITEMS.
- Planejamento: docs/roadmap/BACKLOG.md, CONTRIBUTING.md.

Não iniciar todo backlog de uma vez. Escolher primeira issue Ready, resolver dependências, implementar e verificar antes da próxima. Pendências P-01..P-18 são explícitas; não preencher arbitrariamente. O código atual, se existir, deve ser inspecionado, e não presumido por esta documentação.
