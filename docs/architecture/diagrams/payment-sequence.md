# payment-sequence

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
sequenceDiagram
 participant U as Browser
 participant W as Next proxy
 participant A as Spring API
 participant D as PostgreSQL
 U->>W: POST payment + CSRF + Idempotency-Key
 W->>A: Forward authenticated request
 A->>D: Begin / lock obligation and account
 A->>A: Validate owner, remaining, currency
 A->>D: Insert payment + balanced journal + outbox
 D-->>A: Commit
 A-->>W: Result
 W-->>U: Refresh queries
```
