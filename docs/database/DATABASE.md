# Banco de dados

PostgreSQL 18 como referência (confirmar suporte do Neon), modelo relacional 3NF, UUID, owner desde o início, Flyway, JPA. O [dicionário](DATA_DICTIONARY.md) é modelo lógico detalhado, não DDL já executado. Campos/constraints finais devem ser aprovados por slice antes da migração; não criar todas as tabelas de uma vez.

## Convenções físicas

Entidades de negócio têm id UUID PK, user_id UUID NOT NULL FK users, created_at/updated_at TIMESTAMPTZ, version BIGINT quando mutáveis. Tabelas append-only não precisam de updated_at/version. Catálogos globais (currencies, institutions, exchange_rates) não têm user_id; sessão usa schema oficial. users não tem user_id. Relações entre entidades do proprietário devem usar FK composta (user_id,id) com UNIQUE correspondente ou garantia equivalente testada; validar ownership também na aplicação. NOT NULL por padrão; '?' indica nullable. Dinheiro NUMERIC(24,8); taxa NUMERIC(30,15); DATE para negócio, TIMESTAMPTZ UTC para auditoria. Enum em varchar com CHECK, não alterar enum de forma incompatível sem migração.

## Índices e constraints

- Indexar FKs, `(user_id,transaction_date DESC,id)`, `(user_id,due_date)` para abertos, `(user_id,account_id,payment_date)`, `(ledger_account_id,business_date)` via journal/posting ou projeção, `(user_id,deleted_at)` para lixeira, `(user_id,category_id,transaction_date)`, `(card_id,cycle_start)`, `(rule_id,logical_date)`, `(user_id,month)`, `(status,next_attempt_at)` e `(user_id,event_key)`.
- Índices parciais para ativos/pendentes onde medição justificar; unicidade de email normalizado, IDs externos estáveis e operações idempotentes. Não tornar fingerprint de importação único globalmente: transações legítimas podem ser iguais.
- CHECK para positivos, intervalos, moedas, origem diferente; constraints interlinhas, saldo, soma de parcelas e reserva exigem serviço transacional e/ou trigger deferred. Imutabilidade por privilégios e validação. FK RESTRICT para registros financeiros; evitar cascade delete de ledger.
- Selecionar locks em ordem estável e revalidar saldo/pagamentos/reservas após lock. Isolamento READ COMMITTED com locks explícitos como baseline; testar race conditions e retry limitado de deadlocks. Nunca confiar apenas em optimistic locking de uma entidade quando há invariantes entre várias linhas.

## Migrações

V001 identity, V002 currencies, V003 ledger, V004 accounts, V005 categories, V006 transactions, V007 payments, V008 transfers, V009 audit; numeração ilustrativa, adicionar por slice. Migrações aplicadas são imutáveis. Flyway com role migrator e Hibernate ddl-auto validate, open-in-view false. Produção: backup pré-migração, expand/contract, teste em clone fictício e compatibilidade de rollback. Usar role app restrita para DML; backup role somente leitura; admin separado.

## Dados derivados

Saldos, status temporal, limite e totais de relatório são calculados; snapshots/preferências/planos persistidos com origem explícita. Evitar total armazenado que possa divergir. Se projeção materializada for necessária, reconstruível a partir do ledger e eventos. Ajustes de avaliações/FX e exclusões retroativas preservam trilha, recalculando períodos afetados. Consultar os diagramas ER e BUSINESS_RULES.
