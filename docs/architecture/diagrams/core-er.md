# core-er

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
erDiagram
 USER ||--|| USER_SETTINGS : configures
 USER ||--o{ AUTH_IDENTITY : owns
 USER ||--o{ ACCOUNT : owns
 USER ||--o{ CATEGORY : owns
 USER ||--o{ LEDGER_ACCOUNT : owns
 ACCOUNT ||--|| LEDGER_ACCOUNT : maps
 CATEGORY o|--o{ CATEGORY : parent
 CATEGORY o|--o{ TRANSACTION : classifies
 USER ||--o{ TRANSACTION : owns
 TRANSACTION ||--o{ PAYMENT : settles
 ACCOUNT ||--o{ PAYMENT : pays
 PAYMENT ||--|| JOURNAL_ENTRY : posts
 JOURNAL_ENTRY ||--|{ LEDGER_POSTING : contains
 LEDGER_ACCOUNT ||--o{ LEDGER_POSTING : records
 USER ||--o{ TRANSFER : owns
 ACCOUNT ||--o{ TRANSFER : originates
 ACCOUNT ||--o{ TRANSFER : receives
 TRANSFER ||--|| JOURNAL_ENTRY : posts
```
