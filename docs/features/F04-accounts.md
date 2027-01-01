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

A tela usa o tema do protótipo (ver DESIGN_SYSTEM).

## Regras da fatia 2

- **Ajuste:** o proprietário informa o saldo real e o motivo. O sistema lança só a diferença, com a data de hoje em Brasília, contra "Ajustes de saldo" (patrimônio). Não é receita nem despesa.
- **Sem escolha de data:** o saldo informado é o de agora. Ajuste retroativo depende da P-05.
- **Trilha do ajuste:** é o próprio lançamento, que não pode ser alterado e guarda motivo, data e hora.
- **Saldo igual ao atual:** é recusado, porque não há o que lançar.
- **Edição:** nome e tipo. Saldo inicial, data e moeda não mudam.
- **Duas abas:** quem salva sobre dados antigos recebe 409 e não apaga a mudança da outra.
- **Arquivo:** só com saldo zero (FIN-010). A conta arquivada não aceita ajuste, edição nem lançamento, inclusive estorno, e continua na lista, separada.
- **Garantia no banco:** o PostgreSQL recusa posting em conta contábil inativa, mesmo fora da aplicação.
- **Ao mesmo tempo:** ajuste e arquivo travam a conta contábil (`FOR UPDATE`) antes de ler o saldo. Cada posting pede uma trava compartilhada na mesma linha (`FOR SHARE`) antes de ler `active`. Assim, um espera o outro e decide com o saldo certo.

## Contrato da fatia 2

| Operação | Resultado |
|---|---|
| `POST /api/v1/accounts/{id}/adjustments` | 200 com a conta. Exige `Idempotency-Key`. Entrada: `balance` e `reason` (até 200) |
| `PATCH /api/v1/accounts/{id}` | 200 com a conta. Entrada: `name`, `type` e `version` |
| `POST /api/v1/accounts/{id}/archive` | 200 com a conta. Repetir não muda nada |

- **Saída:** a conta ganha `version` e `archived`.
- **Erros:** 404 para conta inexistente ou de outro dono, 409 `VERSION_CONFLICT`, 422 `BALANCE_UNCHANGED`, 422 `ADJUSTMENT_TOO_LARGE`, 422 `ACCOUNT_HAS_BALANCE` e 422 `ACCOUNT_ARCHIVED`.

## Critérios de aceitação da fatia 2

- **Dado** um saldo de 100.00, **quando** informo 130.50, **então** o saldo é 130.50 e há um lançamento de 30.50 com o motivo. Informando 80.00, o lançamento é de 20.00 no sentido contrário.
- **Dado** o mesmo ajuste repetido com a mesma chave, **então** há um só lançamento.
- **Dados** dois ajustes simultâneos para o mesmo valor, **então** só um lança e o saldo final é o informado.
- **Dada** uma conta com saldo (T-017), **quando** tento arquivar, **então** é recusado e nada muda.
- **Dada** uma conta arquivada, **então** ajuste, edição e posting são recusados e o histórico continua.
- **Dado** um lançamento em andamento, **quando** arquivo a conta, **então** o arquivo espera e é recusado se o saldo mudou. No sentido contrário, o lançamento espera e é recusado.
- **Dada** uma edição sobre versão antiga, **então** a resposta é 409 e a mudança anterior fica.
- **Dada** a conta de outro usuário (T-018), **então** ajustar, editar e arquivar respondem 404.

## Tela da conta

Cada conta da lista abre `/accounts/{id}`, com saldo, ajuste, edição e arquivo. O arquivo pede confirmação e explica o efeito. Contas arquivadas ficam em um grupo à parte na lista, e a tela delas é só leitura. Endereço de conta inexistente ou malformado mostra a página 404.

## Confirmado pelo proprietário em 2027-01-01

Saldo e data de abertura não são editáveis: a correção é por ajuste.

## A confirmar pelo proprietário

1. Instituição, cor e ícone da conta ficam para depois. O fluxo de telas prevê a instituição no cadastro.
2. Data de abertura futura é recusada.
3. A lista de contas não é paginada, porque uma pessoa tem poucas contas.
4. O tema escuro é o único por enquanto: o claro precisa de uma paleta aprovada.
5. O quadro "UI glass" é a referência visual. Falta escolher entre a navegação em pílula dele e a sidebar; até lá, os links ficam no topo.
6. O tipo da conta também pode ser editado.
7. Não existe desarquivar: os requisitos não preveem.
8. O campo `status` do dicionário de dados não foi criado: `archived_at` já diz se a conta está arquivada.
9. O histórico de ajustes ainda não aparece na tela; a consulta de lançamentos começa na F06.
