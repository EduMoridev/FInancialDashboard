# Passagem de sessão

Atualizado em 2027-01-01. Este arquivo diz onde retomar; as regras continuam nos documentos que ele aponta. Atualize-o no fim de cada sessão.

## O que estamos fazendo

Um sistema pessoal de gestão financeira: Next.js em `apps/web`, Java com Spring Boot em `apps/api` e PostgreSQL. Uma feature por vez, na ordem do [BACKLOG](roadmap/BACKLOG.md).

A feature atual é a **F05 — Categorias**: categorias e subcategorias de receita e despesa, para classificar os lançamentos a partir da F06.

## Onde paramos

| Feature | Situação |
|---|---|
| F01 Fundação | Concluída |
| F02 Login e sessões | Concluída. Falta testar Google e Gmail com credenciais reais, antes do primeiro deploy |
| F03 Ledger | Concluída e na `main` (PR #9) |
| F04 Contas | Concluída e na `main` (PRs #10 e #12) |
| Tema escuro do protótipo | Na `main` (PR #11) |
| F05 Categorias | [PR #13](https://github.com/EduMoridev/FInancialDashboard/pull/13), com o CI verde, aguardando merge |
| F06 Transações | Só a especificação, na branch local `feat/f06-transactions`, que parte da F05 |

Testes: 25 unitários e 114 de integração na API; 42 no frontend e 16 cenários no navegador.

## Arquivos que mexemos

**Na F05:**
- API: o módulo `category` (`Categories.java`, `CategoryController.java`), `CategoryIT.java` e a migração `V010`
- Frontend: a pasta `categories/` e os links em `layout.tsx` e `page.tsx` de `(dashboard)`
- `src/lib/use-submission.tsx`: o envio comum dos formulários saiu da pasta `accounts/`
- `e2e/categories.spec.ts`

As entregas anteriores estão na aba **Files changed** dos PRs #10, #11 e #12.

## Arquivos que estamos mexendo

Só documentos: a [especificação da F06](features/F06-transactions.md). Nenhum código da F06 foi escrito. A fatia 1 cria o módulo `transaction` na API, a migração `V011` e a tela `/transactions`.

## Próximo passo

1. O proprietário integra o PR #13 e responde às escolhas em "A confirmar" da [F06](features/F06-transactions.md). As da [F04](features/F04-accounts.md) e da [F05](features/F05-categories.md) também estão em aberto.
2. Com a F05 na `main` e o CI verde, marcá-la como concluída no backlog.
3. Se o merge tiver recriado os commits da F05, mover a branch antes do primeiro envio: `git rebase --onto origin/main feat/f05-categories feat/f06-transactions`.
4. Implementar a fatia 1 da F06: registrar transações, sem efeito no ledger.

## O que evitar

**Dinheiro e banco**
- Alterar migração que já está na `main`. Correção é sempre uma migração nova.
- Gravar saldo em coluna ou mexer em lançamento existente. Corrige-se com estorno ou ajuste.
- Mostrar `ledger_accounts.name` na tela: ele guarda o nome de quando a conta foi aberta. O atual é `accounts.name`.
- Usar `float`, `double` ou `Number()` com dinheiro. É `Money` no Java e texto na API e no navegador.
- Aceitar outra moeda antes da política de câmbio (P-04).
- Conferir se a conta está ativa sem travar a linha dela antes. O motivo está na especificação da F04.
- Classificar um lançamento com categoria arquivada ou de outro tipo. A F06 precisa conferir isso ao gravar.
- Criar a chave de idempotência dentro do envio do formulário. Ela nasce com o formulário e só muda depois do sucesso ou do erro 409.

**Testes**
- Usar `csrf()` do Spring Security Test: ele quebra os testes das outras classes. Envie cookie e cabeçalho, como no `AccountIT`.
- Rodar `typecheck` junto com `build`, ou `lint` junto com `e2e`: um apaga arquivos que o outro está lendo.
- Medir ou capturar a tela antes de ela sair de "Conectando ao servidor".
- Buscar por texto nos testes de categorias: o nome de uma também aparece nas listas de opções das outras.
- Rodar um cenário novo depois do `identity.spec.ts`: ele troca a senha da conta de teste.
- Confiar só no axe para contraste: ele não avalia texto sobre degradê. Meça os pixels.

**Telas**
- Escrever cor fixa em uma tela. Use as cores do tema, e acrescente em `globals.css` a que faltar.
- Criar tema claro, pílula ou sidebar antes da escolha do proprietário.

**Git e ambiente**
- Fazer commit sem conferir a branch atual. O proprietário usa a mesma pasta e pode trocar de branch no meio do trabalho.
- Juntar tudo em um commit só. É um commit pequeno por mudança lógica, em inglês, sem citar IA.
- Enviar, integrar ou publicar sem pedido do proprietário.
- Colocar dado real, senha ou chave no repositório, que é público.
- Mexer no contêiner `studio-mk-db`, que é de outro projeto.

## O que ler antes de continuar

1. [AGENTS.md](../AGENTS.md) e [CONTRIBUTING.md](../CONTRIBUTING.md): regras de trabalho.
2. [F06-transactions.md](features/F06-transactions.md), [F05-categories.md](features/F05-categories.md) e [F04-accounts.md](features/F04-accounts.md): regras, contratos e as escolhas a confirmar.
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
