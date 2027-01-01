# Passagem de sessão

Atualizado em 2026-12-31, no fim do dia. Este arquivo diz onde retomar; as regras continuam nos documentos que ele aponta. Atualize-o no fim de cada sessão.

## O que estamos fazendo

Um sistema pessoal de gestão financeira: Next.js em `apps/web`, Java com Spring Boot em `apps/api` e PostgreSQL. Uma feature por vez, na ordem do [BACKLOG](roadmap/BACKLOG.md).

A feature atual é a **F04 — Contas**: cadastrar contas corrente, poupança e investimento, com saldo calculado pelo ledger.

## Onde paramos

| Feature | Situação |
|---|---|
| F01 Fundação | Concluída |
| F02 Login e sessões | Concluída. Falta testar Google e Gmail com credenciais reais, antes do primeiro deploy |
| F03 Ledger | Concluída e na `main` (PR #9) |
| F04 Contas, fatia 1 | Pronta na branch `feat/f04-accounts`, [em PR](https://github.com/EduMoridev/FInancialDashboard/pulls?q=is%3Apr+head%3Afeat%2Ff04-accounts) |
| F04 Contas, fatia 2 | Não começou: ajustar saldo, editar e arquivar conta |

Testes locais da fatia 1: 25 unitários e 86 de integração na API; 34 no frontend e 10 cenários no navegador.

## Arquivos que mexemos na F04

**API**
- `apps/api/src/main/java/com/finance/account/`: `AccountController`, `Accounts` e `AccountType` (novos)
- `apps/api/src/main/java/com/finance/ledger/Ledger.java`: consulta de saldos e reaproveitamento de conta contábil pelo código
- `apps/api/src/main/java/com/finance/shared/MoneyResponse.java` (novo)
- `apps/api/src/main/resources/db/migration/V008__accounts.sql` (nova)
- `apps/api/src/test/java/com/finance/account/AccountIT.java` (novo)

**Contrato, gerado e nunca editado à mão**
- `contracts/openapi/finance-api.json`
- `apps/web/src/lib/api/schema.d.ts`

**Frontend**
- `apps/web/src/app/(dashboard)/accounts/`: página, formulário, tipos e teste (novos)
- `apps/web/src/lib/format.ts` e o teste dele (novos)
- `apps/web/src/app/(dashboard)/layout.tsx` e `page.tsx`: links para Contas
- `apps/web/e2e/accounts.spec.ts` (novo)

**Documentos**
- `docs/features/F04-accounts.md` (novo) e `docs/features/F03-ledger.md`
- `docs/design/DESIGN_SYSTEM.md`, `docs/product/OPEN_ITEMS.md`
- `docs/roadmap/BACKLOG.md`, `docs/roadmap/backlog.csv`, `CHANGELOG.md`, `README.md`

## Arquivos que estamos mexendo

Nenhum: não há alteração pela metade. Os próximos a mudar são:

- **Tema escuro:** `apps/web/src/app/globals.css`, `apps/web/src/app/layout.tsx`, `apps/web/src/components/ui/classes.ts`, `apps/web/src/app/(dashboard)/layout.tsx`, `apps/web/src/app/(auth)/auth-page.tsx` e as telas que usam cores fixas.
- **F04, fatia 2:** `Accounts.java`, `AccountController.java`, `Ledger.java`, `AccountIT.java`, uma migração nova `V009` e a pasta `accounts/` do frontend.

## Próximo passo

1. Integrar o PR da F04 quando o CI estiver verde, com **Rebase and merge**.
2. Criar a próxima branch a partir de `origin/main` atualizada. A `main` local está atrasada.
3. O proprietário responde às seis escolhas em "A confirmar", no fim da [especificação da F04](features/F04-accounts.md).
4. Aplicar o tema escuro do protótipo em todas as telas, em um PR próprio, e dar 44 px de altura aos links do topo, que hoje têm 20. É a ordem recomendada, ainda não aprovada.
5. Fazer a fatia 2 da F04. Só depois dela a F04 é concluída e a F05 (categorias) começa.

## O que evitar

**Dinheiro e banco**
- Alterar migração que já está na `main`. Correção é sempre uma migração nova.
- Gravar saldo em coluna ou mexer em lançamento existente. Corrige-se com estorno ou ajuste.
- Usar `float`, `double` ou `Number()` com dinheiro. É `Money` no Java e texto na API e no navegador.
- Aceitar outra moeda antes da política de câmbio (P-04).
- Conferir se a conta está ativa sem travar a linha dela antes. O motivo está na especificação da F04.
- Criar a chave de idempotência dentro do envio do formulário. Ela nasce com o formulário e só muda depois do sucesso ou do erro 409.

**Testes**
- Usar `csrf()` do Spring Security Test: ele quebra os testes das outras classes. Envie cookie e cabeçalho, como no `AccountIT`.
- Rodar `typecheck` junto com `build`, ou `lint` junto com `e2e`: um apaga arquivos que o outro está lendo.
- Medir ou capturar a tela antes de ela sair de "Conectando ao servidor".

**Git e ambiente**
- Juntar tudo em um commit só. É um commit pequeno por mudança lógica, em inglês, sem citar IA.
- Enviar, integrar ou publicar sem pedido do proprietário.
- Colocar dado real, senha ou chave no repositório, que é público.
- Mexer no contêiner `studio-mk-db`, que é de outro projeto.

## O que ler antes de continuar

1. [AGENTS.md](../AGENTS.md) e [CONTRIBUTING.md](../CONTRIBUTING.md): regras de trabalho.
2. [F04-accounts.md](features/F04-accounts.md): regras, contrato e o cuidado da fatia 2.
3. [BUSINESS_RULES.md](business/BUSINESS_RULES.md): FIN-001, FIN-010 e FIN-014.
4. [F03-ledger.md](features/F03-ledger.md): como o ledger e a idempotência funcionam.
5. [DESIGN_SYSTEM.md](design/DESIGN_SYSTEM.md): cores e fontes do protótipo.
6. [OPEN_ITEMS.md](product/OPEN_ITEMS.md): decisões que ainda faltam.
7. Código: `Accounts.java`, `Ledger.java`, `Idempotency.java` e `AccountIT.java`. Antes de mexer em cada aplicação, leia também o [AGENTS.md da API](../apps/api/AGENTS.md) ou o [do frontend](../apps/web/AGENTS.md).

## Como conferir que está tudo funcionando

Com o Docker aberto, na ordem:

- **API:** em `apps/api`, `./mvnw -B verify`. Também gera o contrato.
- **Frontend:** em `apps/web`, `pnpm api:types`, `pnpm lint`, `pnpm test` e `pnpm build`.
- **Navegador:** em `apps/web`, `pnpm e2e`. Usa um banco descartável e precisa dos dois builds acima.

O banco de desenvolvimento (porta 5433) recebe as migrações que faltam quando a API subir com o perfil `local`.
