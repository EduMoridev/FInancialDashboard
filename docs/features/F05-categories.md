# F05 — Categorias

Referências: FEATURES (F05), DECISION_REGISTER (transação 6, categorias 9), API_SPECIFICATION, DATA_DICTIONARY (`categories`).

**Objetivo:** o proprietário monta as próprias categorias e subcategorias de receita e despesa, para classificar os lançamentos a partir da F06.

## Regras

- **Dois níveis:** categoria principal e subcategoria. Como quem está dentro de outra não recebe filhas, não há como formar um ciclo.
- **Categoria de cima:** ativa, principal, do mesmo dono e do mesmo tipo.
- **Quem tem subcategorias não pode virar subcategoria.** As arquivadas contam, senão ficariam em um terceiro nível.
- **Tipo:** receita ou despesa, escolhido na criação. Não muda, porque mudaria o sentido dos lançamentos já classificados.
- **Nome:** único no mesmo lugar e tipo, sem diferenciar maiúsculas nem espaços nas pontas. Só vale entre as ativas: arquivar libera o nome.
- **Arquivar:** `DELETE` arquiva, nunca apaga. É recusado enquanto houver subcategoria ativa. A categoria arquivada não aceita mudança.
- **Duas abas:** quem salva sobre dados antigos recebe 409 e não apaga a mudança da outra.
- **Ao mesmo tempo:** criar, editar e arquivar travam a linha do dono antes de ler a árvore. Uma mudança espera a outra e decide com a árvore certa.
- **Ledger:** a categoria não cria conta contábil. A ligação com receita e despesa é da F06.

## Contrato

| Operação | Resultado |
|---|---|
| `GET /api/v1/categories` | 200 com a lista, em ordem de nome, incluindo as arquivadas |
| `POST /api/v1/categories` | 201 com a categoria. Entrada: `name` (até 100), `type` (`INCOME`, `EXPENSE`) e `parentId` opcional |
| `PATCH /api/v1/categories/{id}` | 200 com a categoria. Entrada: `name`, `parentId` e `version` |
| `DELETE /api/v1/categories/{id}` | 204. Repetir não muda nada |

- **`parentId` ausente ou nulo** é o primeiro nível, também no `PATCH`.
- **Saída:** `id`, `parentId`, `name`, `type`, `version` e `archived`.
- **Erros:** 400 para formato inválido, 404 para categoria inexistente ou de outro dono, 409 `CATEGORY_NAME_TAKEN` e `VERSION_CONFLICT`, 422 `INVALID_PARENT`, `CATEGORY_HAS_CHILDREN` e `CATEGORY_ARCHIVED`.
- **Sem `Idempotency-Key`:** não é operação financeira, e repetir o envio para no nome único.

## Critérios de aceitação

- **Dada** uma categoria, **quando** tento colocá-la dentro dela mesma, da própria subcategoria ou de outra subcategoria, **então** é recusado e nada muda.
- **Dadas** duas categorias, **quando** cada uma é movida para dentro da outra ao mesmo tempo, **então** só a primeira mudança vale.
- **Dado** um arquivamento em andamento, **quando** crio uma subcategoria ali, **então** ela espera e é recusada.
- **Dado** "Lazer" ativo, **quando** crio " lazer " no mesmo lugar, **então** é recusado. Depois de arquivar o primeiro, é aceito.
- **Dada** uma categoria com subcategoria ativa, **quando** tento arquivar, **então** é recusado.
- **Dada** a categoria de outro usuário (T-018), **então** ela não aparece na lista, editar e arquivar respondem 404 e ela não serve como categoria de cima.

## Tela

`/categories` mostra despesas e receitas em grupos, com as subcategorias recuadas. A edição abre na própria linha. Depois de criar, tipo e categoria de cima ficam escolhidos, para cadastrar várias em seguida. O arquivo pede confirmação. As arquivadas ficam no fim, só com o nome.

## A confirmar pelo proprietário

1. Só dois níveis. Liberar mais depois não exige migração.
2. Cor e ícone ficam para depois, como nas contas.
3. A lista começa vazia, sem categorias prontas.
4. Não existe desarquivar.
5. A lista não é paginada, porque uma pessoa tem poucas categorias.
6. O backlog pede um seletor reutilizável. O de lançamentos, que mostra categorias e subcategorias, nasce na F06, com o primeiro uso real.
