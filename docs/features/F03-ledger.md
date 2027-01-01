# F03 — Money e Ledger

Milestone v0.2.0 · depende de F01 e F02 · autoridade: [BUSINESS_RULES](../business/BUSINESS_RULES.md) (FIN-001, 008, 009, 012, 014), [ADR-005](../architecture/adr/ADR-005-double-entry-ledger.md), [DATABASE](../database/DATABASE.md).

## Objetivo

Como proprietário, quero que todo movimento de dinheiro vire um lançamento equilibrado, imutável e reversível, para que os saldos possam sempre ser explicados e conferidos.

## Fatias

| Fatia | Entrega | Depende de |
|---|---|---|
| 1. Ledger (entregue) | `Money`, contas contábeis, lançamento e estorno, com as garantias no PostgreSQL | — |
| **2. Idempotência** | `idempotency_records`: repetir a operação devolve o resultado anterior; conteúdo diferente responde 409 (FIN-014) | 1 |

F03 só é concluída com as duas. Não há endpoint nem tela: o ledger é interno, usado a partir de F04, e a API_SPECIFICATION não prevê rota para ele.

## Fatia 1 — regras

1. `Money` guarda o valor na escala da moeda (BRL 2, JPY 0, KWD 3) e nunca arredonda: casas a mais são recusadas. Quem converter ou dividir escolhe o arredondamento na própria operação.
2. Somar moedas diferentes é recusado.
3. Um lançamento tem ao menos um débito e um crédito, todos positivos, e a soma em BRL é igual dos dois lados.
4. Lançamento e registro de negócio vão na mesma transação: chamar o ledger fora de uma transação é recusado.
5. Nenhum lançamento é alterado, apagado ou recebe posting depois de gravado. O banco recusa, mesmo fora da aplicação.
6. Um posting só usa conta do mesmo proprietário e na moeda da conta. A chave estrangeira garante os dois.
7. O estorno é um lançamento novo, com débito e crédito trocados, que aponta para o original. Cada lançamento só pode ser estornado uma vez; a segunda tentativa responde 409 `ALREADY_REVERSED`, mesmo se forem simultâneas.
8. A data do estorno é informada por quem o pede. O ledger não escolhe entre a data original e a da correção (P-05).
9. Por ora, só postings em BRL. Os campos de moeda original já existem, mas outra moeda é recusada até a política de câmbio (P-04).

## Dados

- `ledger_accounts`: `code` único por proprietário, tipo ASSET, LIABILITY, EQUITY, INCOME ou EXPENSE, e moeda obrigatória.
- `journal_entries`: data do negócio, origem (`source_type`, `source_id`), `reversal_of`, `memo` e `posted_at`.
- `ledger_postings`: lado, valor na moeda da conta e valor em BRL.

Os demais campos do dicionário entram com a feature que os usar: `active` (F04), `correlation_id` (F08) e `fx_snapshot_id` (F13).

**Suposições a confirmar pelo proprietário:**

- Moeda obrigatória em `ledger_accounts`; o dicionário a deixa opcional. Assim, toda conta tem saldo em uma única moeda, e contas de patrimônio, receita e despesa ficam em BRL.
- A origem de um lançamento não é única: editar um pagamento estorna e relança a mesma origem.
- Testes de propriedades em JUnit puro, com sorteio de semente fixa, no lugar do `jqwik` previsto em TECH_STACK. A versão 1.10.2 ainda exige o JUnit Platform 1.x (o projeto usa a 6.1), e os [mantenedores](https://jqwik.net/release-notes.html) declaram que ele não deve ser usado por agentes de IA (consultado em 2026-12-31).

## Cenários

```gherkin
Scenario: Lançamento equilibrado
 Given uma conta de ativo e uma de patrimônio em BRL
 When lanço débito de 500.00 no ativo e crédito de 500.00 no patrimônio
 Then os dois postings são gravados

Scenario: Lançamento desequilibrado
 When a diferença entre débitos e créditos é de um centavo
 Then nada é gravado, nem por SQL direto

Scenario: Falha depois do lançamento
 Given a operação lançou no ledger e falhou em seguida
 Then nenhum lançamento permanece

Scenario: Estorno
 When estorno um lançamento
 Then o saldo de cada conta volta ao anterior
 And o original continua gravado

Scenario: Estornos simultâneos
 When dois pedidos estornam o mesmo lançamento
 Then um grava e o outro recebe 409

Scenario: Outro proprietário
 When uso a conta ou o lançamento de outro proprietário
 Then a operação é recusada e nada é gravado
```

## Pendências

- Privilégios por função no banco (a aplicação sem permissão de UPDATE e DELETE no ledger) dependem da infraestrutura (P-12). Os triggers já recusam essas operações, mas o dono das tabelas pode removê-los.
- Saldo, contas padrão e arquivamento ficam para F04, primeira feature a usá-los.
