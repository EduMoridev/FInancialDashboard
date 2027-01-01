# F06 — Transações

Referências: PRD, BUSINESS_RULES (FIN-001, FIN-002, FIN-008, FIN-009, FIN-012, FIN-014, transações e caixa), API_SPECIFICATION, DATA_DICTIONARY (`transactions`, `payments`), DECISION_REGISTER (6 a 8, 10, 26, 27, 30, 33, 74) e ACCEPTANCE_CRITERIA (T-003, T-004, T-005, T-018).

**Objetivo:** o proprietário registra receitas e despesas, marca o que foi pago, inteiro ou em partes e por contas diferentes, e vê o saldo das contas mudar só quando o dinheiro se move.

**Situação:** fatia 1 na `main` (PR #14) e fatia 2 pronta. Falta a fatia 3.

## Fatias

| Fatia | Entrega | Efeito no ledger |
|---|---|---|
| 1. Registrar | criar, listar com paginação, ver, editar e cancelar | nenhum |
| 2. Pagar e corrigir | pagar em partes e por várias contas, "já foi pago" no cadastro, corrigir e estornar pagamento | sim |
| 3. Encontrar e vincular | filtros, busca, juros e multas vinculados | o mesmo da fatia 2 |

**Fora da F06:** excluir, lixeira e restaurar (F08), transferências (F07), cartão (F10), outras moedas (F13) e recorrência. Reembolso de loja é um fato novo, com data própria (decisão 33), e não um estorno de pagamento.

## Conceitos

- **Transação** é o compromisso: o que se deve ou se tem a receber. Sozinha, não muda saldo.
- **Pagamento** é o dinheiro que se moveu, em uma conta e em uma data. Só ele gera lançamento.

## Regras

**Transação**
- **Campos:** título (até 150), tipo, valor maior que zero, data, e os opcionais vencimento, categoria, conta sugerida, contraparte (até 150), forma de pagamento e descrição (até 2000).
- **Valor:** até 999.999.999.999,99. O limite menor que o do banco impede que alguns pagamentos digitados errado estourem o saldo de uma conta.
- **Moeda:** só BRL. Outra é recusada com 422 até a política de câmbio (P-04).
- **Categoria:** do mesmo dono e tipo; a chave estrangeira garante os dois. Categoria arquivada só é recusada quando escolhida agora: uma transação antiga com ela continua editável.
- **Datas:** entre 1900 e 2100. O vencimento pode vir antes da data.
- **Cancelada:** não aceita mudanças, e não existe descancelar.
- **Duas abas:** quem salva sobre dados antigos recebe 409.

**Estados**, sempre calculados e nunca gravados, com a data de hoje em Brasília:

| Pagamento | Quando |
|---|---|
| `CANCELLED` | foi cancelada |
| `SETTLED` | nada resta a pagar |
| `PARTIALLY_PAID` | há pagamento, e ainda resta valor |
| `PENDING` | não há pagamento |

| Prazo | Quando |
|---|---|
| `CLOSED` | paga por inteiro ou cancelada |
| `OVERDUE` | o vencimento já passou |
| `SCHEDULED` | a data da transação é futura |
| `OPEN` | os demais casos |

A primeira linha que se aplica vence. Sem vencimento, nunca fica atrasada. Uma transação paga em parte pode estar atrasada.

**Pagamento**
- **Valor:** maior que zero e até o que resta (FIN-002). Acima disso, 422 e nenhum lançamento.
- **Data:** até hoje, porque o saldo soma todos os lançamentos. E nunca antes da abertura da conta, porque o saldo inicial já inclui o que veio antes.
- **Conta:** ativa e do mesmo dono. Conta arquivada não aceita pagar, corrigir nem estornar.
- **Já foi paga:** no cadastro, conta e data do pagamento gravam a transação e o pagamento do valor inteiro juntos.
- **Lançamento:** despesa debita a categoria e credita a conta; receita debita a conta e credita a categoria. Cada categoria tem a sua conta contábil, criada no primeiro pagamento, e há uma "Sem categoria" por tipo.

**Correção**, sempre com estorno e novo lançamento juntos, ou nada muda:
- **Data:** o estorno usa a data do lançamento que desfaz; o novo lançamento usa a data correta do pagamento. `posted_at` guarda o dia da correção.
- **Editar o valor** de algo pago de uma vez corrige o pagamento junto. Com mais de um pagamento, ou com pagamento parcial, o novo valor não pode ficar abaixo do que já foi pago.
- **Trocar a categoria** de uma transação paga estorna e relança os pagamentos dela.
- **Cancelar ou trocar entre receita e despesa:** só sem pagamentos. Antes, é preciso estornar.
- **Nada mudou:** salvar igual não gera lançamento.
- **Aviso:** se a conta teve um ajuste de saldo na data do pagamento ou depois dela, a tela avisa. Vale para corrigir, estornar e também para registrar um pagamento antigo: o ajuste deixou o saldo igual ao do banco, e mexer no passado muda esse saldo. A correção confere também a conta e a data antigas, onde entra o estorno.
- **Estornar** desfaz o pagamento, e a transação volta a ter valor a pagar.

**Exemplo:** despesa de R$ 100,00, paga em 10 de dezembro. Em 5 de janeiro, o valor é corrigido para R$ 80,00. O ledger fica com três lançamentos, todos em 10 de dezembro: R$ 100,00, o estorno de R$ 100,00 e R$ 80,00. O saldo de dezembro passa a contar R$ 80,00.

**Ao mesmo tempo:** pagar, corrigir, estornar, editar e cancelar travam primeiro a transação, depois as contas em ordem de id e só então o ledger. Dois pagamentos juntos não passam do valor devido. O que já foi pago é lido depois da trava, em outra consulta: na mesma, o banco devolveria o total antigo.

**Versão:** a transação tem uma só, e pagar, corrigir e estornar também a mudam. Assim, quem edita em uma aba antiga não corrige um pagamento que não viu.

## Contrato

| Operação | Fatia | Resultado |
|---|---|---|
| `POST /api/v1/transactions` | 1 | 201 com `Location`. Exige `Idempotency-Key`. Na fatia 2, aceita `payment` com conta e data, para o que já foi pago |
| `GET /api/v1/transactions?page=&size=` | 1 | 200 com `items`, `page`, `size`, `totalElements` e `totalPages`. 25 por página, até 100, da data mais nova para a mais antiga; no mesmo dia, a criada por último vem antes |
| `GET /api/v1/transactions/{id}` | 1 | 200 com `transaction` e `payments`, inclusive os estornados, lidos no mesmo instante |
| `PATCH /api/v1/transactions/{id}` | 1 | 200. Exige `version` |
| `POST /api/v1/transactions/{id}/cancel` | 1 | 200. Repetir não muda nada |
| `POST /api/v1/transactions/{id}/payments` | 2 | 200 com a transação. Exige `Idempotency-Key` |
| `PATCH /api/v1/payments/{id}` | 2 | 200 com a transação. Conta, valor e data. Exige a `version` da transação |
| `POST /api/v1/payments/{id}/reverse` | 2 | 200 com a transação. Repetir não muda nada |
| `GET /api/v1/transactions` com `from`, `to`, `accountId`, `categoryId`, `status` e `q` | 3 | 200. Uma categoria principal inclui as subcategorias |

- **Saída:** além dos campos, `paymentStatus`, `scheduleStatus` e `version`. Na fatia 2, também `paidAmount` e `remainingAmount`, e os estados `PARTIALLY_PAID` e `SETTLED`. A conta passa a mostrar `lastAdjustmentDate`.
- **Diferença para a API_SPECIFICATION:** `PATCH /payments/{id}` é novo, e `GET /transactions/{id}/payments` não é criado, porque os pagamentos vêm na própria transação.
- **Erros:** 404 para o que não existe ou é de outro dono; 409 `VERSION_CONFLICT` e `IDEMPOTENCY_KEY_REUSED`; 422 `CURRENCY_NOT_SUPPORTED`, `INVALID_DATE`, `INVALID_CATEGORY`, `INVALID_ACCOUNT`, `ACCOUNT_ARCHIVED`, `INVALID_PAYMENT_DATE`, `PAYMENT_EXCEEDS_REMAINING_AMOUNT`, `AMOUNT_BELOW_PAID`, `TRANSACTION_HAS_PAYMENTS`, `TRANSACTION_CANCELLED` e `PAYMENT_REVERSED`.

## Dados

- **V011, fatia 1:** `transactions`, com chave estrangeira `(user_id, category_id, type)` para `categories`. `accounts` ganha `UNIQUE (user_id, id)`, que ainda não existe, para a conta sugerida.
- **V012, fatia 2:** `accounts` ganha `last_adjustment_date`, preenchida com os ajustes que já existem.
- **V013, fatia 2:** `payments`, com transação, conta e lançamento do mesmo dono, `journal_entry_id` único e `reversed_at`. Corrigir mantém a linha e troca o lançamento.
- **Só quando usados:** `source`, a origem (com a importação de CSV ou a recorrência; até lá, toda transação é manual), `parent_transaction_id` (fatia 3), `deleted_at` (F08), `fx_snapshot_id` e `settled_amount` (F13) e `recurrence_id` (recorrência).
- **Módulos:** `transaction` usa `account`, `category` e `ledger`. Os dois primeiros expõem métodos públicos pequenos, sem os registros da API. A conta contábil da categoria é achada pelo código `category:<id>`.

## Critérios de aceitação

- **Dada** uma despesa de 1000.00 com vencimento futuro, **quando** pago 400.00 por uma conta e 600.00 por outra, **então** cada saldo cai o seu valor, e o estado passa por `PARTIALLY_PAID` e chega a `SETTLED` (T-003).
- **Dado** que restam 600.00, **quando** pago 600.01, **então** a resposta é 422 e não há lançamento (T-004).
- **Dado** o mesmo pagamento enviado duas vezes com a mesma chave, **então** existe um só; com outro conteúdo, a resposta é 409 (T-005).
- **Dada** uma transação de 100.00, **quando** chegam dois pagamentos de 60.00 ao mesmo tempo, **então** só um é aceito.
- **Dado** um pagamento em andamento, **quando** a conta é arquivada, **então** um espera o outro e nenhum lançamento entra em conta arquivada.
- **Dado** um pagamento de dezembro, **quando** o corrijo em janeiro, **então** o estorno e o novo lançamento ficam em dezembro, e `posted_at` mostra janeiro.
- **Dada** uma falha no meio da correção, **então** o pagamento antigo continua valendo.
- **Dada** uma transação pendente, **então** nenhum saldo muda.
- **Dada** uma transação vencida ontem e paga em parte, **então** ela aparece como `PARTIALLY_PAID` e `OVERDUE`.
- **Dada** a transação de outro usuário (T-018), **então** todas as rotas respondem 404 e ela não aparece na lista.

## Telas

- **`/transactions`:** lista com título, data, categoria, valor e estado em texto, e o botão de nova transação. Em telas estreitas, cada linha vira um bloco.
- **`/transactions/{id}`:** dados, quanto falta, pagamentos, edição e cancelamento. Corrigir e estornar pedem confirmação e dizem o efeito no saldo.

## Confirmado pelo proprietário em 2027-01-01

1. **Editar o valor de algo pago de uma vez** corrige o valor e o pagamento juntos. Com mais de um pagamento, o novo valor não pode ficar abaixo do que já foi pago.
2. **Cancelar** só sem pagamentos: antes, estorne.
3. **Trocar entre receita e despesa** só sem pagamentos.
4. **Pagamento no dia da abertura da conta** é aceito: o saldo inicial é o do começo do dia.

## A confirmar pelo proprietário

Já no código, sem objeção até aqui:

1. **O cancelamento não tem volta.** Se algo foi pago em parte e o resto não será cobrado, reduza o valor.
2. **Formas de pagamento:** PIX, dinheiro, débito, boleto, transferência e outra. Cartão de crédito fica para a F10.
3. **Conta na transação** é só uma sugestão para o pagamento, e não impede arquivar a conta.

Para a fatia 3:

4. **Filtro por conta** mostra o que foi pago ou recebido por ela, e não a conta sugerida. O que ainda não foi pago não aparece nele.
5. **Valor dos juros e da multa** é digitado, com o que foi cobrado. O cálculo automático fica para depois.
6. **Pagamento separado:** a despesa de juros ou multa tem o próprio pagamento, e o valor da original não muda.
