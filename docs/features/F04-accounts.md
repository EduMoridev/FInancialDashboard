# F04 — Contas

Referências: PRD, BUSINESS_RULES (FIN-001, FIN-010, FIN-014, plano de contas), API_SPECIFICATION, DATA_DICTIONARY (`accounts`) e DECISION_REGISTER (contas 1 a 5, conciliação 29, arquivo 32).

**Objetivo:** o proprietário cadastra suas contas corrente, poupança e investimento e vê o saldo de cada uma, sempre calculado pelo ledger.

## Fatias

1. **Abrir e consultar:** conta com saldo inicial datado, lista com saldo derivado, alerta de saldo negativo e tela `/accounts`.
2. **Ajustar, editar e arquivar:** ajuste de conciliação, nome, arquivo com saldo zero e bloqueio de novos lançamentos em conta arquivada.

## Regras da fatia 1

- **Saldo:** soma dos débitos menos os créditos da conta contábil. Não existe coluna de saldo para editar.
- **Abertura positiva:** débito na conta e crédito em "Saldos de abertura" (patrimônio). Negativa inverte os lados.
- **Abertura zero:** não gera lançamento, porque o ledger só aceita valores positivos. O saldo é zero.
- **Conta contábil:** cada conta tem a sua, do tipo ASSET. "Saldos de abertura" é criada na primeira vez em que é usada.
- **Atomicidade:** conta, conta contábil, lançamento e chave de idempotência são gravados juntos ou nenhum é.
- **Moeda:** só BRL. Outra moeda é recusada com 422, mesmo com saldo zero, até a política de câmbio (P-04).
- **Data de abertura:** de 1900 até hoje, no horário de Brasília.
- **Saldo negativo:** é permitido e aparece com um aviso em texto, não só com cor.
- **Dono:** conta de outro usuário responde 404, como se não existisse.

## Contrato da fatia 1

| Operação | Resultado |
|---|---|
| `POST /api/v1/accounts` | 201 com `Location` e a conta. Exige `Idempotency-Key` de 1 a 255 caracteres |
| `GET /api/v1/accounts` | 200 com a lista, em ordem de nome |
| `GET /api/v1/accounts/{id}` | 200 ou 404 |

- **Entrada:** `name` (até 100), `type` (`CHECKING`, `SAVINGS`, `INVESTMENT`), `currency`, `openingBalance` (texto decimal, até 2 casas) e `openingDate`.
- **Saída:** `id`, `name`, `type`, `balance`, `openingBalance` e `openingDate`. Valores saem como `{ "value": "1250.00", "currency": "BRL" }`, com `value` em texto.
- **Erros:** 400 para formato inválido ou chave ausente, 409 `IDEMPOTENCY_KEY_REUSED`, 422 `CURRENCY_NOT_SUPPORTED` e 422 `INVALID_OPENING_DATE`.

## Critérios de aceitação da fatia 1

- **Dado** um saldo inicial de 5000.00, **quando** a conta é aberta, **então** o saldo é 5000.00 e o ledger tem um lançamento equilibrado na data informada.
- **Dado** um saldo inicial de -150.00, **quando** a conta é aberta, **então** o saldo é -150.00 e a tela mostra "Saldo negativo".
- **Dado** um saldo inicial zero, **quando** a conta é aberta, **então** o saldo é 0.00 e não há lançamento.
- **Dado** o mesmo pedido repetido com a mesma chave, **então** existe uma só conta e um só lançamento.
- **Dadas** duas primeiras contas abertas ao mesmo tempo, **então** as duas são criadas e usam a mesma conta "Saldos de abertura".
- **Dada** uma falha depois do lançamento, **então** nada fica gravado.
- **Dada** a conta de outro usuário (T-018), **quando** é consultada, **então** a resposta é 404 e ela não aparece na lista.

## Tela

`/accounts` lista as contas e abre o formulário de nova conta. Estados: carregando, vazio, erro, sucesso, sem conexão e sessão expirada. O formulário cria a chave de idempotência ao abrir, a repete em cada nova tentativa e só a troca depois do sucesso.

A tela usa os estilos compartilhados atuais. A identidade do protótipo (ver DESIGN_SYSTEM) entra em entrega própria, porque muda todas as telas.

## Cuidado para a fatia 2

Conferir se a conta está ativa e só depois lançar permite que um arquivamento aconteça no meio. O lançamento deve primeiro travar a linha da conta contábil (`FOR KEY SHARE`) e então ler `active`; o arquivamento trava a mesma linha (`FOR UPDATE`) antes de conferir o saldo.

## A confirmar pelo proprietário

1. Instituição, cor e ícone da conta ficam para depois. O fluxo de telas prevê a instituição no cadastro.
2. Data de abertura futura é recusada.
3. Saldo e data de abertura não são editáveis: a correção será por ajuste, na fatia 2.
4. A lista de contas não é paginada, porque uma pessoa tem poucas contas.
5. A tela usa o estilo neutro atual, e o tema escuro do protótipo entra em entrega própria, para todas as telas.
6. O quadro "UI glass" é a referência visual, e a navegação em pílula dele substitui a sidebar.
