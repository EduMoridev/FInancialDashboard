# Passagem de sessão

Atualizado em 2027-01-01. Este arquivo diz onde retomar; as regras continuam nos documentos que ele aponta. Atualize-o no fim de cada sessão.

## O que estamos fazendo

Um sistema pessoal de gestão financeira: Next.js em `apps/web`, Java com Spring Boot em `apps/api` e PostgreSQL. Uma feature por vez, na ordem do [BACKLOG](roadmap/BACKLOG.md).

A feature atual é a **F06 — Transações**: receitas e despesas, pagas inteiras ou em partes. Só o pagamento muda o saldo.

## Onde paramos

| Feature | Situação |
|---|---|
| F01 Fundação | Concluída |
| F02 Login e sessões | Concluída. Falta testar Google e Gmail com credenciais reais, antes do primeiro deploy |
| F03 Ledger | Concluída e na `main` (PR #9) |
| F04 Contas | Concluída e na `main` (PRs #10 e #12) |
| Tema escuro do protótipo | Na `main` (PR #11) |
| F05 Categorias | Concluída e na `main` (PR #13) |
| F06 Transações, fatia 1 (registrar) | Na `main` (PR #14) |
| F06 Transações, fatia 2 (pagar e corrigir) | Pronta no PR #15 (branch `feat/f06-payments`), com o CI verde e à espera do merge |
| F06 Transações, fatia 3 (filtros, juros e multas) | Não começou |

Testes: 25 unitários e 171 de integração na API; 53 no frontend e 22 cenários no navegador.

## Arquivos que mexemos

**Na F06, fatia 2:**
- API: `Payments.java` (lançamentos dos pagamentos), `PaymentController.java`, `Transactions.java`, `PaymentIT.java` e as migrações `V012` e `V013`
- API: `Accounts` ganhou `lockForPayment` e a data do último ajuste; `Categories` ganhou `nameOf`
- Frontend, em `transactions/`: `[id]/pay-form.tsx`, `[id]/payment-item.tsx`, `[id]/payment-fields.tsx`, `adjustment-warning.tsx`, `transaction-fields.tsx` ("Já foi paga") e `transaction-labels.ts`
- `e2e/transactions.spec.ts`

As entregas anteriores estão na aba **Files changed** dos PRs #10 a #15.

## Arquivos que estamos mexendo

Nenhum: não há alteração pela metade. A fatia 3 da F06 vai mexer em `Transactions.java`, `TransactionController.java`, na tela `/transactions` e em uma migração nova, a V014, para o vínculo de juros e multas.

Na pasta do proprietário há dois arquivos soltos, fora do Git: `apps/web/src/app/page.test.tsx`, que quebra os testes e o build do frontend, e `package-lock.json` na raiz. Não inclua nos commits nem apague sem pedir. Até ele removê-los, confira o frontend em uma cópia limpa (`git worktree`).

## Próximo passo

1. Integrar o PR #15 com **Rebase and merge**, se ainda não entrou.
2. Em branch nova, a partir de `origin/main`, fazer a fatia 3: filtros, busca, juros e multas vinculados. Antes, o proprietário confirma as três regras propostas no fim da [F06](features/F06-transactions.md): filtro por conta, valor digitado e pagamento separado dos juros. As escolhas da [F04](features/F04-accounts.md) e da [F05](features/F05-categories.md) também estão em aberto.
3. Com as três fatias na `main`, marcar a F06 como concluída no backlog.

## O que evitar

**Dinheiro e banco**
- Alterar migração que já está na `main`. Correção é sempre uma migração nova.
- Gravar saldo em coluna ou mexer em lançamento existente. Corrige-se com estorno ou ajuste.
- Mostrar `ledger_accounts.name` na tela: ele guarda o nome de quando a conta foi aberta. O atual é `accounts.name`.
- Usar `float`, `double` ou `Number()` com dinheiro. É `Money` no Java e texto na API e no navegador.
- Aceitar outra moeda antes da política de câmbio (P-04).
- Conferir se a conta está ativa sem travar a linha dela antes. O motivo está na especificação da F04.
- Usar `Accounts.isActive` antes de um pagamento: ele não trava a conta, e só serve para a conta sugerida. Para pagar, é `lockForPayment`.
- Ler o total pago na mesma consulta que trava a transação: o PostgreSQL devolve o total antigo, e dois pagamentos passam do devido.
- Estornar ou relançar com a data de hoje. A correção usa a data original, por decisão do proprietário.
- Criar a chave de idempotência dentro do envio do formulário. Ela nasce com o formulário e só muda depois do sucesso ou do erro 409.

**Testes**
- Usar `csrf()` do Spring Security Test: ele quebra os testes das outras classes. Envie cookie e cabeçalho, como no `AccountIT`.
- Rodar `typecheck` junto com `build`, ou `lint` junto com `e2e`: um apaga arquivos que o outro está lendo.
- Medir ou capturar a tela antes de ela sair de "Conectando ao servidor".
- Buscar por texto nos testes de categorias e pagamentos: o nome de uma categoria ou conta também aparece nas listas de opções.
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
7. Código: `Transactions.java`, `Payments.java` e `PaymentIT.java`; depois `Accounts.java`, `Ledger.java` e `Idempotency.java`. Antes de mexer em cada aplicação, leia também o [AGENTS.md da API](../apps/api/AGENTS.md) ou o [do frontend](../apps/web/AGENTS.md).

## Como conferir que está tudo funcionando

Com o Docker aberto, na ordem:

- **API:** em `apps/api`, `./mvnw -B verify`. Também gera o contrato.
- **Frontend:** em `apps/web`, `pnpm api:types`, `pnpm lint`, `pnpm test` e `pnpm build`.
- **Navegador:** em `apps/web`, `pnpm e2e`. Usa um banco descartável e precisa dos dois builds acima.

O build do frontend precisa de internet, porque baixa as fontes.

O banco de desenvolvimento (porta 5433) recebe as migrações que faltam quando a API subir com o perfil `local`.
