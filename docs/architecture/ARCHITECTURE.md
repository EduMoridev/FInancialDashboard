# Arquitetura de software

Monorepo, monólito modular Spring Boot, Next.js App Router e PostgreSQL. DDD e Clean Architecture pragmáticos, package by feature, Vertical Slice. Nenhum microsserviço, Kafka, RabbitMQ, Redis ou NoSQL inicialmente.

```mermaid
flowchart TD
 U[Browser / PWA] --> W[Next.js / Vercel]
 W -->|proxy same-origin HTTPS| A[Spring Boot / Render]
 A --> L[Ledger e núcleo financeiro]
 A --> P[Planejamento e análise]
 A --> I[Integrações e segurança]
 L --> DB[(PostgreSQL / Neon)]
 P --> DB
 I --> DB
 I --> FX[Frankfurter]
 I --> G[Google OIDC / Gmail]
 J[GitHub Actions] -->|jobs autenticados| A
 J -->|pg_dump TLS| DB
 J -->|age| R2[(Cloudflare R2 privado)]
```

## Limites de módulos

| Módulo | Responsabilidade | Dependências permitidas (contratos públicos) |
|---|---|---|
| identity | usuários, sessão, OAuth | shared |
| ledger | plano de contas, journals, postings | shared, identidade lógica |
| account | conta financeira, abertura/arquivo | ledger |
| category | árvore de classificação | shared |
| transaction | obrigação e pagamentos | account, ledger, category |
| transfer | transferências | account, ledger, exchange |
| creditcard | cartões, ciclos, parcelas, faturas | account, ledger, category, exchange |
| exchange | cotações e snapshots | shared |
| importing | parsing, conciliação | transaction, transfer, creditcard, category |
| budget | limite e consumo | consultas transaction/creditcard |
| goal | reservas/aportes | account, transfer |
| investment | avaliações e rendimentos | account, ledger, transfer |
| debt | contratos e cronogramas | account, ledger, creditcard |
| recurrence | regras e ocorrências | transaction |
| forecast | eventos esperados, simulações | consultas dos domínios |
| reporting/dashboard | agregações, PDF, widgets | consultas dos domínios |
| notification | preferências, entrega | eventos públicos |
| audit | trilha de alteração | eventos/dados sanitizados |
| scheduling | execução persistente | contratos de jobs |

Evitar ciclos: ledger não importa entidades de módulos de negócio; referências por IDs e contratos. Reservas e conta exigem validação coordenada por caso de uso; não criar dependências circulares. Consultas transversais por interfaces de leitura ou projeções SQL controladas. Spring Modulith verifica fronteiras; módulos simples não precisam de abstrações excessivas.

## Estrutura

`apps/api/src/main/java/com/finance/<feature>/{domain,application,infrastructure,presentation}` para domínios complexos. Contratos exportados no pacote raiz/named interfaces; detalhes internos não acessíveis por outros módulos. `shared` contém Money, datas, erros, paginação e utilidades estáveis, não regras específicas. Controllers recebem DTOs, validam, delegam e retornam; não escrevem diretamente em repositórios. Injeção por construtor. JPA com open-in-view false, consultas projetadas, sem serializar entidades. Transações Spring na camada de aplicação; operações críticas síncronas.

`apps/web/src/app/(auth)` e `(dashboard)` para rotas; `features/<domain>` para UI, hooks, schemas e API; `components/{ui,layout,charts,data-table,financial}` para compartilhados; `lib/{api,formatters,validations,utils}`, `stores`, `providers`, `config`, `types`. Estado servidor TanStack Query; local React; preferências visuais Zustand; URL para filtros; formulário RHF; backend para preferências persistentes. Nunca armazenar sessão ou dados financeiros em localStorage. Next proxy preserva cookies, no-store e origem canônica; não duplica regras de negócio.

## Consistência e eventos

Journal e registro de negócio na mesma transação. Usar locks de linha ordenados por ID, optimistic locking, constraints únicas e idempotência para pagamentos, importações, reservas, rollover e jobs. Journal finalizado só pode ser inserido via operação validada; invariantes interlinhas exigem validação transacional/constraint trigger, não CHECK simples. Eventos de domínio após commit; efeitos duráveis via registro de publicação Spring Modulith ou outbox PostgreSQL, consumidor idempotente. E-mail não bloqueia transação financeira. Projeções sob demanda, cache apenas quando invalidável; sem dados duplicados como fonte de verdade.

## Padrões

Strategy: parser/amortização; Adapter: câmbio/e-mail; Repository: persistência; Factory: cronogramas; Value Object: Money; Specification: filtros; Domain Events/outbox: efeitos; State Machine: faturas; CQRS lógico sem banco separado; Facade: dashboard. ADR antes de mudança significativa. Migrações Flyway incrementais por slice, Hibernate validate; expand/contract para mudanças incompatíveis.
