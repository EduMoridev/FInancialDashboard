# Contratos REST — especificação preliminar v1

Base `/api/v1`, JSON UTF-8; autenticação sessão same-origin, CSRF em mutações. API Java é fonte de verdade. OpenAPI gerado por springdoc e versionado em contracts/openapi/finance-api.json; openapi-typescript e openapi-fetch no frontend. Não existe contrato gerado/build neste pacote. Antes de cada slice, definir DTOs completos, exemplos e validações no OpenAPI; validar breaking changes no CI.

## Convenções

- UUID em string; datas YYYY-MM-DD, timestamps ISO 8601 UTC; dinheiro `{ "value": "1250.00", "currency": "BRL" }`; taxa decimal string; nunca JSON number para valores monetários.
- Listas: `page=0&size=25&sort=transactionDate,desc`, máximo 100; retorno `{items,page,size,totalElements,totalPages}`. Filtros: `from`, `to`, `accountId`, `categoryId`, `status`, `q`, conforme recurso; whitelist de ordenações.
- POST 201 + Location, GET 200, PATCH 200, DELETE 204 (soft delete); 400 validação sintática, 401 sessão, 403 CSRF, 404 inexistente/não proprietário, 409 conflito/versão/idempotência, 422 regra financeira, 429 limite, 503 dependência indisponível. Problem Details RFC 9457 com code e traceId. Não expor stack traces.
- `Idempotency-Key` em operações financeiras, confirmação de importação, simulação e jobs; mesma chave/payload retorna resultado, payload distinto 409. `version` em PATCH/If-Match conforme contrato da slice. Cache-Control no-store nos dados autenticados. Não aceitar userId do cliente como autorização.

## Endpoints por domínio

| Domínio | Endpoints relativos à base | Operações |
|---|---|---|
| Auth | POST /auth/login, /auth/logout, /auth/forgot-password, /auth/reset-password; GET /auth/me, /auth/csrf, /auth/sessions; DELETE /auth/sessions/{id} | sessão, recuperação, revogação; Google OAuth /oauth2/authorization/google e callback pelo proxy |
| Accounts | GET/POST /accounts; GET/PATCH /accounts/{id}; POST /accounts/{id}/archive, /adjustments | abertura, atualização, arquivo, ajuste |
| Categories | GET/POST /categories; PATCH/DELETE /categories/{id} | árvore personalizada e arquivo seguro |
| Transactions | GET/POST /transactions; GET/PATCH/DELETE /transactions/{id}; POST /transactions/{id}/payments, /restore, /cancel | filtros e liquidação parcial; compensações |
| Payments | GET /transactions/{id}/payments; POST /payments/{id}/reverse | histórico e reversão |
| Transfers | GET/POST /transfers; GET /transfers/{id}; POST /transfers/{id}/reverse | transferências internas e reversão |
| Trash | GET /trash; POST /trash/{type}/{id}/restore; DELETE /trash/{type}/{id} | restauração ou remoção da recuperabilidade |
| Cards | GET/POST /cards; GET/PATCH /cards/{id}; POST /cards/{id}/billing-rules | limite e ciclo |
| Purchases | GET/POST /cards/{id}/purchases; GET /purchases/{id}; POST /purchases/{id}/refunds, /anticipate | compra, parcelas, estorno |
| Invoices | GET /cards/{id}/invoices; GET /invoices/{id}; POST /invoices/{id}/payments, /close, /rollover, /adjustments | faturas, juros e pagamentos |
| Exchange | GET /currencies; GET /exchange-rates?base=BRL&quote=USD&date=YYYY-MM-DD | histórico e data efetiva; manual nos DTOs de operação |
| Imports | POST /imports (multipart CSV); GET /imports/{id}; PATCH /imports/{id}/items/{itemId}; POST /imports/{id}/confirm; DELETE /imports/{id} | prévia, revisão, cancelamento, confirmação |
| Rules | GET/POST /categorization-rules; PATCH/DELETE /categorization-rules/{id} | classificação automática |
| Budgets | GET/POST /budget-rules; PATCH /budget-rules/{id}; GET /budgets?month=YYYY-MM; POST /budgets/{month}/adjustments | limite, sobra, alertas e recálculo |
| Goals | GET/POST /goals; GET/PATCH /goals/{id}; POST /goals/{id}/contributions, /withdrawals, /complete | reservas e emergência |
| Investments | GET /investments; POST /investments/{accountId}/valuations, /returns, /allocations | avaliação patrimonial e rendimentos |
| Debts | GET/POST /debts; GET/PATCH /debts/{id}; GET /debts/{id}/schedule; POST /debts/{id}/payments, /amortizations | passivos e cronogramas |
| Recurrences | GET/POST /recurrences; PATCH /recurrences/{id}; POST /recurrences/{id}/pause, /exceptions | regras e ocorrências futuras |
| Dashboard | GET /dashboard/summary, /dashboard/net-worth; GET/PUT /dashboard/preferences | indicadores e layout |
| Calendar | GET /calendar?from=&to= | eventos derivados |
| Forecast | GET /forecast?days=30&scenario=EXPECTED; GET/POST /simulations; POST /simulations/{id}/convert | projeções e simulações |
| Reports | GET /reports/summary, /reports/categories, /reports/pdf | comparações e PDF application/pdf |
| Notifications | GET /notifications; PATCH /notifications/{id}; DELETE /notifications/{id}; GET/PUT /notification-preferences | leitura, arquivo, exclusão e preferências |
| Search/settings | GET /search?q=; GET/PATCH /settings | pesquisa autorizada e preferências |
| Export | POST /exports; GET /exports/{id} (se assíncrono) | ZIP JSON após reautenticação; sem persistência permanente |
| Ops | POST /internal/jobs/run (fora da API pública, autenticado); GET /actuator/health | jobs e saúde mínima |

Caminhos são propostas de contrato; definir operação em massa, filtros específicos, paginação e schemas por slice. Todos os endpoints de recursos exigem autorização por proprietário. Jobs usam credencial distinta, sem privilégios financeiros arbitrários.

## Exemplos

`POST /accounts`:
```json
{"name":"Conta de teste","type":"CHECKING","currency":"BRL","openingBalance":"5000.00","openingDate":"2026-12-03"}
```
`POST /transactions`:
```json
{"title":"Mensalidade","type":"EXPENSE","amount":{"value":"1000.00","currency":"BRL"},"transactionDate":"2026-12-03","dueDate":"2026-12-10","categoryId":"00000000-0000-4000-8000-000000000001","defaultAccountId":"00000000-0000-4000-8000-000000000002","paymentMethod":"PIX"}
```
`POST /transactions/{id}/payments`:
```json
{"accountId":"00000000-0000-4000-8000-000000000002","amount":{"value":"400.00","currency":"BRL"},"settledAmount":{"value":"400.00","currency":"BRL"},"paymentDate":"2026-12-03"}
```
Resposta: `paymentStatus=PARTIALLY_PAID`, `remainingAmount={value:"600.00",currency:"BRL"}`, `scheduleStatus=OPEN`.

Erro 422:
```json
{"type":"https://example.com/problems/invalid-payment","title":"Invalid payment","status":422,"detail":"O pagamento excede o saldo devedor.","code":"PAYMENT_EXCEEDS_REMAINING_AMOUNT","traceId":"8f36b22e"}
```
Os IDs e valores são fictícios; exemplos não são requests executados. Para uploads e PDFs, limitar tamanho, streaming quando viável e timeout; respostas privadas sem cache.
