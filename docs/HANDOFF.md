# Passagem de sessão

Atualizado em 2027-01-01. Este arquivo diz onde retomar; as regras continuam nos documentos que ele aponta. Atualize-o no fim de cada sessão.

## O que estamos fazendo

Um sistema pessoal de gestão financeira: Next.js em `apps/web`, Java com Spring Boot em `apps/api` e PostgreSQL. Uma feature por vez, na ordem do [BACKLOG](roadmap/BACKLOG.md).

A feature atual é a **F04 — Contas**: cadastrar contas corrente, poupança e investimento, com saldo calculado pelo ledger.

## Onde paramos

| Feature | Situação |
|---|---|
| F01 Fundação | Concluída |
| F02 Login e sessões | Concluída. Falta testar Google e Gmail com credenciais reais, antes do primeiro deploy |
| F03 Ledger | Concluída e na `main` (PR #9) |
| F04 Contas, fatia 1 | Na `main` ([PR #10](https://github.com/EduMoridev/FInancialDashboard/pull/10)) |
| Tema escuro do protótipo | Na `main` ([PR #11](https://github.com/EduMoridev/FInancialDashboard/pull/11)) |
| F04 Contas, fatia 2 | [PR #12](https://github.com/EduMoridev/FInancialDashboard/pull/12), aguardando revisão e merge |

Testes: 25 unitários e 98 de integração na API; 38 no frontend e 13 cenários no navegador.

## Arquivos que mexemos

**Na F04, fatia 2:**
- API: `Accounts.java`, `AccountController.java`, `Ledger.java`, `AccountIT.java` e a migração `V009`
- Frontend, na pasta `accounts/`: a tela `[id]/`, `use-submission.tsx` (envio comum dos formulários) e `balance.tsx`
- `src/lib/api/server.ts`: endereço sem dados leva à página 404

**No tema escuro**, tudo em `apps/web`:
- `src/app/globals.css`: cores e fontes do tema
- `src/app/layout.tsx`: carrega as fontes
- `src/components/ui/classes.ts`: botão, campo, link e painel
- `src/app/not-found.tsx` (novo): página 404
- `src/app/(dashboard)/layout.tsx` e `src/app/(auth)/auth-page.tsx`: molduras das telas
- As demais telas só trocaram cores fixas por cores do tema
- `e2e/identity.spec.ts`: confere também a página inicial e os 44 px do topo

**Na F04, fatia 1:** lista completa no [PR #10](https://github.com/EduMoridev/FInancialDashboard/pull/10/files). O centro é `Accounts.java`, `Ledger.java`, a migração `V008` e a pasta `accounts/` do frontend.

## Arquivos que estamos mexendo

Nenhum: não há alteração pela metade. A próxima feature, a F05, cria o módulo `category` na API e a tela dela.

## Próximo passo

1. Integrar o PR #12 com o CI verde e **Rebase and merge**.
2. O proprietário responde às escolhas em "A confirmar", no fim da [especificação da F04](features/F04-accounts.md).
3. Com a fatia 2 na `main`, marcar a F04 como concluída no backlog e começar a F05 (categorias) em branch nova, a partir de `origin/main` atualizada. A `main` local está atrasada.

## O que evitar

**Dinheiro e banco**
- Alterar migração que já está na `main`. Correção é sempre uma migração nova.
- Gravar saldo em coluna ou mexer em lançamento existente. Corrige-se com estorno ou ajuste.
- Mostrar `ledger_accounts.name` na tela: ele guarda o nome de quando a conta foi aberta. O atual é `accounts.name`.
- Usar `float`, `double` ou `Number()` com dinheiro. É `Money` no Java e texto na API e no navegador.
- Aceitar outra moeda antes da política de câmbio (P-04).
- Conferir se a conta está ativa sem travar a linha dela antes. O motivo está na especificação da F04.
- Criar a chave de idempotência dentro do envio do formulário. Ela nasce com o formulário e só muda depois do sucesso ou do erro 409.

**Testes**
- Usar `csrf()` do Spring Security Test: ele quebra os testes das outras classes. Envie cookie e cabeçalho, como no `AccountIT`.
- Rodar `typecheck` junto com `build`, ou `lint` junto com `e2e`: um apaga arquivos que o outro está lendo.
- Medir ou capturar a tela antes de ela sair de "Conectando ao servidor".
- Confiar só no axe para contraste: ele não avalia texto sobre degradê. Meça os pixels.

**Telas**
- Escrever cor fixa em uma tela. Use as cores do tema, e acrescente em `globals.css` a que faltar.
- Criar tema claro, pílula ou sidebar antes da escolha do proprietário.

**Git e ambiente**
- Juntar tudo em um commit só. É um commit pequeno por mudança lógica, em inglês, sem citar IA.
- Enviar, integrar ou publicar sem pedido do proprietário.
- Colocar dado real, senha ou chave no repositório, que é público.
- Mexer no contêiner `studio-mk-db`, que é de outro projeto.

## O que ler antes de continuar

1. [AGENTS.md](../AGENTS.md) e [CONTRIBUTING.md](../CONTRIBUTING.md): regras de trabalho.
2. [F04-accounts.md](features/F04-accounts.md): regras, contrato e as escolhas a confirmar.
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

O build do frontend precisa de internet, porque baixa as fontes.

O banco de desenvolvimento (porta 5433) recebe as migrações que faltam quando a API subir com o perfil `local`.
